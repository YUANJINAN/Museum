package com.example.museum.repository;

import com.example.museum.model.CustomProductTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class CustomTemplateRepository {
    private final JdbcTemplate jdbcTemplate;
    private final boolean schemaAvailable;

    public CustomTemplateRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.schemaAvailable = hasTable("cultural_templates");
    }

    private final RowMapper<CustomProductTemplate> rowMapper = (rs, rowNum) -> {
        CustomProductTemplate template = new CustomProductTemplate();
        template.setId(rs.getLong("id"));
        template.setCategoryId(rs.getLong("category_id"));
        template.setCategoryCode(rs.getString("category_code"));
        template.setCategoryName(rs.getString("category_name"));
        template.setName(rs.getString("name"));
        template.setDescription(rs.getString("description"));
        template.setImageUrl(rs.getString("image_url"));
        template.setBasePrice(rs.getBigDecimal("base_price"));
        template.setMaterialGuide(rs.getString("material_guide"));
        template.setResourceSummary(rs.getString("resource_summary"));
        template.setStatus(rs.getInt("status"));
        if (rs.getTimestamp("created_at") != null) {
            template.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        }
        return template;
    };

    public boolean isSchemaAvailable() {
        return schemaAvailable;
    }

    public List<CustomProductTemplate> listActiveTemplates() {
        if (!schemaAvailable) {
            return List.of();
        }
        return jdbcTemplate.query(
                "SELECT t.id, c.id AS category_id, c.code AS category_code, c.name AS category_name, " +
                        "t.name, t.base_description AS description, t.preview_image AS image_url, " +
                        "t.base_price, t.reference_materials AS material_guide, t.base_description AS resource_summary, " +
                        "t.status, t.created_at " +
                        "FROM cultural_templates t " +
                        "JOIN knowledge_categories c ON t.craft_type = c.code " +
                        "WHERE t.status = 1 ORDER BY t.id ASC",
                rowMapper
        );
    }

    public Optional<CustomProductTemplate> findById(Long id) {
        if (!schemaAvailable) {
            return Optional.empty();
        }
        List<CustomProductTemplate> list = jdbcTemplate.query(
                "SELECT t.id, c.id AS category_id, c.code AS category_code, c.name AS category_name, " +
                        "t.name, t.base_description AS description, t.preview_image AS image_url, " +
                        "t.base_price, t.reference_materials AS material_guide, t.base_description AS resource_summary, " +
                        "t.status, t.created_at " +
                        "FROM cultural_templates t " +
                        "JOIN knowledge_categories c ON t.craft_type = c.code " +
                        "WHERE t.id = ? LIMIT 1",
                rowMapper,
                id
        );
        return list.stream().findFirst();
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
}
