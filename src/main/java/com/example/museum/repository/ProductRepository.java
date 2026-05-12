package com.example.museum.repository;

import com.example.museum.model.Product;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class ProductRepository {
    private final JdbcTemplate jdbcTemplate;

    public ProductRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<Product> rowMapper = (rs, rowNum) -> {
        Product product = new Product();
        product.setId(rs.getLong("id"));
        product.setName(rs.getString("name"));
        product.setDescription(rs.getString("description"));
        product.setPrice(rs.getBigDecimal("price"));
        product.setOriginalPrice(rs.getBigDecimal("original_price"));
        product.setProductType(rs.getString("product_type"));
        product.setImageUrl(rs.getString("image_url"));
        product.setStock(rs.getInt("stock"));
        product.setSold(rs.getInt("sold"));
        product.setStatus(rs.getInt("status"));
        if (rs.getTimestamp("created_at") != null) {
            product.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        }
        return product;
    };

    public List<Product> listProducts(String type, String keyword) {
        StringBuilder sql = new StringBuilder("SELECT * FROM products WHERE status = 1");
        List<Object> args = new ArrayList<>();
        if (type != null && !type.isBlank()) {
            sql.append(" AND product_type = ?");
            args.add(type);
        }
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (name LIKE ? OR description LIKE ?)");
            String like = "%" + keyword + "%";
            args.add(like);
            args.add(like);
        }
        sql.append(" ORDER BY id DESC");
        return jdbcTemplate.query(sql.toString(), rowMapper, args.toArray());
    }

    public Optional<Product> findById(Long id) {
        List<Product> list = jdbcTemplate.query(
                "SELECT * FROM products WHERE id = ?",
                rowMapper,
                id
        );
        return list.stream().findFirst();
    }

    public int decreaseStock(Long id, int qty) {
        return jdbcTemplate.update(
                "UPDATE products SET stock = stock - ?, sold = sold + ? WHERE id = ? AND stock >= ?",
                qty, qty, id, qty
        );
    }

    public int restoreStock(Long id, int qty) {
        return jdbcTemplate.update(
                "UPDATE products SET stock = stock + ?, sold = CASE WHEN sold >= ? THEN sold - ? ELSE 0 END WHERE id = ?",
                qty, qty, qty, id
        );
    }

    public long countProducts() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(1) FROM products WHERE status = 1", Long.class);
        return count == null ? 0L : count;
    }

    public List<Product> listLowStock(int limit) {
        int size = Math.max(1, limit);
        return jdbcTemplate.query(
                "SELECT * FROM products WHERE status = 1 ORDER BY stock ASC, id DESC LIMIT ?",
                rowMapper,
                size
        );
    }
}
