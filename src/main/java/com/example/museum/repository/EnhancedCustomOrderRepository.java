package com.example.museum.repository;

import com.example.museum.model.CustomOrder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class EnhancedCustomOrderRepository {
    private final JdbcTemplate jdbcTemplate;
    private final boolean schemaAvailable;
    private boolean hasAiTitleSuggestionColumn;
    private boolean hasAiSellingCopyColumn;
    private boolean hasAiDesignPromptColumn;
    private boolean hasAiCraftPromptColumn;
    private boolean hasAiPackagingSuggestionColumn;
    private boolean hasAiKeywordsColumn;
    private boolean hasAiModelColumn;
    private boolean hasAiRequestIdColumn;
    private boolean hasAiImagePromptColumn;
    private boolean hasAiImageRevisedPromptColumn;
    private boolean hasAiImageDataColumn;
    private boolean hasAiImageModelColumn;
    private boolean hasAiImageRequestIdColumn;

    public EnhancedCustomOrderRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        boolean tableAvailable = hasTable("customization_orders");
        if (tableAvailable) {
            ensureOptionalAiColumns();
        }
        this.schemaAvailable = tableAvailable
                && hasColumn("customization_orders", "cultural_elements")
                && hasColumn("customization_orders", "asset_description")
                && hasColumn("customization_orders", "color_scheme")
                && hasColumn("customization_orders", "size_note")
                && hasColumn("customization_orders", "estimated_price")
                && hasColumn("customization_orders", "quantity")
                && hasColumn("customization_orders", "receiver_name")
                && hasColumn("customization_orders", "receiver_phone")
                && hasColumn("customization_orders", "receiver_address");
        this.hasAiTitleSuggestionColumn = tableAvailable && hasColumn("customization_orders", "ai_title_suggestion");
        this.hasAiSellingCopyColumn = tableAvailable && hasColumn("customization_orders", "ai_selling_copy");
        this.hasAiDesignPromptColumn = tableAvailable && hasColumn("customization_orders", "ai_design_prompt");
        this.hasAiCraftPromptColumn = tableAvailable && hasColumn("customization_orders", "ai_craft_prompt");
        this.hasAiPackagingSuggestionColumn = tableAvailable && hasColumn("customization_orders", "ai_packaging_suggestion");
        this.hasAiKeywordsColumn = tableAvailable && hasColumn("customization_orders", "ai_keywords");
        this.hasAiModelColumn = tableAvailable && hasColumn("customization_orders", "ai_model");
        this.hasAiRequestIdColumn = tableAvailable && hasColumn("customization_orders", "ai_request_id");
        this.hasAiImagePromptColumn = tableAvailable && hasColumn("customization_orders", "ai_image_prompt");
        this.hasAiImageRevisedPromptColumn = tableAvailable && hasColumn("customization_orders", "ai_image_revised_prompt");
        this.hasAiImageDataColumn = tableAvailable && hasColumn("customization_orders", "ai_image_data");
        this.hasAiImageModelColumn = tableAvailable && hasColumn("customization_orders", "ai_image_model");
        this.hasAiImageRequestIdColumn = tableAvailable && hasColumn("customization_orders", "ai_image_request_id");
    }

    private void ensureOptionalAiColumns() {
        ensureColumn("ai_title_suggestion", "ALTER TABLE customization_orders ADD COLUMN ai_title_suggestion VARCHAR(200) NULL");
        ensureColumn("ai_selling_copy", "ALTER TABLE customization_orders ADD COLUMN ai_selling_copy TEXT NULL");
        ensureColumn("ai_design_prompt", "ALTER TABLE customization_orders ADD COLUMN ai_design_prompt TEXT NULL");
        ensureColumn("ai_craft_prompt", "ALTER TABLE customization_orders ADD COLUMN ai_craft_prompt TEXT NULL");
        ensureColumn("ai_packaging_suggestion", "ALTER TABLE customization_orders ADD COLUMN ai_packaging_suggestion TEXT NULL");
        ensureColumn("ai_keywords", "ALTER TABLE customization_orders ADD COLUMN ai_keywords TEXT NULL");
        ensureColumn("ai_model", "ALTER TABLE customization_orders ADD COLUMN ai_model VARCHAR(80) NULL");
        ensureColumn("ai_request_id", "ALTER TABLE customization_orders ADD COLUMN ai_request_id VARCHAR(120) NULL");
        ensureColumn("ai_image_prompt", "ALTER TABLE customization_orders ADD COLUMN ai_image_prompt TEXT NULL");
        ensureColumn("ai_image_revised_prompt", "ALTER TABLE customization_orders ADD COLUMN ai_image_revised_prompt TEXT NULL");
        ensureColumn("ai_image_data", "ALTER TABLE customization_orders ADD COLUMN ai_image_data MEDIUMTEXT NULL");
        ensureColumn("ai_image_model", "ALTER TABLE customization_orders ADD COLUMN ai_image_model VARCHAR(80) NULL");
        ensureColumn("ai_image_request_id", "ALTER TABLE customization_orders ADD COLUMN ai_image_request_id VARCHAR(120) NULL");
    }

    private void ensureColumn(String columnName, String alterSql) {
        if (!hasColumn("customization_orders", columnName)) {
            jdbcTemplate.execute(alterSql);
        }
    }

    private final RowMapper<CustomOrder> rowMapper = (rs, rowNum) -> {
        CustomOrder order = new CustomOrder();
        order.setId(rs.getLong("id"));
        order.setOrderNo(rs.getString("order_no"));
        long userId = rs.getLong("user_id");
        order.setUserId(rs.wasNull() ? null : userId);
        order.setTemplateId(rs.getLong("template_id"));
        order.setTemplateName(rs.getString("template_name"));
        order.setCategoryId(rs.getLong("category_id"));
        order.setCategoryCode(rs.getString("category_code"));
        order.setCategoryName(rs.getString("category_name"));
        order.setCustomTitle(rs.getString("order_title"));
        order.setCulturalIdea(rs.getString("style_text"));
        order.setCulturalElements(rs.getString("cultural_elements"));
        order.setAssetDescription(rs.getString("asset_description"));
        order.setColorScheme(rs.getString("color_scheme"));
        order.setSizeNote(rs.getString("size_note"));
        order.setBudget(rs.getBigDecimal("budget_price"));
        order.setEstimatedPrice(rs.getBigDecimal("estimated_price"));
        order.setQuantity(rs.getInt("quantity"));
        order.setReceiverName(rs.getString("receiver_name"));
        order.setReceiverPhone(rs.getString("receiver_phone"));
        order.setReceiverAddress(rs.getString("receiver_address"));
        long inheritorId = rs.getLong("inheritor_id");
        order.setInheritorUserId(rs.wasNull() ? null : inheritorId);
        order.setInheritorName(rs.getString("inheritor_name"));
        long artisanId = rs.getLong("craftsman_id");
        order.setArtisanUserId(rs.wasNull() ? null : artisanId);
        order.setArtisanName(rs.getString("artisan_name"));
        order.setMatchingNote(rs.getString("admin_note"));
        if (hasAiTitleSuggestionColumn) {
            order.setAiTitleSuggestion(rs.getString("ai_title_suggestion"));
        }
        if (hasAiSellingCopyColumn) {
            order.setAiSellingCopy(rs.getString("ai_selling_copy"));
        }
        if (hasAiDesignPromptColumn) {
            order.setAiDesignPrompt(rs.getString("ai_design_prompt"));
        }
        if (hasAiCraftPromptColumn) {
            order.setAiCraftPrompt(rs.getString("ai_craft_prompt"));
        }
        if (hasAiPackagingSuggestionColumn) {
            order.setAiPackagingSuggestion(rs.getString("ai_packaging_suggestion"));
        }
        if (hasAiKeywordsColumn) {
            order.setAiKeywords(parseKeywords(rs.getString("ai_keywords")));
        } else {
            order.setAiKeywords(List.of());
        }
        if (hasAiModelColumn) {
            order.setAiModel(rs.getString("ai_model"));
        }
        if (hasAiRequestIdColumn) {
            order.setAiRequestId(rs.getString("ai_request_id"));
        }
        if (hasAiImagePromptColumn) {
            order.setAiImagePrompt(rs.getString("ai_image_prompt"));
        }
        if (hasAiImageRevisedPromptColumn) {
            order.setAiImageRevisedPrompt(rs.getString("ai_image_revised_prompt"));
        }
        if (hasAiImageDataColumn) {
            order.setAiImageDataUrl(rs.getString("ai_image_data"));
        }
        if (hasAiImageModelColumn) {
            order.setAiImageModel(rs.getString("ai_image_model"));
        }
        if (hasAiImageRequestIdColumn) {
            order.setAiImageRequestId(rs.getString("ai_image_request_id"));
        }
        order.setStatus(rs.getString("status"));
        if (rs.getTimestamp("created_at") != null) {
            order.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        }
        if (rs.getTimestamp("updated_at") != null) {
            order.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
        }
        return order;
    };

    public boolean isSchemaAvailable() {
        return schemaAvailable;
    }

    public Long insert(CustomOrder order) {
        if (!schemaAvailable) {
            return null;
        }
        List<InsertBinding> bindings = buildInsertBindings(order);
        String columns = bindings.stream().map(InsertBinding::column).collect(Collectors.joining(", "));
        String placeholders = String.join(", ", Collections.nCopies(bindings.size(), "?"));
        String sql = "INSERT INTO customization_orders(" + columns + ") VALUES(" + placeholders + ")";

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < bindings.size(); i++) {
                InsertBinding binding = bindings.get(i);
                if (binding.value() == null) {
                    ps.setNull(i + 1, binding.sqlType());
                } else {
                    ps.setObject(i + 1, binding.value(), binding.sqlType());
                }
            }
            return ps;
        }, keyHolder);
        return keyHolder.getKey() == null ? null : keyHolder.getKey().longValue();
    }

    public Optional<CustomOrder> findById(Long id) {
        if (!schemaAvailable) {
            return Optional.empty();
        }
        List<CustomOrder> list = jdbcTemplate.query(
                baseSelectSql() + " WHERE co.id = ? LIMIT 1",
                rowMapper,
                id
        );
        return list.stream().findFirst();
    }

    public List<CustomOrder> listByUser(Long userId) {
        if (!schemaAvailable || userId == null) {
            return List.of();
        }
        return jdbcTemplate.query(
                baseSelectSql() + " WHERE co.user_id = ? ORDER BY co.created_at DESC",
                rowMapper,
                userId
        );
    }

    public long countOrders(String status) {
        if (!schemaAvailable) {
            return 0L;
        }
        StringBuilder sql = new StringBuilder("SELECT COUNT(1) FROM customization_orders co WHERE 1=1");
        List<Object> args = new ArrayList<>();
        appendStatusFilter(sql, args, status);
        Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
        return count == null ? 0L : count;
    }

    public List<CustomOrder> listAllPaged(String status, int offset, int limit) {
        if (!schemaAvailable) {
            return List.of();
        }
        int safeOffset = Math.max(0, offset);
        int safeLimit = Math.max(1, limit);
        StringBuilder sql = new StringBuilder(baseSelectSql() + " WHERE 1=1");
        List<Object> args = new ArrayList<>();
        appendStatusFilter(sql, args, status);
        sql.append(" ORDER BY co.created_at DESC LIMIT ? OFFSET ?");
        args.add(safeLimit);
        args.add(safeOffset);
        return jdbcTemplate.query(sql.toString(), rowMapper, args.toArray());
    }

    public int updateStatus(Long orderId, String status) {
        if (!schemaAvailable) {
            return 0;
        }
        return jdbcTemplate.update(
                "UPDATE customization_orders SET status = ? WHERE id = ?",
                status,
                orderId
        );
    }

    public int updateArtisanAssignment(Long orderId, Long artisanUserId, String artisanName, String matchingNote, String status) {
        if (!schemaAvailable) {
            return 0;
        }
        return jdbcTemplate.update(
                "UPDATE customization_orders SET craftsman_id = ?, admin_note = ?, status = ? WHERE id = ?",
                artisanUserId,
                matchingNote,
                status,
                orderId
        );
    }

    private List<InsertBinding> buildInsertBindings(CustomOrder order) {
        List<InsertBinding> bindings = new ArrayList<>();
        bindings.add(new InsertBinding("order_no", order.getOrderNo(), Types.VARCHAR));
        bindings.add(new InsertBinding("user_id", order.getUserId(), Types.BIGINT));
        bindings.add(new InsertBinding("template_id", order.getTemplateId(), Types.BIGINT));
        bindings.add(new InsertBinding("template_name", order.getTemplateName(), Types.VARCHAR));
        bindings.add(new InsertBinding("craft_type", order.getCategoryCode(), Types.VARCHAR));
        bindings.add(new InsertBinding("order_title", order.getCustomTitle(), Types.VARCHAR));
        bindings.add(new InsertBinding("style_text", order.getCulturalIdea(), Types.LONGVARCHAR));
        bindings.add(new InsertBinding("cultural_elements", order.getCulturalElements(), Types.LONGVARCHAR));
        bindings.add(new InsertBinding("asset_description", order.getAssetDescription(), Types.LONGVARCHAR));
        bindings.add(new InsertBinding("color_scheme", order.getColorScheme(), Types.VARCHAR));
        bindings.add(new InsertBinding("size_note", order.getSizeNote(), Types.VARCHAR));
        bindings.add(new InsertBinding("budget_price", order.getBudget(), Types.DECIMAL));
        bindings.add(new InsertBinding("estimated_price", order.getEstimatedPrice(), Types.DECIMAL));
        bindings.add(new InsertBinding("quantity", order.getQuantity() == null ? 1 : order.getQuantity(), Types.INTEGER));
        bindings.add(new InsertBinding("receiver_name", order.getReceiverName(), Types.VARCHAR));
        bindings.add(new InsertBinding("receiver_phone", order.getReceiverPhone(), Types.VARCHAR));
        bindings.add(new InsertBinding("receiver_address", order.getReceiverAddress(), Types.VARCHAR));
        bindings.add(new InsertBinding("inheritor_id", order.getInheritorUserId(), Types.BIGINT));
        bindings.add(new InsertBinding("craftsman_id", order.getArtisanUserId(), Types.BIGINT));
        bindings.add(new InsertBinding("admin_note", order.getMatchingNote(), Types.VARCHAR));
        bindings.add(new InsertBinding("status", order.getStatus(), Types.VARCHAR));

        addOptionalBinding(bindings, hasAiTitleSuggestionColumn, "ai_title_suggestion", order.getAiTitleSuggestion(), Types.VARCHAR);
        addOptionalBinding(bindings, hasAiSellingCopyColumn, "ai_selling_copy", order.getAiSellingCopy(), Types.LONGVARCHAR);
        addOptionalBinding(bindings, hasAiDesignPromptColumn, "ai_design_prompt", order.getAiDesignPrompt(), Types.LONGVARCHAR);
        addOptionalBinding(bindings, hasAiCraftPromptColumn, "ai_craft_prompt", order.getAiCraftPrompt(), Types.LONGVARCHAR);
        addOptionalBinding(bindings, hasAiPackagingSuggestionColumn, "ai_packaging_suggestion", order.getAiPackagingSuggestion(), Types.LONGVARCHAR);
        addOptionalBinding(bindings, hasAiKeywordsColumn, "ai_keywords", joinKeywords(order.getAiKeywords()), Types.LONGVARCHAR);
        addOptionalBinding(bindings, hasAiModelColumn, "ai_model", order.getAiModel(), Types.VARCHAR);
        addOptionalBinding(bindings, hasAiRequestIdColumn, "ai_request_id", order.getAiRequestId(), Types.VARCHAR);
        addOptionalBinding(bindings, hasAiImagePromptColumn, "ai_image_prompt", order.getAiImagePrompt(), Types.LONGVARCHAR);
        addOptionalBinding(bindings, hasAiImageRevisedPromptColumn, "ai_image_revised_prompt", order.getAiImageRevisedPrompt(), Types.LONGVARCHAR);
        addOptionalBinding(bindings, hasAiImageDataColumn, "ai_image_data", order.getAiImageDataUrl(), Types.LONGVARCHAR);
        addOptionalBinding(bindings, hasAiImageModelColumn, "ai_image_model", order.getAiImageModel(), Types.VARCHAR);
        addOptionalBinding(bindings, hasAiImageRequestIdColumn, "ai_image_request_id", order.getAiImageRequestId(), Types.VARCHAR);
        return bindings;
    }

    private void addOptionalBinding(List<InsertBinding> bindings, boolean enabled, String column, Object value, int sqlType) {
        if (enabled) {
            bindings.add(new InsertBinding(column, value, sqlType));
        }
    }

    private String baseSelectSql() {
        return "SELECT co.*, c.id AS category_id, c.code AS category_code, c.name AS category_name, " +
                "hi.name AS inheritor_name, hc.name AS artisan_name " +
                "FROM customization_orders co " +
                "JOIN knowledge_categories c ON co.craft_type = c.code " +
                "LEFT JOIN heritage_inheritors hi ON co.inheritor_id = hi.id " +
                "LEFT JOIN heritage_craftsmen hc ON co.craftsman_id = hc.id";
    }

    private void appendStatusFilter(StringBuilder sql, List<Object> args, String status) {
        if (status == null || status.isBlank()) {
            return;
        }
        sql.append(" AND UPPER(co.status) = ?");
        args.add(status.trim().toUpperCase());
    }

    private List<String> parseKeywords(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        String[] pieces = raw.split("[,\\uFF0C\\u3001\\n]+");
        List<String> result = new ArrayList<>();
        for (String piece : pieces) {
            String value = piece == null ? "" : piece.trim();
            if (!value.isEmpty() && !result.contains(value)) {
                result.add(value);
            }
        }
        return result;
    }

    private String joinKeywords(List<String> keywords) {
        if (keywords == null || keywords.isEmpty()) {
            return null;
        }
        return keywords.stream()
                .map(item -> item == null ? "" : item.trim())
                .filter(item -> !item.isEmpty())
                .distinct()
                .collect(Collectors.joining(", "));
    }

    private boolean hasTable(String tableName) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM information_schema.TABLES " +
                        "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ?",
                Integer.class,
                tableName
        );
        return count != null && count > 0;
    }

    private boolean hasColumn(String tableName, String columnName) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM information_schema.COLUMNS " +
                        "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?",
                Integer.class,
                tableName,
                columnName
        );
        return count != null && count > 0;
    }

    private record InsertBinding(String column, Object value, int sqlType) {
    }
}
