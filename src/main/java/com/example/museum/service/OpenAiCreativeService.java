package com.example.museum.service;

import com.example.museum.api.ApiException;
import com.example.museum.dto.CustomAiDraftRequest;
import com.example.museum.dto.CustomAiDraftResponse;
import com.example.museum.dto.CustomAiImageRequest;
import com.example.museum.dto.CustomAiImageResponse;
import com.example.museum.model.CustomProductTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import java.util.Base64;
import java.util.List;
import java.util.Locale;

@Service
public class OpenAiCreativeService {
    private static final Logger log = LoggerFactory.getLogger(OpenAiCreativeService.class);
    private static final String DASHSCOPE_IMAGE_PATH = "/api/v1/services/aigc/multimodal-generation/generation";
    private static final String FALLBACK_PRODUCT = "\u975E\u9057\u6587\u521B";
    private static final String FALLBACK_CRAFT = "\u4F20\u7EDF\u5DE5\u827A";
    private static final String FALLBACK_SONG_STYLE = "\u5B8B\u97F5\u7F8E\u5B66";
    private static final String FALLBACK_COLOR = "\u96E8\u8FC7\u5929\u6674\u8272\u7CFB";
    private static final String FALLBACK_TEXTURE = "\u81EA\u7136\u6750\u8D28\u4E0E\u624B\u4F5C\u8D28\u611F";

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final boolean enabled;
    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final String textEndpoint;
    private final String imageModel;
    private final String imageEndpoint;
    private final String imageSize;
    private final String imageQuality;
    private final String imageOutputFormat;
    private final String imageNegativePrompt;
    private final boolean imagePromptExtend;
    private final boolean imageWatermark;
    private final boolean persistImageAsDataUrl;
    private final boolean enableThinking;
    private final int readTimeoutSeconds;
    private final int imageReadTimeoutSeconds;

