package com.example.museum.repository;

import com.example.museum.model.KnowledgeCategory;
import com.example.museum.model.KnowledgeItem;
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
public class KnowledgeRepository {
    private final JdbcTemplate jdbcTemplate;

    public KnowledgeRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<KnowledgeCategory> categoryMapper = (rs, rowNum) -> {
        KnowledgeCategory category = new KnowledgeCategory();
        category.setId(rs.getLong("id"));
        category.setCode(rs.getString("code"));
        category.setName(rs.getString("name"));
        category.setSortOrder(rs.getInt("sort_order"));
        return category;
    };

    private final RowMapper<KnowledgeItem> itemMapper = (rs, rowNum) -> {
        KnowledgeItem item = new KnowledgeItem();
        item.setId(rs.getLong("id"));
        item.setCategoryId(rs.getLong("category_id"));
        item.setCategoryCode(rs.getString("code"));
        item.setCategoryName(rs.getString("name"));
        item.setTitle(rs.getString("title"));
        item.setImageUrl(rs.getString("image_url"));
        item.setDescription(rs.getString("description"));
        if (rs.getTimestamp("created_at") != null) {
            item.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        }
        return item;
    };

    public List<KnowledgeCategory> listCategories() {
        return jdbcTemplate.query(
                "SELECT * FROM knowledge_categories ORDER BY sort_order ASC, id ASC",
                categoryMapper
        );
    }

    public List<KnowledgeItem> listItems(String categoryCode, String keyword) {
        StringBuilder sql = new StringBuilder(
                "SELECT i.*, c.code, c.name FROM knowledge_items i " +
                "JOIN knowledge_categories c ON i.category_id = c.id WHERE 1=1"
        );
        List<Object> args = new ArrayList<>();
        appendItemFilters(sql, args, categoryCode, keyword);
        sql.append(" ORDER BY i.id DESC");
        return jdbcTemplate.query(sql.toString(), itemMapper, args.toArray());
    }

    public long countItems(String categoryCode, String keyword) {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(1) FROM knowledge_items i " +
                        "JOIN knowledge_categories c ON i.category_id = c.id WHERE 1=1"
        );
        List<Object> args = new ArrayList<>();
        appendItemFilters(sql, args, categoryCode, keyword);
        Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
        return count == null ? 0L : count;
    }

    public List<KnowledgeItem> listItemsPaged(String categoryCode, String keyword, int offset, int limit) {
        int safeOffset = Math.max(0, offset);
        int safeLimit = Math.max(1, limit);
        StringBuilder sql = new StringBuilder(
                "SELECT i.*, c.code, c.name FROM knowledge_items i " +
                        "JOIN knowledge_categories c ON i.category_id = c.id WHERE 1=1"
        );
        List<Object> args = new ArrayList<>();
        appendItemFilters(sql, args, categoryCode, keyword);
        sql.append(" ORDER BY i.id DESC LIMIT ? OFFSET ?");
        args.add(safeLimit);
        args.add(safeOffset);
        return jdbcTemplate.query(sql.toString(), itemMapper, args.toArray());
    }

    public Optional<KnowledgeItem> findById(Long id) {
        List<KnowledgeItem> list = jdbcTemplate.query(
                "SELECT i.*, c.code, c.name FROM knowledge_items i " +
                "JOIN knowledge_categories c ON i.category_id = c.id WHERE i.id = ?",
                itemMapper,
                id
        );
        return list.stream().findFirst();
    }

    public long countItems() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(1) FROM knowledge_items", Long.class);
        return count == null ? 0L : count;
    }

    public Optional<KnowledgeCategory> findCategoryById(Long id) {
        List<KnowledgeCategory> list = jdbcTemplate.query(
                "SELECT * FROM knowledge_categories WHERE id = ? LIMIT 1",
                categoryMapper,
                id
        );
        return list.stream().findFirst();
    }

    public Optional<KnowledgeCategory> findCategoryByCode(String code) {
        List<KnowledgeCategory> list = jdbcTemplate.query(
                "SELECT * FROM knowledge_categories WHERE code = ? LIMIT 1",
                categoryMapper,
                code
        );
        return list.stream().findFirst();
    }

    public Optional<KnowledgeCategory> findCategoryByCodeExcludingId(String code, Long id) {
        List<KnowledgeCategory> list = jdbcTemplate.query(
                "SELECT * FROM knowledge_categories WHERE code = ? AND id <> ? LIMIT 1",
                categoryMapper,
                code, id
        );
        return list.stream().findFirst();
    }

    public Long insertCategory(KnowledgeCategory category) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO knowledge_categories(code, name, sort_order) VALUES(?,?,?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setString(1, category.getCode());
            ps.setString(2, category.getName());
            ps.setInt(3, category.getSortOrder() == null ? 0 : category.getSortOrder());
            return ps;
        }, keyHolder);
        return keyHolder.getKey() == null ? null : keyHolder.getKey().longValue();
    }

    public int updateCategory(Long id, String code, String name, Integer sortOrder) {
        return jdbcTemplate.update(
                "UPDATE knowledge_categories SET code = ?, name = ?, sort_order = ? WHERE id = ?",
                code, name, sortOrder == null ? 0 : sortOrder, id
        );
    }

    public int deleteCategory(Long id) {
        return jdbcTemplate.update("DELETE FROM knowledge_categories WHERE id = ?", id);
    }

    public Long insertItem(KnowledgeItem item) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO knowledge_items(category_id, title, image_url, description) VALUES(?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setLong(1, item.getCategoryId());
            ps.setString(2, item.getTitle());
            ps.setString(3, item.getImageUrl());
            ps.setString(4, item.getDescription());
            return ps;
        }, keyHolder);
        return keyHolder.getKey() == null ? null : keyHolder.getKey().longValue();
    }

    public int updateItem(Long id, Long categoryId, String title, String imageUrl, String description) {
        return jdbcTemplate.update(
                "UPDATE knowledge_items SET category_id = ?, title = ?, image_url = ?, description = ? WHERE id = ?",
                categoryId, title, imageUrl, description, id
        );
    }

    public int deleteItem(Long id) {
        return jdbcTemplate.update("DELETE FROM knowledge_items WHERE id = ?", id);
    }

    private void appendItemFilters(StringBuilder sql, List<Object> args, String categoryCode, String keyword) {
        if (categoryCode != null && !categoryCode.isBlank()) {
            sql.append(" AND c.code = ?");
            args.add(categoryCode.trim());
        }
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (i.title LIKE ? OR i.description LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            args.add(like);
            args.add(like);
        }
    }
}
