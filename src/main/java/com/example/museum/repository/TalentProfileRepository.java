package com.example.museum.repository;

import com.example.museum.model.TalentProfile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class TalentProfileRepository {
    private final JdbcTemplate jdbcTemplate;
    private final boolean schemaAvailable;

    public TalentProfileRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.schemaAvailable = hasTable("heritage_inheritors") && hasTable("heritage_craftsmen") && hasTable("customization_orders");
    }

    private final RowMapper<TalentProfile> rowMapper = (rs, rowNum) -> {
        TalentProfile profile = new TalentProfile();
        profile.setId(rs.getLong("id"));
        profile.setUserId(rs.getLong("user_id"));
        profile.setUsername(rs.getString("username"));
        profile.setDisplayName(rs.getString("display_name"));
        profile.setTalentType(rs.getString("talent_type"));
        profile.setCategoryId(rs.getLong("category_id"));
        profile.setCategoryCode(rs.getString("category_code"));
        profile.setCategoryName(rs.getString("category_name"));
        profile.setTitle(rs.getString("title"));
        profile.setIntro(rs.getString("intro"));
        profile.setMaxActiveOrders(rs.getInt("max_active_orders"));
        profile.setStatus(rs.getInt("status"));
        profile.setActiveOrderCount(rs.getInt("active_order_count"));
        if (rs.getTimestamp("created_at") != null) {
            profile.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        }
        return profile;
    };

    public boolean isSchemaAvailable() {
        return schemaAvailable;
    }

    public Optional<TalentProfile> findBestMatch(String talentType, Long categoryId) {
        if (!schemaAvailable || categoryId == null || talentType == null || talentType.isBlank()) {
            return Optional.empty();
        }
        String normalizedType = talentType.trim().toUpperCase();
        List<TalentProfile> list;
        if ("ARTISAN".equals(normalizedType)) {
            String activeLoadExpr = "(SELECT COUNT(1) FROM customization_orders co WHERE co.craftsman_id = hc.id " +
                    "AND co.status NOT IN ('COMPLETED', 'CANCELLED'))";
            list = jdbcTemplate.query(
                    "SELECT hc.id, hc.id AS user_id, hc.name AS username, hc.name AS display_name, " +
                            "'ARTISAN' AS talent_type, c.id AS category_id, c.code AS category_code, c.name AS category_name, " +
                            "hc.skill_tag AS title, hc.skill_tag AS intro, hc.capacity AS max_active_orders, hc.status, " +
                            activeLoadExpr + " AS active_order_count, hc.created_at " +
                            "FROM heritage_craftsmen hc " +
                            "JOIN knowledge_categories c ON hc.craft_type = c.code " +
                            "WHERE hc.status = 1 AND c.id = ? " +
                            "AND (hc.capacity IS NULL OR hc.capacity <= 0 OR " + activeLoadExpr + " < hc.capacity) " +
                            "ORDER BY active_order_count ASC, hc.id ASC LIMIT 1",
                    rowMapper,
                    categoryId
            );
        } else {
            String activeLoadExpr = "(SELECT COUNT(1) FROM customization_orders co WHERE co.inheritor_id = hi.id " +
                    "AND co.status NOT IN ('COMPLETED', 'CANCELLED'))";
            list = jdbcTemplate.query(
                    "SELECT hi.id, hi.id AS user_id, hi.name AS username, hi.name AS display_name, " +
                            "'INHERITOR' AS talent_type, c.id AS category_id, c.code AS category_code, c.name AS category_name, " +
                            "hi.level AS title, hi.profile AS intro, 999 AS max_active_orders, hi.status, " +
                            activeLoadExpr + " AS active_order_count, hi.created_at " +
                            "FROM heritage_inheritors hi " +
                            "JOIN knowledge_categories c ON hi.craft_type = c.code " +
                            "WHERE hi.status = 1 AND c.id = ? " +
                            "ORDER BY active_order_count ASC, hi.id ASC LIMIT 1",
                    rowMapper,
                    categoryId
            );
        }
        return list.stream().findFirst();
    }

    public Optional<TalentProfile> findByUserAndTypeAndCategory(Long userId, String talentType, Long categoryId) {
        if (!schemaAvailable || userId == null || categoryId == null || talentType == null || talentType.isBlank()) {
            return Optional.empty();
        }
        String normalizedType = talentType.trim().toUpperCase();
        List<TalentProfile> list;
        if ("ARTISAN".equals(normalizedType)) {
            String activeLoadExpr = "(SELECT COUNT(1) FROM customization_orders co WHERE co.craftsman_id = hc.id " +
                    "AND co.status NOT IN ('COMPLETED', 'CANCELLED'))";
            list = jdbcTemplate.query(
                    "SELECT hc.id, hc.id AS user_id, hc.name AS username, hc.name AS display_name, " +
                            "'ARTISAN' AS talent_type, c.id AS category_id, c.code AS category_code, c.name AS category_name, " +
                            "hc.skill_tag AS title, hc.skill_tag AS intro, hc.capacity AS max_active_orders, hc.status, " +
                            activeLoadExpr + " AS active_order_count, hc.created_at " +
                            "FROM heritage_craftsmen hc " +
                            "JOIN knowledge_categories c ON hc.craft_type = c.code " +
                            "WHERE hc.status = 1 AND hc.id = ? AND c.id = ? LIMIT 1",
                    rowMapper,
                    userId,
                    categoryId
            );
        } else {
            String activeLoadExpr = "(SELECT COUNT(1) FROM customization_orders co WHERE co.inheritor_id = hi.id " +
                    "AND co.status NOT IN ('COMPLETED', 'CANCELLED'))";
            list = jdbcTemplate.query(
                    "SELECT hi.id, hi.id AS user_id, hi.name AS username, hi.name AS display_name, " +
                            "'INHERITOR' AS talent_type, c.id AS category_id, c.code AS category_code, c.name AS category_name, " +
                            "hi.level AS title, hi.profile AS intro, 999 AS max_active_orders, hi.status, " +
                            activeLoadExpr + " AS active_order_count, hi.created_at " +
                            "FROM heritage_inheritors hi " +
                            "JOIN knowledge_categories c ON hi.craft_type = c.code " +
                            "WHERE hi.status = 1 AND hi.id = ? AND c.id = ? LIMIT 1",
                    rowMapper,
                    userId,
                    categoryId
            );
        }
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