    public OpenAiCreativeService(ObjectMapper objectMapper,
                                 @Value("${app.ai.enabled:false}") boolean enabled,
                                 @Value("${app.ai.base-url:https://api.openai.com/v1}") String baseUrl,
                                 @Value("${app.ai.api-key:}") String apiKey,
                                 @Value("${app.ai.model:gpt-5-mini}") String model,
                                 @Value("${app.ai.text-endpoint:}") String textEndpoint,
                                 @Value("${app.ai.image-model:gpt-image-1.5}") String imageModel,
                                 @Value("${app.ai.image-endpoint:}") String imageEndpoint,
                                 @Value("${app.ai.image-size:1024x1024}") String imageSize,
                                 @Value("${app.ai.image-quality:medium}") String imageQuality,
                                 @Value("${app.ai.image-output-format:png}") String imageOutputFormat,
                                 @Value("${app.ai.image-negative-prompt:}") String imageNegativePrompt,
                                 @Value("${app.ai.image-prompt-extend:true}") boolean imagePromptExtend,
                                 @Value("${app.ai.image-watermark:false}") boolean imageWatermark,
                                 @Value("${app.ai.image-persist-data-url:true}") boolean persistImageAsDataUrl,
                                 @Value("${app.ai.enable-thinking:false}") boolean enableThinking,
                                 @Value("${app.ai.connect-timeout-seconds:10}") int connectTimeoutSeconds,
                                 @Value("${app.ai.read-timeout-seconds:60}") int readTimeoutSeconds,
                                 @Value("${app.ai.image-read-timeout-seconds:180}") int imageReadTimeoutSeconds) {
        this.objectMapper = objectMapper;
        this.enabled = enabled;
        this.baseUrl = normalizeConfigValue(baseUrl);
        this.apiKey = normalizeConfigValue(apiKey);
        this.model = normalizeConfigValue(model);
        this.textEndpoint = normalizeConfigValue(textEndpoint);
        this.imageModel = normalizeConfigValue(imageModel);
        this.imageEndpoint = normalizeConfigValue(imageEndpoint);
        this.imageSize = defaultIfBlank(imageSize, "1024x1024");
        this.imageQuality = defaultIfBlank(imageQuality, "medium");
        this.imageOutputFormat = defaultIfBlank(imageOutputFormat, "png");
        this.imageNegativePrompt = normalizeConfigValue(imageNegativePrompt);
        this.imagePromptExtend = imagePromptExtend;
        this.imageWatermark = imageWatermark;
        this.persistImageAsDataUrl = persistImageAsDataUrl;
        this.enableThinking = enableThinking;
        this.readTimeoutSeconds = Math.max(10, readTimeoutSeconds);
        this.imageReadTimeoutSeconds = Math.max(this.readTimeoutSeconds, imageReadTimeoutSeconds);
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(Math.max(3, connectTimeoutSeconds)))
                .build();
    }

    public CustomAiDraftResponse generateCreativeDraft(CustomProductTemplate template, CustomAiDraftRequest request) {
        ensureTextAiReady();
        ensureTemplateAvailable(template);

        String resolvedTextEndpoint = resolveTextEndpoint();
        try {
            HttpResponse<String> response = sendJsonPost(
                    resolvedTextEndpoint,
                    buildDraftRequestBody(resolvedTextEndpoint, template, request)
            );
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw mapUpstreamAiException(response.statusCode(), response.body(), "AI draft service");
            }
            CustomAiDraftResponse draft = parseDraftResponse(resolvedTextEndpoint, response.body());
            return enrichDraftResponse(draft, template, request);
        } catch (ApiException e) {
            throw e;
        } catch (IOException | InterruptedException e) {
            handleTransportException(e);
            throw new ApiException(502, "AI draft generation request failed. Please try again later.");
        }
    }

    public CustomAiImageResponse generateCreativeImage(CustomProductTemplate template, CustomAiImageRequest request) {
        ensureImageAiReady();
        ensureTemplateAvailable(template);

        String promptText = buildImagePromptText(template, request);
        String resolvedImageEndpoint = resolveImageEndpoint();
        try {
            HttpResponse<String> response = sendJsonPost(
                    resolvedImageEndpoint,
                    buildImageRequestBody(resolvedImageEndpoint, promptText),
                    imageReadTimeoutSeconds
            );
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw mapUpstreamAiException(response.statusCode(), response.body(), "AI image service");
            }
            return parseImageResponse(resolvedImageEndpoint, promptText, response);
        } catch (ApiException e) {
            throw e;
        } catch (IOException | InterruptedException e) {
            handleTransportException(e);
            log.warn("AI image generation transport failure: endpoint={}, model={}, message={}",
                    resolvedImageEndpoint, imageModel, e.getMessage(), e);
            throw new ApiException(502, "AI image generation request failed. Please try again later.");
        }
    }

    private void ensureTextAiReady() {
        if (!enabled || apiKey == null || apiKey.isBlank() || model == null || model.isBlank()) {
            throw new ApiException(503, "AI draft service is not configured. Please set app.ai.enabled, app.ai.api-key, and app.ai.model.");
        }
    }

    private void ensureImageAiReady() {
        if (!enabled || apiKey == null || apiKey.isBlank() || imageModel == null || imageModel.isBlank()) {
            throw new ApiException(503, "AI image service is not configured. Please set app.ai.enabled, app.ai.api-key, and app.ai.image-model.");
        }
    }

    private void ensureTemplateAvailable(CustomProductTemplate template) {
        if (template == null || template.getId() == null) {
            throw new ApiException(400, "Custom template does not exist.");
        }
    }

    private HttpResponse<String> sendJsonPost(String uri, String body) throws IOException, InterruptedException {
        return sendJsonPost(uri, body, readTimeoutSeconds);
    }

    private HttpResponse<String> sendJsonPost(String uri, String body, int timeoutSeconds) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(uri))
                .timeout(Duration.ofSeconds(Math.max(10, timeoutSeconds)))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private String buildDraftRequestBody(String resolvedTextEndpoint,
                                         CustomProductTemplate template,
                                         CustomAiDraftRequest request) throws IOException {
        if (usesChatCompletionsApi(resolvedTextEndpoint)) {
            return buildChatCompletionDraftRequestBody(template, request);
        }
        return buildResponsesDraftRequestBody(template, request);
    }

    private String buildResponsesDraftRequestBody(CustomProductTemplate template,
                                                  CustomAiDraftRequest request) throws IOException {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("model", model);
        root.put("store", false);
        root.put("instructions", buildDraftInstructions());
        root.set("input", buildTextInputMessages(buildDraftPromptText(template, request)));

        ObjectNode textNode = root.putObject("text");
        ObjectNode formatNode = textNode.putObject("format");
        formatNode.put("type", "json_schema");
        formatNode.put("name", "creative_design_draft");
        formatNode.put("strict", true);
        formatNode.set("schema", buildDraftOutputSchema());
        return objectMapper.writeValueAsString(root);
    }

    private String buildChatCompletionDraftRequestBody(CustomProductTemplate template,
                                                       CustomAiDraftRequest request) throws IOException {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("model", model);
        root.put("stream", false);
        if (enableThinking) {
            root.put("enable_thinking", true);
        }

        ArrayNode messages = root.putArray("messages");
        ObjectNode systemMessage = messages.addObject();
        systemMessage.put("role", "system");
        systemMessage.put("content", buildDraftInstructions());

        ObjectNode userMessage = messages.addObject();
        userMessage.put("role", "user");
        userMessage.put("content", buildDraftPromptText(template, request));

        ObjectNode responseFormat = root.putObject("response_format");
        responseFormat.put("type", "json_schema");
        ObjectNode jsonSchema = responseFormat.putObject("json_schema");
        jsonSchema.put("name", "creative_design_draft");
        jsonSchema.put("description", "Creative design draft fields for the custom cultural product.");
        jsonSchema.put("strict", true);
        jsonSchema.set("schema", buildDraftOutputSchema());
        return objectMapper.writeValueAsString(root);
    }

    private String buildImageRequestBody(String resolvedImageEndpoint, String promptText) throws IOException {
        if (usesDashScopeImageApi(resolvedImageEndpoint)) {
            return buildDashScopeImageRequestBody(promptText);
        }
        return buildOpenAiImageRequestBody(promptText);
    }

    private String buildOpenAiImageRequestBody(String promptText) throws IOException {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("model", imageModel);
        root.put("prompt", promptText);
        root.put("size", imageSize);
        root.put("quality", imageQuality);
        root.put("output_format", imageOutputFormat);
        return objectMapper.writeValueAsString(root);
    }

    private String buildDashScopeImageRequestBody(String promptText) throws IOException {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("model", imageModel);

        ObjectNode input = root.putObject("input");
        ArrayNode messages = input.putArray("messages");
        ObjectNode userMessage = messages.addObject();
        userMessage.put("role", "user");
        ArrayNode content = userMessage.putArray("content");
        ObjectNode contentItem = content.addObject();
        contentItem.put("text", promptText);

        ObjectNode parameters = root.putObject("parameters");
        parameters.put("size", normalizeDashScopeImageSize(imageSize));
        parameters.put("prompt_extend", imagePromptExtend);
        parameters.put("watermark", imageWatermark);
        if (imageNegativePrompt != null) {
            parameters.put("negative_prompt", imageNegativePrompt);
        }
        return objectMapper.writeValueAsString(root);
    }

    private ArrayNode buildTextInputMessages(String promptText) {
        ArrayNode input = objectMapper.createArrayNode();
        ObjectNode userMessage = input.addObject();
        userMessage.put("role", "user");
        ArrayNode content = userMessage.putArray("content");
        ObjectNode text = content.addObject();
        text.put("type", "input_text");
        text.put("text", promptText);
        return input;
    }

    private String buildDraftInstructions() {
        return String.join("\n",
                "\u4f60\u662f\u4e00\u540d\u9762\u5411\u4e2d\u56fd\u975e\u9057\u6587\u521b\u5b9a\u5236\u573a\u666f\u7684\u8bbe\u8ba1\u7b56\u5212\u52a9\u624b\u3002",
                "\u8bf7\u4e3a\u6587\u521b\u4ea7\u54c1\u751f\u6210\u5feb\u901f\u3001\u5b9e\u7528\u3001\u53ef\u843d\u5730\u7684\u8bbe\u8ba1\u8349\u6848\u5185\u5bb9\u3002",
                "\u6240\u6709\u5b57\u6bb5\u5fc5\u987b\u4f7f\u7528\u7b80\u4f53\u4e2d\u6587\u8fd4\u56de\u3002",
                "\u53ea\u80fd\u8f93\u51fa\u7b26\u5408 Schema \u7684 JSON\uff0c\u4e0d\u8981\u8f93\u51fa markdown\u3001\u4ee3\u7801\u5757\u3001\u89e3\u91ca\u6216\u989d\u5916\u5b57\u6bb5\u3002",
                "\u6bcf\u4e2a\u5b57\u6bb5\u90fd\u8981\u7b80\u6d01\u3001\u5177\u4f53\u3001\u53ef\u76f4\u63a5\u7528\u4e8e\u5b9a\u5236\u6c9f\u901a\u4e0e\u751f\u4ea7\u3002",
                "\u4e0d\u8981\u8f93\u51fa\u201c-\u201d\u3001\u201cN/A\u201d\u3001\u201cnone\u201d\u3001\u201c\u5f85\u786e\u8ba4\u201d\u7b49\u5360\u4f4d\u5185\u5bb9\u3002",
                "\u8bbe\u8ba1\u6587\u6848\u957f\u5ea6\u63a7\u5236\u5728 60 \u5230 90 \u4e2a\u4e2d\u6587\u5b57\u4e4b\u95f4\u3002",
                "\u89c6\u89c9\u63d0\u793a\u8bcd\u8981\u7b80\u6d01\u4e14\u5177\u5907\u753b\u9762\u611f\uff0c\u9002\u5408\u540e\u7eed\u6587\u751f\u56fe\u4f7f\u7528\u3002",
                "\u5de5\u827a\u6267\u884c\u63d0\u793a\u8981\u5f3a\u8c03\u5236\u4f5c\u5173\u952e\u70b9\uff0c\u4fbf\u4e8e\u4f20\u627f\u4eba\u548c\u5de5\u5320\u53c2\u8003\u3002",
                "\u5305\u88c5\u5efa\u8bae\u4fdd\u6301\u4e00\u53e5\u8bdd\uff0c\u76f4\u63a5\u660e\u786e\u3002",
                "\u5173\u952e\u8bcd\u6570\u91cf\u4fdd\u6301 4 \u5230 6 \u4e2a\uff0c\u4f7f\u7528\u77ed\u8bed\u8868\u8fbe\u3002"
        );
    }

    private String buildDraftPromptText(CustomProductTemplate template, CustomAiDraftRequest request) {
        List<String> lines = new ArrayList<>();
        lines.add("\u8bf7\u6839\u636e\u4ee5\u4e0b\u5b9a\u5236\u9700\u6c42\u751f\u6210\u4e00\u4efd\u7b80\u6d01\u7684\u6587\u521b\u8bbe\u8ba1\u8349\u6848\u3002");
        lines.add("\u6a21\u677f\u540d\u79f0\uff1a" + compactText(template.getName(), "\u672a\u547d\u540d\u6a21\u677f", 24));
        lines.add("\u6240\u5c5e\u6280\u827a\uff1a" + compactText(template.getCategoryName(), "\u4f20\u7edf\u5de5\u827a", 24));
        lines.add("\u6a21\u677f\u8bf4\u660e\uff1a" + compactText(template.getDescription(), "\u6682\u65e0\u6a21\u677f\u8bf4\u660e", 80));
        lines.add("\u6750\u6599\u5efa\u8bae\uff1a" + compactText(template.getMaterialGuide(), "\u6682\u65e0\u6750\u6599\u5efa\u8bae", 80));
        lines.add("\u4f5c\u54c1\u540d\u79f0\uff1a" + compactText(request.getCustomTitle(), "\u672a\u63d0\u4f9b", 36));
        lines.add("\u6587\u5316\u521b\u610f\uff1a" + compactText(request.getCulturalIdea(), "\u672a\u63d0\u4f9b", 120));
        lines.add("\u6587\u5316\u5143\u7d20\uff1a" + compactText(request.getCulturalElements(), "\u672a\u63d0\u4f9b", 80));
        lines.add("\u7d20\u6750\u63cf\u8ff0\uff1a" + compactText(request.getAssetDescription(), "\u672a\u63d0\u4f9b", 160));
        lines.add("\u914d\u8272\u504f\u597d\uff1a" + compactText(request.getColorScheme(), "\u672a\u63d0\u4f9b", 24));
        lines.add("\u5c3a\u5bf8/\u89c4\u683c\uff1a" + compactText(request.getSizeNote(), "\u672a\u63d0\u4f9b", 24));
        lines.add("\u8bf7\u8fd4\u56de titleSuggestion\u3001sellingCopy\u3001designPrompt\u3001craftPrompt\u3001packagingSuggestion \u548c keywords \u7684\u7b80\u6d01\u6210\u679c\u3002");
        return String.join("\n", lines);
    }

    private String buildImagePromptText(CustomProductTemplate template, CustomAiImageRequest request) {
        List<String> lines = new ArrayList<>();
        lines.add("\u8BF7\u751F\u6210\u4E00\u5F20\u9762\u5411\u975E\u9057\u6587\u521B\u5B9A\u5236\u7684\u6982\u5FF5\u8349\u56FE\u3002");
        lines.add("\u753B\u9762\u5E94\u4EE5\u4EA7\u54C1\u672C\u4F53\u4E3A\u6838\u5FC3\uff0c\u9002\u5408\u7528\u4E8E\u4F20\u627F\u4EBA\u8BC4\u5BA1\u3001\u5DE5\u5320\u6C9F\u901A\u548C\u7528\u6237\u786E\u8BA4\u3002");
        lines.add("\u8BF7\u4FDD\u6301\u753B\u9762\u5E72\u51C0\u3001\u9AD8\u7EA7\u3001\u65E0\u6C34\u5370\u3001\u65E0\u5927\u6BB5\u6587\u5B57\u3001\u65E0 UI \u754C\u9762\u548C\u65E0\u989D\u5916\u62FC\u8D34\u7248\u9762\u3002");
        lines.add("\u6574\u4F53\u6C14\u8D28\u8981\u4F53\u73B0\u5B8B\u97F5\u7F8E\u5B66\uff0C\u7A81\u51FA\u6770\u51FA\u6750\u8D28\u3001\u7EC6\u8282\u7EB9\u7406\u3001\u67D4\u548C\u5149\u5F71\u548C\u6587\u5316\u97F5\u5473\u3002");
        lines.add("\u6240\u5C5E\u6280\u827A\uff1A" + compactText(template.getCategoryName(), "\u4F20\u7EDF\u5DE5\u827A", 24));
        lines.add("\u6A21\u677F\u540D\u79F0\uff1A" + compactText(template.getName(), "\u672A\u547D\u540D\u6A21\u677F", 24));
        lines.add("\u6A21\u677F\u8BF4\u660E\uff1A" + compactText(template.getDescription(), "\u6682\u65E0\u6A21\u677F\u8BF4\u660E", 60));
        lines.add("\u53C2\u8003\u7D20\u6750\uff1A" + compactText(template.getMaterialGuide(), "\u6682\u65E0\u53C2\u8003\u7D20\u6750", 60));
        lines.add("\u4F5C\u54C1\u540D\u79F0\uff1A" + compactText(request.getCustomTitle(), "\u672A\u63D0\u4F9B", 36));
        lines.add("\u6587\u5316\u521B\u610F\uff1A" + compactText(request.getCulturalIdea(), "\u672A\u63D0\u4F9B", 100));
        lines.add("\u6587\u5316\u5143\u7D20\uff1A" + compactText(request.getCulturalElements(), "\u672A\u63D0\u4F9B", 60));
        lines.add("\u7D20\u6750\u63CF\u8FF0\uff1A" + compactText(request.getAssetDescription(), "\u672A\u63D0\u4F9B", 180));
        lines.add("\u914D\u8272\u504F\u597D\uff1A" + compactText(request.getColorScheme(), "\u4EE5\u5B8B\u97F5\u6E05\u96C5\u914D\u8272\u4E3A\u4E3B", 24));
        lines.add("\u5C3A\u5BF8/\u89C4\u683C\uff1A" + compactText(request.getSizeNote(), "\u672A\u63D0\u4F9B", 24));
        lines.add("\u91CD\u70B9\u8865\u5145\uff1A" + compactText(request.getPrompt(), "\u8BF7\u7EFC\u5408\u4E0A\u8FF0\u4FE1\u606F\u81EA\u884C\u7EC4\u5408\u6784\u56FE", 180));
        lines.add("\u8BF7\u4F18\u5148\u751F\u6210\u7B80\u6D01\u6E05\u6670\u7684\u4EA7\u54C1\u8349\u56FE\uff0C\u7A81\u51FA\u4E3B\u4F53\u9020\u578B\u3001\u5305\u88C5\u7ED3\u6784\u3001\u88C5\u9970\u7EC6\u8282\u548C\u6750\u8D28\u8868\u73B0\u3002");
        return String.join("\n", lines);
    }

    private JsonNode buildDraftOutputSchema() {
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

    private CustomAiDraftResponse parseDraftResponse(String resolvedTextEndpoint,
                                                     String responseBody) throws IOException {
        if (usesChatCompletionsApi(resolvedTextEndpoint)) {
            return parseChatCompletionDraftResponse(responseBody);
        }
        return parseResponsesDraftResponse(responseBody);
    }

    private CustomAiDraftResponse parseResponsesDraftResponse(String responseBody) throws IOException {
        JsonNode root = objectMapper.readTree(responseBody);
        String outputText = extractOutputText(root);
        if (!isUsefulText(outputText)) {
            throw new ApiException(502, "The AI draft service did not return usable draft content.");
        }

        JsonNode draftNode = parseDraftJson(outputText);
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

    private CustomAiDraftResponse parseChatCompletionDraftResponse(String responseBody) throws IOException {
        JsonNode root = objectMapper.readTree(responseBody);
        JsonNode choice = root.path("choices");
        JsonNode firstChoice = choice.isArray() && choice.size() > 0 ? choice.get(0) : null;
        String content = extractChatMessageContent(firstChoice == null ? null : firstChoice.path("message"));
        if (!isUsefulText(content)) {
            throw new ApiException(502, "The AI draft service did not return usable draft content.");
        }

        JsonNode draftNode = parseDraftJson(content);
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

    private CustomAiImageResponse parseImageResponse(String resolvedImageEndpoint,
                                                     String promptText,
                                                     HttpResponse<String> response) throws IOException, InterruptedException {
        if (usesDashScopeImageApi(resolvedImageEndpoint)) {
            return parseDashScopeImageResponse(promptText, response.body());
        }
        return parseOpenAiImageResponse(response);
    }

    private CustomAiImageResponse parseOpenAiImageResponse(HttpResponse<String> response) throws IOException {
        JsonNode root = objectMapper.readTree(response.body());
        JsonNode data = root.path("data");
        JsonNode firstData = data.isArray() && data.size() > 0 ? data.get(0) : null;
        String base64 = asText(firstData, "b64_json");
        if (!isUsefulText(base64)) {
            throw new ApiException(502, "The image service did not return valid image data.");
        }

        CustomAiImageResponse imageResponse = new CustomAiImageResponse();
        imageResponse.setImageDataUrl("data:image/" + imageOutputFormat.toLowerCase(Locale.ROOT) + ";base64," + base64);
        imageResponse.setUsedPrompt(asText(root, "prompt"));
        imageResponse.setRevisedPrompt(asText(firstData, "revised_prompt"));
        imageResponse.setModel(imageModel);
        imageResponse.setRequestId(response.headers().firstValue("x-request-id").orElse(null));
        if (imageResponse.getUsedPrompt() == null) {
            imageResponse.setUsedPrompt(imageResponse.getRevisedPrompt());
        }
        return imageResponse;
    }

    private CustomAiImageResponse parseDashScopeImageResponse(String promptText,
                                                              String responseBody) throws IOException, InterruptedException {
        JsonNode root = objectMapper.readTree(responseBody);
        String imageUrl = extractDashScopeImageUrl(root);
        if (!isUsefulText(imageUrl)) {
            throw new ApiException(502, "The DashScope image service did not return a valid image.");
        }

        CustomAiImageResponse imageResponse = new CustomAiImageResponse();
        imageResponse.setImageDataUrl(resolveReturnedImageData(imageUrl));
        imageResponse.setUsedPrompt(promptText);
        imageResponse.setRevisedPrompt(asText(root.path("output"), "actual_prompt"));
        imageResponse.setModel(imageModel);
        imageResponse.setRequestId(asText(root, "request_id"));
        return imageResponse;
    }

    private String resolveReturnedImageData(String imageUrl) throws IOException, InterruptedException {
        if (!persistImageAsDataUrl) {
            return imageUrl;
        }
        try {
            return downloadImageAsDataUrl(imageUrl);
        } catch (ApiException | IOException | InterruptedException e) {
            handleTransportException(e);
            log.warn("AI image download failed, falling back to direct URL: {}", e.getMessage());
            return imageUrl;
        }
    }

    private String extractDashScopeImageUrl(JsonNode root) {
        JsonNode content = root.path("output")
                .path("choices")
                .path(0)
                .path("message")
                .path("content");

        if (content.isArray()) {
            for (JsonNode item : content) {
                String imageUrl = firstUsefulText(
                        asText(item, "image"),
                        asText(item, "image_url"),
                        asText(item.path("image_url"), "url")
                );
                if (imageUrl != null) {
                    return imageUrl;
                }
            }
        }

        JsonNode images = root.path("output").path("images");
        if (images.isArray() && images.size() > 0) {
            JsonNode firstImage = images.get(0);
            return firstUsefulText(
                    asText(firstImage, "url"),
                    asText(firstImage, "image"),
                    asText(firstImage, "image_url")
            );
        }
        return null;
    }

    private String downloadImageAsDataUrl(String imageUrl) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(imageUrl))
                .timeout(Duration.ofSeconds(readTimeoutSeconds))
                .GET()
                .build();
        HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
        if (response.statusCode() < 200 || response.statusCode() >= 300 || response.body() == null || response.body().length == 0) {
            throw new ApiException(502, "The AI image was generated, but downloading the result failed.");
        }

        String contentType = response.headers()
                .firstValue("Content-Type")
                .map(this::normalizeContentType)
                .orElseGet(() -> resolveContentTypeFromUrl(imageUrl));
        String base64 = Base64.getEncoder().encodeToString(response.body());
        return "data:" + contentType + ";base64," + base64;
    }

    private String extractOutputText(JsonNode root) {
        String direct = asText(root, "output_text");
        if (isUsefulText(direct)) {
            return direct;
        }

        JsonNode output = root.path("output");
        if (!output.isArray()) {
            return null;
        }

        for (JsonNode item : output) {
            JsonNode content = item.path("content");
            if (!content.isArray()) {
                continue;
            }
            for (JsonNode block : content) {
                String text = firstUsefulText(
                        asText(block, "text"),
                        asText(block, "output_text")
                );
                if (text != null) {
                    return text;
                }
            }
        }
        return null;
    }

    private String extractChatMessageContent(JsonNode messageNode) {
        if (messageNode == null || messageNode.isMissingNode()) {
            return null;
        }
        JsonNode contentNode = messageNode.path("content");
        if (contentNode.isTextual()) {
            return asText(contentNode, null);
        }
        if (!contentNode.isArray()) {
            return null;
        }

        StringBuilder builder = new StringBuilder();
        for (JsonNode item : contentNode) {
            String text = firstUsefulText(
                    asText(item, "text"),
                    asText(item, "content")
            );
            if (text != null) {
                if (builder.length() > 0) {
                    builder.append('\n');
                }
                builder.append(text);
            }
        }
        return builder.length() == 0 ? null : builder.toString();
    }

    private JsonNode parseDraftJson(String rawText) throws IOException {
        return objectMapper.readTree(normalizeDraftJson(rawText));
    }

    private String normalizeDraftJson(String rawText) {
        if (rawText == null) {
            return "";
        }
        String normalized = rawText.trim();
        if (normalized.startsWith("```")) {
            int firstLineBreak = normalized.indexOf('\n');
            if (firstLineBreak >= 0) {
                normalized = normalized.substring(firstLineBreak + 1).trim();
            }
            if (normalized.endsWith("```")) {
                normalized = normalized.substring(0, normalized.lastIndexOf("```")).trim();
            }
        }
        if (normalized.regionMatches(true, 0, "json", 0, 4)) {
            normalized = normalized.substring(4).trim();
        }
        int objectStart = normalized.indexOf('{');
        int objectEnd = normalized.lastIndexOf('}');
        if (objectStart >= 0 && objectEnd > objectStart) {
            normalized = normalized.substring(objectStart, objectEnd + 1).trim();
        }
        return normalized;
    }

    private CustomAiDraftResponse enrichDraftResponse(CustomAiDraftResponse response,
                                                      CustomProductTemplate template,
                                                      CustomAiDraftRequest request) {
        response.setTitleSuggestion(firstUsefulText(response.getTitleSuggestion(), buildFallbackTitle(template, request)));
        response.setSellingCopy(firstUsefulText(response.getSellingCopy(), buildFallbackSellingCopy(template, request)));
        response.setDesignPrompt(firstUsefulText(response.getDesignPrompt(), buildFallbackDesignPrompt(template, request)));
        response.setCraftPrompt(firstUsefulText(response.getCraftPrompt(), buildFallbackCraftPrompt(template, request)));
        response.setPackagingSuggestion(firstUsefulText(response.getPackagingSuggestion(), buildFallbackPackagingSuggestion(template, request)));

        List<String> keywords = sanitizeKeywords(response.getKeywords());
        if (keywords.isEmpty()) {
            keywords = buildFallbackKeywords(template, request);
        }
        response.setKeywords(keywords);
        return response;
    }

    private List<String> readKeywords(JsonNode keywordsNode) {
        List<String> result = new ArrayList<>();
        if (!keywordsNode.isArray()) {
            return result;
        }
        for (JsonNode item : keywordsNode) {
            String value = item.asText("");
            if (isUsefulText(value)) {
                result.add(value.trim());
            }
        }
        return result;
    }

    private String resolveImageEndpoint() {
        if (imageEndpoint != null) {
            return trimTrailingSlash(imageEndpoint);
        }
        String normalizedBaseUrl = normalizeBaseUrl();
        if (isDashScopeImageModel()) {
            return deriveDashScopeImageEndpoint(normalizedBaseUrl);
        }
        return normalizedBaseUrl + "/images/generations";
    }

    private String resolveTextEndpoint() {
        if (textEndpoint != null) {
            return trimTrailingSlash(textEndpoint);
        }
        String normalizedBaseUrl = normalizeBaseUrl();
        if (normalizedBaseUrl.contains("/compatible-mode/v1")) {
            return normalizedBaseUrl + "/chat/completions";
        }
        return normalizedBaseUrl + "/responses";
    }

    private String deriveDashScopeImageEndpoint(String normalizedBaseUrl) {
        URI uri = URI.create(normalizedBaseUrl);
        if (uri.getScheme() == null || uri.getAuthority() == null) {
            throw new ApiException(503, "app.ai.base-url is invalid, so the DashScope image endpoint cannot be derived.");
        }
        return uri.getScheme() + "://" + uri.getAuthority() + DASHSCOPE_IMAGE_PATH;
    }

    private boolean usesDashScopeImageApi(String resolvedImageEndpoint) {
        String normalized = resolvedImageEndpoint == null ? "" : resolvedImageEndpoint.toLowerCase(Locale.ROOT);
        return normalized.contains("/multimodal-generation/generation") || isDashScopeImageModel();
    }

    private boolean usesChatCompletionsApi(String resolvedTextEndpoint) {
        String normalized = resolvedTextEndpoint == null ? "" : resolvedTextEndpoint.toLowerCase(Locale.ROOT);
        return normalized.endsWith("/chat/completions");
    }

    private boolean isDashScopeImageModel() {
        if (imageModel == null) {
            return false;
        }
        String normalized = imageModel.toLowerCase(Locale.ROOT);
        return normalized.startsWith("qwen-image")
                || normalized.startsWith("wanx")
                || normalized.startsWith("z-image");
    }

    private String normalizeDashScopeImageSize(String size) {
        String normalized = defaultIfBlank(size, "1024x1024").trim().toLowerCase(Locale.ROOT);
        return normalized.replace('x', '*');
    }

    private ApiException mapUpstreamAiException(int statusCode, String responseBody, String serviceName) {
        String detail = resolveErrorMessage(responseBody);
        if (statusCode == 401 || statusCode == 403) {
            return new ApiException(503, serviceName + " authentication failed. Please check app.ai.api-key. " + detail);
        }
        if (statusCode == 429) {
            return new ApiException(429, detail);
        }
        if (statusCode >= 500) {
            return new ApiException(502, serviceName + " is temporarily unavailable. " + detail);
        }
        return new ApiException(502, detail);
    }

    private String resolveErrorMessage(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            String message = asText(root.path("error"), "message");
            if (message == null) {
                message = asText(root, "message");
            }
            if (message == null) {
                message = asText(root, "code");
            }
            if (message != null) {
                return "AI service error: " + message;
            }
        } catch (Exception ignored) {
        }
        return "AI service request failed.";
    }

    private void handleTransportException(Exception exception) {
        if (exception instanceof InterruptedException) {
            Thread.currentThread().interrupt();
        }
    }

    private String normalizeContentType(String contentType) {
        String value = contentType == null ? null : contentType.trim();
        if (value == null || value.isEmpty()) {
            return resolveContentTypeFromExtension(imageOutputFormat);
        }
        int charsetIndex = value.indexOf(';');
        if (charsetIndex >= 0) {
            value = value.substring(0, charsetIndex).trim();
        }
        return value.isEmpty() ? resolveContentTypeFromExtension(imageOutputFormat) : value;
    }

    private String resolveContentTypeFromUrl(String imageUrl) {
        if (imageUrl == null) {
            return resolveContentTypeFromExtension(imageOutputFormat);
        }
        String lower = imageUrl.toLowerCase(Locale.ROOT);
        if (lower.contains(".jpg") || lower.contains(".jpeg")) {
            return "image/jpeg";
        }
        if (lower.contains(".webp")) {
            return "image/webp";
        }
        return resolveContentTypeFromExtension(imageOutputFormat);
    }

    private String resolveContentTypeFromExtension(String extension) {
        String normalized = defaultIfBlank(extension, "png").toLowerCase(Locale.ROOT);
        if ("jpg".equals(normalized) || "jpeg".equals(normalized)) {
            return "image/jpeg";
        }
        if ("webp".equals(normalized)) {
            return "image/webp";
        }
        return "image/png";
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
        return isUsefulText(text) ? text.trim() : null;
    }

    private String safeText(String value, String fallback) {
        return isUsefulText(value) ? value.trim() : fallback;
    }

    private String compactText(String value, String fallback, int maxLength) {
        String normalized = safeText(value, fallback);
        if (normalized.length() <= maxLength) {
            return normalized;
        }
        if (maxLength <= 1) {
            return normalized.substring(0, Math.max(1, maxLength));
        }
        return normalized.substring(0, maxLength - 1).trim() + "\u2026";
    }

    private String defaultIfBlank(String value, String fallback) {
        String normalized = normalizeConfigValue(value);
        return normalized == null ? fallback : normalized;
    }

    private String normalizeConfigValue(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }

    private String normalizeBaseUrl() {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new ApiException(503, "AI base URL is not configured.");
        }
        return trimTrailingSlash(baseUrl);
    }

    private String trimTrailingSlash(String value) {
        if (value == null) {
            return null;
        }
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    private List<String> sanitizeKeywords(List<String> keywords) {
        List<String> result = new ArrayList<>();
        if (keywords == null) {
            return result;
        }
        for (String keyword : keywords) {
            if (isUsefulText(keyword)) {
                String normalized = keyword.trim();
                if (!result.contains(normalized)) {
                    result.add(normalized);
                }
            }
        }
        return result;
    }

    private String firstUsefulText(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (isUsefulText(value)) {
                return value.trim();
            }
        }
        return null;
    }

    private boolean isUsefulText(String value) {
        if (value == null) {
            return false;
        }
        String normalized = value.trim();
        if (normalized.isEmpty()) {
            return false;
        }
        String lower = normalized.toLowerCase(Locale.ROOT);
        return !"-".equals(normalized)
                && !"--".equals(normalized)
                && !"\u2014".equals(normalized)
                && !"\u5F85\u8865\u5145".equals(normalized)
                && !"n/a".equals(lower)
                && !"na".equals(lower)
                && !"none".equals(lower)
                && !"null".equals(lower)
                && !"tbd".equals(lower)
                && !"to be confirmed".equals(lower);
    }

    private String buildFallbackTitle(CustomProductTemplate template, CustomAiDraftRequest request) {
        return firstUsefulText(request.getCustomTitle(), template.getName(), template.getCategoryName(), FALLBACK_PRODUCT);
    }

    private String buildFallbackSellingCopy(CustomProductTemplate template, CustomAiDraftRequest request) {
        String category = firstUsefulText(template.getCategoryName(), FALLBACK_PRODUCT);
        String title = firstUsefulText(request.getCustomTitle(), template.getName(), category);
        String idea = firstUsefulText(request.getCulturalIdea(), request.getCulturalElements(), template.getDescription(), FALLBACK_SONG_STYLE);
        return "\u4EE5" + idea + "\u4E3A\u7075\u611F\uFF0C\u5C06" + category + "\u7684\u7EB9\u6837\u3001\u6750\u8D28\u4E0E\u5B8B\u97F5\u5BA1\u7F8E\u878D\u5165"
                + title + "\u8BBE\u8BA1\uFF0C\u9002\u5408\u7528\u4E8E\u5C55\u793A\u3001\u793C\u8D60\u4E0E\u7A7A\u95F4\u88C5\u9970\u573A\u666F\uFF0C\u5728\u73B0\u4EE3\u4F7F\u7528\u4E2D\u4F20\u8FBE\u975E\u9057\u6587\u5316\u7684\u6E29\u5EA6\u4E0E\u8D28\u611F\u3002";
    }

    private String buildFallbackDesignPrompt(CustomProductTemplate template, CustomAiDraftRequest request) {
        String category = firstUsefulText(template.getCategoryName(), FALLBACK_PRODUCT);
        String title = firstUsefulText(request.getCustomTitle(), template.getName(), category);
        String elements = firstUsefulText(request.getCulturalElements(), request.getCulturalIdea(), template.getDescription(), "\u5B8B\u97F5\u7EB9\u6837");
        String materials = firstUsefulText(template.getMaterialGuide(), FALLBACK_TEXTURE);
        String colors = firstUsefulText(request.getColorScheme(), FALLBACK_COLOR);
        String size = firstUsefulText(request.getSizeNote(), "\u9002\u5408\u5BB6\u5C45\u4E0E\u5C55\u793A\u573A\u666F");
        return "\u5B8B\u97F5\u7F8E\u5B66\uFF0C" + title + "\u4E3B\u9898" + category + "\u6587\u521B\uFF0C\u878D\u5165" + elements
                + "\u5143\u7D20\uFF0C\u5F3A\u8C03" + materials + "\u7684\u771F\u5B9E\u808C\u7406\uFF0C\u91C7\u7528" + colors
                + "\u914D\u8272\uFF0C\u753B\u9762\u7B80\u6D01\u9AD8\u7EA7\uFF0C\u7A81\u51FA\u4E3B\u4F53\u9020\u578B\u3001\u88C5\u9970\u7EB9\u6837\u4E0E\u5149\u5F71\u5C42\u6B21\uFF0C"
                + size + "\u3002";
    }

    private String buildFallbackCraftPrompt(CustomProductTemplate template, CustomAiDraftRequest request) {
        String category = firstUsefulText(template.getCategoryName(), FALLBACK_CRAFT);
        String materials = firstUsefulText(template.getMaterialGuide(), "\u6A21\u677F\u6750\u6599\u5EFA\u8BAE");
        String elements = firstUsefulText(request.getCulturalElements(), request.getCulturalIdea(), "\u5B8B\u97F5\u7EB9\u6837");
        return "\u5EFA\u8BAE\u5148\u7531\u4F20\u627F\u4EBA\u786E\u8BA4" + elements + "\u7684\u6784\u56FE\u4E0E\u6587\u5316\u7B26\u53F7\uFF0C\u518D\u6309"
                + materials + "\u7EC4\u7EC7" + category + "\u5236\u4F5C\uFF0C\u91CD\u70B9\u628A\u63E1\u7EB9\u6837\u5C42\u6B21\u3001\u6750\u8D28\u8D28\u611F\u4E0E\u624B\u5DE5\u7EC6\u8282\uFF0C\u786E\u4FDD\u6210\u54C1\u65E2\u80FD\u5C55\u793A\u6587\u5316\u610F\u5883\uFF0C\u4E5F\u9002\u5408\u5B9E\u9645\u4EA4\u4ED8\u3002";
    }

    private String buildFallbackPackagingSuggestion(CustomProductTemplate template, CustomAiDraftRequest request) {
        String title = firstUsefulText(request.getCustomTitle(), template.getName(), "\u8BE5\u4F5C\u54C1");
        String colors = firstUsefulText(request.getColorScheme(), "\u6E05\u96C5\u5B8B\u97F5\u8272\u7CFB");
        return "\u5EFA\u8BAE\u4E3A" + title + "\u914D\u5957" + colors + "\u5305\u88C5\u4E0E\u6545\u4E8B\u5361\uFF0C\u5916\u5305\u88C5\u4FDD\u6301\u7B80\u6D01\u3001\u8010\u770B\uFF0C\u540C\u65F6\u8BF4\u660E\u5DE5\u827A\u6765\u6E90\u4E0E\u6587\u5316\u5BD3\u610F\u3002";
    }

    private List<String> buildFallbackKeywords(CustomProductTemplate template, CustomAiDraftRequest request) {
        List<String> keywords = new ArrayList<>();
        addKeyword(keywords, request.getCustomTitle());
        addKeyword(keywords, request.getCulturalElements());
        addKeyword(keywords, request.getCulturalIdea());
        addKeyword(keywords, template.getCategoryName());
        addKeyword(keywords, request.getColorScheme());
        addKeyword(keywords, FALLBACK_SONG_STYLE);
        addKeyword(keywords, FALLBACK_PRODUCT);
        addKeyword(keywords, "\u5320\u5FC3\u5DE5\u827A");
        addKeyword(keywords, "\u6587\u5316\u7F8E\u5B66");
        addKeyword(keywords, "\u9759\u96C5\u8BBE\u8BA1");
        addKeyword(keywords, "\u624B\u4F5C\u8D28\u611F");
        return keywords.size() > 6 ? new ArrayList<>(keywords.subList(0, 6)) : keywords;
    }

    private void addKeyword(List<String> keywords, String rawValue) {
        if (!isUsefulText(rawValue)) {
            return;
        }
        String normalized = rawValue.trim();
        if (normalized.contains("\u3001")) {
            for (String item : normalized.split("\u3001")) {
                addKeyword(keywords, item);
            }
            return;
        }
        if (normalized.contains(",")) {
            for (String item : normalized.split(",")) {
                addKeyword(keywords, item);
            }
            return;
        }
        if (normalized.contains("\uFF0C")) {
            for (String item : normalized.split("\uFF0C")) {
                addKeyword(keywords, item);
            }
            return;
        }
        if (normalized.contains("/")) {
            for (String item : normalized.split("/")) {
                addKeyword(keywords, item);
            }
            return;
        }
        if (!keywords.contains(normalized)) {
            keywords.add(normalized);
        }
    }
}
