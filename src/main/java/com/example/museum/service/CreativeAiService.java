package com.example.museum.service;

import com.example.museum.api.ApiException;
import com.example.museum.dto.CustomAiDraftRequest;
import com.example.museum.dto.CustomAiDraftResponse;
import com.example.museum.model.CustomProductTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Service
public class CreativeAiService {
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final boolean enabled;
    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final int readTimeoutSeconds;

    public CreativeAiService(ObjectMapper objectMapper,
                             @Value("${app.ai.enabled:false}") boolean enabled,
                             @Value("${app.ai.base-url:https://api.openai.com/v1}") String baseUrl,
                             @Value("${app.ai.api-key:}") String apiKey,
                             @Value("${app.ai.model:gpt-5-mini}") String model,
                             @Value("${app.ai.connect-timeout-seconds:10}") int connectTimeoutSeconds,
                             @Value("${app.ai.read-timeout-seconds:60}") int readTimeoutSeconds) {
        this.objectMapper = objectMapper;
        this.enabled = enabled;
        this.baseUrl = baseUrl == null ? "" : baseUrl.trim();
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model == null ? "" : model.trim();
        this.readTimeoutSeconds = Math.max(10, readTimeoutSeconds);
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(Math.max(3, connectTimeoutSeconds)))
                .build();
    }

    public CustomAiDraftResponse generateCreativeDraft(CustomProductTemplate template, CustomAiDraftRequest request) {
        if (!enabled || apiKey.isBlank() || model.isBlank()) {
            throw new ApiException(503, "\u0041\u0049 \u6587\u6848\u751f\u6210\u529f\u80fd\u672a\u914d\u7f6e\uff0c\u8bf7\u5148\u8bbe\u7f6e app.ai.enabled\u3001app.ai.api-key \u548c app.ai.model");
        }
        if (template == null || template.getId() == null) {
            throw new ApiException(400, "\u5b9a\u5236\u6a21\u677f\u4e0d\u5b58\u5728");
        }

        try {
            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(normalizeBaseUrl() + "/responses"))
                    .timeout(Duration.ofSeconds(readTimeoutSeconds))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(buildRequestBody(template, request)))
                    .build();
            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new ApiException(response.statusCode(), resolveErrorMessage(response.body()));
            }
            return parseDraftResponse(response.body());
        } catch (ApiException e) {
            throw e;
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new ApiException(502, "\u8c03\u7528\u5927\u6a21\u578b\u63a5\u53e3\u5931\u8d25\uff0c\u8bf7\u7a0d\u540e\u91cd\u8bd5");
        }
    }

    private String buildRequestBody(CustomProductTemplate template, CustomAiDraftRequest request) throws IOException {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("model", model);
        root.put("store", false);
        root.put("instructions", buildInstructions());
        root.set("input", buildInputMessages(template, request));
        ObjectNode textNode = root.putObject("text");
        ObjectNode formatNode = textNode.putObject("format");
        formatNode.put("type", "json_schema");
        formatNode.put("name", "creative_design_draft");
        formatNode.put("strict", true);
        formatNode.set("schema", buildOutputSchema());
        return objectMapper.writeValueAsString(root);
    }

    private ArrayNode buildInputMessages(CustomProductTemplate template, CustomAiDraftRequest request) {
        ArrayNode input = objectMapper.createArrayNode();
        ObjectNode userMessage = input.addObject();
        userMessage.put("role", "user");
        ArrayNode content = userMessage.putArray("content");
        ObjectNode text = content.addObject();
        text.put("type", "input_text");
        text.put("text", buildPromptText(template, request));
        return input;
    }

    private String buildInstructions() {
        return String.join("\n",
                "\u4f60\u662f\u4e00\u540d\u64c5\u957f\u4e2d\u56fd\u4f20\u7edf\u6587\u5316\u4e0e\u6587\u521b\u4ea7\u54c1\u8bbe\u8ba1\u7684\u7b56\u5212\u52a9\u624b\u3002",
                "\u4f60\u7684\u4efb\u52a1\u662f\u6839\u636e\u6a21\u677f\u6280\u827a\u3001\u6587\u5316\u5143\u7d20\u3001\u7528\u6237\u521b\u610f\u548c\u5e94\u7528\u573a\u666f\uff0c\u751f\u6210\u53ef\u76f4\u63a5\u7528\u4e8e\u6587\u521b\u8bbe\u8ba1\u6c9f\u901a\u7684\u4e2d\u6587\u6587\u6848\u4e0e\u63d0\u793a\u8bcd\u3002",
                "\u8f93\u51fa\u5fc5\u987b\u4e25\u683c\u9075\u5faa JSON Schema\uff0c\u4e0d\u8981\u8f93\u51fa\u989d\u5916\u89e3\u91ca\uff0c\u4e0d\u8981\u4f7f\u7528 markdown\u3002",
                "\u6587\u6848\u9700\u8981\u517c\u987e\u6587\u5316\u6df1\u5ea6\u3001\u5546\u4e1a\u8868\u8fbe\u548c\u843d\u5730\u5236\u4f5c\u53ef\u884c\u6027\u3002",
                "\u89c6\u89c9\u63d0\u793a\u8bcd\u5fc5\u987b\u7a81\u51fa\u5b8b\u97f5\u7f8e\u5b66\u3001\u6750\u8d28\u3001\u8272\u5f69\u3001\u7eb9\u6837\u3001\u5668\u578b\u548c\u573a\u666f\u6c14\u8d28\u3002"
        );
    }

    private String buildPromptText(CustomProductTemplate template, CustomAiDraftRequest request) {
        List<String> lines = new ArrayList<>();
        lines.add("\u8bf7\u56f4\u7ed5\u4ee5\u4e0b\u6587\u521b\u5b9a\u5236\u9700\u6c42\u751f\u6210\u8bbe\u8ba1\u6587\u6848\u4e0e\u63d0\u793a\u8bcd\uff1a");
        lines.add("\u6a21\u677f\u540d\u79f0\uff1a" + safeText(template.getName(), "\u672a\u547d\u540d\u6a21\u677f"));
        lines.add("\u6240\u5c5e\u6280\u827a\uff1a" + safeText(template.getCategoryName(), "\u672a\u5206\u7c7b\u6280\u827a"));
        lines.add("\u6a21\u677f\u8bf4\u660e\uff1a" + safeText(template.getDescription(), "\u6682\u65e0\u6a21\u677f\u8bf4\u660e"));
        lines.add("\u7d20\u6750\u5efa\u8bae\uff1a" + safeText(template.getMaterialGuide(), "\u6682\u65e0\u7d20\u6750\u5efa\u8bae"));
        lines.add("\u7528\u6237\u4f5c\u54c1\u540d\u79f0\uff1a" + safeText(request.getCustomTitle(), "\u672a\u63d0\u4f9b"));
        lines.add("\u6587\u5316\u521b\u610f\u8bf4\u660e\uff1a" + safeText(request.getCulturalIdea(), "\u672a\u63d0\u4f9b"));
        lines.add("\u6587\u5316\u5143\u7d20\uff1a" + safeText(request.getCulturalElements(), "\u672a\u63d0\u4f9b"));
        lines.add("\u81ea\u5e26\u7d20\u6750\u8bf4\u660e\uff1a" + safeText(request.getAssetDescription(), "\u672a\u63d0\u4f9b"));
        lines.add("\u914d\u8272\u504f\u597d\uff1a" + safeText(request.getColorScheme(), "\u672a\u63d0\u4f9b"));
        lines.add("\u5c3a\u5bf8/\u89c4\u683c\uff1a" + safeText(request.getSizeNote(), "\u672a\u63d0\u4f9b"));
        lines.add("\u8bf7\u8f93\u51fa\uff1a");
        lines.add("1. \u4e00\u4e2a\u9002\u5408\u5c55\u793a\u548c\u4e0b\u5355\u7684\u4f5c\u54c1\u540d\u79f0\u5efa\u8bae\u3002");
        lines.add("2. \u4e00\u6bb5 80-140 \u5b57\u7684\u6587\u521b\u8bbe\u8ba1\u6587\u6848\u3002");
        lines.add("3. \u4e00\u6bb5\u9002\u5408\u56fe\u50cf\u751f\u6210\u6216\u8bbe\u8ba1\u5e08\u6c9f\u901a\u7684\u89c6\u89c9\u63d0\u793a\u8bcd\u3002");
        lines.add("4. \u4e00\u6bb5\u9762\u5411\u4f20\u627f\u4eba/\u5de5\u5320\u7684\u5de5\u827a\u6267\u884c\u63d0\u793a\u8bcd\u3002");
        lines.add("5. \u4e00\u6761\u5305\u88c5\u6216\u5448\u73b0\u5efa\u8bae\u3002");
        lines.add("6. 4-6 \u4e2a\u6838\u5fc3\u5173\u952e\u8bcd\u3002");
        return String.join("\n", lines);
    }

    private JsonNode buildOutputSchema() {
        ObjectNode schema = objectMapper.createObjectNode();
        schema.put("type", "object");
        schema.put("additionalProperties", false);
        ObjectNode properties = schema.putObject("properties");

        properties.putObject("titleSuggestion").put("type", "string");
        properties.putObject("sellingCopy").put("type", "string");
        properties.putObject("designPrompt").put("type", "string");
        properties.putObject("craftPrompt").put("type", "string");
        properties.putObject("packagingSuggestion").put("type", "string");

        ObjectNode keywords = properties.putObject("keywords");
        keywords.put("type", "array");
        keywords.putObject("items").put("type", "string");

        ArrayNode required = schema.putArray("required");
        required.add("titleSuggestion");
        required.add("sellingCopy");
        required.add("designPrompt");
        required.add("craftPrompt");
        required.add("packagingSuggestion");
        required.add("keywords");
        return schema;
    }

    private CustomAiDraftResponse parseDraftResponse(String responseBody) throws IOException {
        JsonNode root = objectMapper.readTree(responseBody);
        String outputText = extractOutputText(root);
        if (outputText == null || outputText.isBlank()) {
            throw new ApiException(502, "\u5927\u6a21\u578b\u672a\u8fd4\u56de\u6709\u6548\u5185\u5bb9");
        }
        JsonNode draftNode = objectMapper.readTree(outputText);
        CustomAiDraftResponse response = new CustomAiDraftResponse();
        response.setTitleSuggestion(asText(draftNode, "titleSuggestion"));
        response.setSellingCopy(asText(draftNode, "sellingCopy"));
        response.setDesignPrompt(asText(draftNode, "designPrompt"));
        response.setCraftPrompt(asText(draftNode, "craftPrompt"));
        response.setPackagingSuggestion(asText(draftNode, "packagingSuggestion"));
        response.setKeywords(readKeywords(draftNode.path("keywords")));
        response.setModel(asText(root, "model"));
        response.setRequestId(asText(root, "id"));
        return response;
    }

    private String extractOutputText(JsonNode root) {
        String direct = asText(root, "output_text");
        if (direct != null && !direct.isBlank()) {
            return direct;
        }
        JsonNode output = root.path("output");
        if (output.isArray()) {
            for (JsonNode item : output) {
                JsonNode content = item.path("content");
                if (!content.isArray()) {
                    continue;
                }
                for (JsonNode block : content) {
                    String text = asText(block, "text");
                    if (text != null && !text.isBlank()) {
                        return text;
                    }
                }
            }
        }
        return null;
    }

    private List<String> readKeywords(JsonNode keywordsNode) {
        List<String> result = new ArrayList<>();
        if (!keywordsNode.isArray()) {
            return result;
        }
        for (JsonNode item : keywordsNode) {
            String value = item.asText("");
            if (!value.isBlank()) {
                result.add(value.trim());
            }
        }
        return result;
    }

    private String resolveErrorMessage(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode error = root.path("error");
            String message = asText(error, "message");
            if (message != null && !message.isBlank()) {
                return "\u5927\u6a21\u578b\u63a5\u53e3\u8fd4\u56de\u9519\u8bef\uff1a" + message;
            }
        } catch (Exception ignored) {
        }
        return "\u5927\u6a21\u578b\u63a5\u53e3\u8c03\u7528\u5931\u8d25";
    }

    private String asText(JsonNode node, String fieldName) {
        if (node == null || node.isMissingNode()) {
            return null;
        }
        JsonNode target = fieldName == null ? node : node.path(fieldName);
        if (target.isMissingNode() || target.isNull()) {
            return null;
        }
        String text = target.asText(null);
        return text == null || text.isBlank() ? null : text.trim();
    }

    private String safeText(String value, String fallback) {
        if (value == null) {
            return fallback;
        }
        String normalized = value.trim();
        return normalized.isEmpty() ? fallback : normalized;
    }

    private String normalizeBaseUrl() {
        return baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }
}
