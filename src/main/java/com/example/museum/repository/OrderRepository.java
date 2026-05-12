package com.example.museum.repository;

import com.example.museum.model.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

@Repository
public class OrderRepository {
    private final JdbcTemplate jdbcTemplate;

    public OrderRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<Order> rowMapper = (rs, rowNum) -> {
        Order order = new Order();
        order.setId(rs.getLong("id"));
        order.setOrderNo(rs.getString("order_no"));
        long userId = rs.getLong("user_id");
        order.setUserId(rs.wasNull() ? null : userId);
        order.setProductId(rs.getLong("product_id"));
        order.setProductName(rs.getString("product_name"));
        order.setPrice(rs.getBigDecimal("price"));
        order.setQuantity(rs.getInt("quantity"));
        order.setReceiverName(rs.getString("receiver_name"));
        order.setReceiverPhone(rs.getString("receiver_phone"));
        order.setReceiverAddress(rs.getString("receiver_address"));
        order.setStatus(rs.getString("status"));
        if (rs.getTimestamp("created_at") != null) {
            order.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        }
        return order;
    };

    public Long insert(Order order) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO orders(order_no, user_id, product_id, product_name, price, quantity, receiver_name, receiver_phone, receiver_address, status) " +
                            "VALUES(?,?,?,?,?,?,?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setString(1, order.getOrderNo());
            if (order.getUserId() == null) {
                ps.setNull(2, java.sql.Types.BIGINT);
            } else {
                ps.setLong(2, order.getUserId());
            }
            ps.setLong(3, order.getProductId());
            ps.setString(4, order.getProductName());
            ps.setBigDecimal(5, order.getPrice());
            ps.setInt(6, order.getQuantity());
            ps.setString(7, order.getReceiverName());
            ps.setString(8, order.getReceiverPhone());
            ps.setString(9, order.getReceiverAddress());
            ps.setString(10, order.getStatus());
            return ps;
        }, keyHolder);
        return keyHolder.getKey() == null ? null : keyHolder.getKey().longValue();
    }

    public List<Order> listByUser(Long userId) {
        return jdbcTemplate.query(
                "SELECT * FROM orders WHERE user_id = ? ORDER BY created_at DESC",
                rowMapper,
                userId
        );
    }

    public Optional<Order> findById(Long id) {
        List<Order> list = jdbcTemplate.query(
                "SELECT * FROM orders WHERE id = ? LIMIT 1",
                rowMapper,
                id
        );
        return list.stream().findFirst();
    }

    public long countOrders() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(1) FROM orders", Long.class);
        return count == null ? 0L : count;
    }

    public List<Order> listAll(Integer limit) {
        int size = (limit == null || limit <= 0) ? 100 : limit;
        return jdbcTemplate.query(
                "SELECT * FROM orders ORDER BY created_at DESC LIMIT ?",
                rowMapper,
                size
        );
    }

    public List<Order> listAllPaged(int offset, int limit) {
        int safeOffset = Math.max(0, offset);
        int safeLimit = Math.max(1, limit);
        return jdbcTemplate.query(
                "SELECT * FROM orders ORDER BY created_at DESC LIMIT ? OFFSET ?",
                rowMapper,
                safeLimit,
                safeOffset
        );
    }

    public int updateStatus(Long orderId, String status) {
        return jdbcTemplate.update(
                "UPDATE orders SET status = ? WHERE id = ?",
                status, orderId
        );
    }

    public int updateStatusIfCurrent(Long orderId, String nextStatus, String currentStatus) {
        return jdbcTemplate.update(
                "UPDATE orders SET status = ? WHERE id = ? AND status = ?",
                nextStatus, orderId, currentStatus
        );
    }
}
