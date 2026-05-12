package com.example.museum.repository;

import com.example.museum.model.CustomOrder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class CustomOrderRepository {
    private final JdbcTemplate jdbcTemplate;
    private final boolean schemaAvailable;

    public CustomOrderRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.schemaAvailable = hasTable("customization_orders")
                && hasColumn("customization_orders", "cultural_elements")
                && hasColumn("customization_orders", "asset_description")
                && hasColumn("customization_orders", "color_scheme")
                && hasColumn("customization_orders", "size_note")
                && hasColumn("customization_orders", "estimated_price")
                && hasColumn("customization_orders", "quantity")
                && hasColumn("customization_orders", "receiver_name")
                && hasColumn("customization_orders", "receiver_phone")
                && hasColumn("customization_orders", "receiver_address");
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
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO customization_orders(order_no, user_id, template_id, template_name, craft_type, order_title, " +
                            "style_text, cultural_elements, asset_description, color_scheme, size_note, budget_price, estimated_price, " +
                            "quantity, receiver_name, receiver_phone, receiver_address, inheritor_id, craftsman_id, admin_note, status) " +
                            "VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setString(1, order.getOrderNo());
            setNullableLong(ps, 2, order.getUserId());
            ps.setLong(3, order.getTemplateId());
            ps.setString(4, order.getTemplateName());
            ps.setString(5, order.getCategoryCode());
            ps.setString(6, order.getCustomTitle());
            ps.setString(7, order.getCulturalIdea());
            ps.setString(8, order.getCulturalElements());
            ps.setString(9, order.getAssetDescription());
            ps.setString(10, order.getColorScheme());
            ps.setString(11, order.getSizeNote());
            if (order.getBudget() == null) {
                ps.setNull(12, java.sql.Types.DECIMAL);
            } else {
                ps.setBigDecimal(12, order.getBudget());
            }
            ps.setBigDecimal(13, order.getEstimatedPrice());
            ps.setInt(14, order.getQuantity() == null ? 1 : order.getQuantity());
            ps.setString(15, order.getReceiverName());
            ps.setString(16, order.getReceiverPhone());
            ps.setString(17, order.getReceiverAddress());
            setNullableLong(ps, 18, order.getInheritorUserId());
            setNullableLong(ps, 19, order.getArtisanUserId());
            ps.setString(20, order.getMatchingNote());
            ps.setString(21, order.getStatus());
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

    private void setNullableLong(PreparedStatement ps, int index, Long value) throws java.sql.SQLException {
        if (value == null) {
            ps.setNull(index, java.sql.Types.BIGINT);
        } else {
            ps.setLong(index, value);
        }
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
}
