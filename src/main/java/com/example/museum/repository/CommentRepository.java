package com.example.museum.repository;

import com.example.museum.model.NewsComment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

@Repository
public class CommentRepository {
    private final JdbcTemplate jdbcTemplate;
    private final String commentUserNameExpr;
    private final String postAuthorNameExpr;

    public CommentRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        boolean hasDisplayName = hasColumn("users", "display_name");
        this.commentUserNameExpr = hasDisplayName
                ? "COALESCE(u.display_name, u.username)"
                : "u.username";
        this.postAuthorNameExpr = hasDisplayName
                ? "COALESCE(pu.display_name, pu.username)"
                : "pu.username";
    }

    private final RowMapper<NewsComment> rowMapper = (rs, rowNum) -> {
        NewsComment comment = new NewsComment();
        comment.setId(rs.getLong("id"));
        comment.setPostId(rs.getLong("post_id"));
        comment.setUserId(rs.getLong("user_id"));
        comment.setUserName(rs.getString("display_name"));
        comment.setContent(rs.getString("content"));
        comment.setStatus(rs.getInt("status"));
        comment.setPostTitle(getString(rs, "post_title"));
        comment.setPostType(getString(rs, "post_type"));
        comment.setPostAuthorName(getString(rs, "post_author_name"));
        if (rs.getTimestamp("created_at") != null) {
            comment.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        }
        return comment;
    };

    public List<NewsComment> listByPostId(Long postId) {
        return jdbcTemplate.query(
                "SELECT c.*, " + commentUserNameExpr + " AS display_name FROM news_comments c " +
                "JOIN users u ON c.user_id = u.id WHERE c.post_id = ? AND c.status = 1 ORDER BY c.created_at DESC",
                rowMapper,
                postId
        );
    }

    public List<NewsComment> listByUserId(Long userId, Integer limit) {
        StringBuilder sql = new StringBuilder(
                "SELECT c.*, " + commentUserNameExpr + " AS display_name, " +
                        "p.title AS post_title, p.type AS post_type, " + postAuthorNameExpr + " AS post_author_name " +
                        "FROM news_comments c " +
                        "JOIN users u ON c.user_id = u.id " +
                        "JOIN news_posts p ON c.post_id = p.id " +
                        "JOIN users pu ON p.author_id = pu.id " +
                        "WHERE c.user_id = ? AND c.status = 1 AND p.status = 1 " +
                        "ORDER BY c.created_at DESC"
        );
        List<Object> args = new ArrayList<>();
        args.add(userId);
        if (limit != null && limit > 0) {
            sql.append(" LIMIT ?");
            args.add(limit);
        }
        return jdbcTemplate.query(sql.toString(), rowMapper, args.toArray());
    }

    public int countByUserId(Long userId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM news_comments WHERE user_id = ? AND status = 1",
                Integer.class,
                userId
        );
        return count == null ? 0 : count;
    }

    public Long insert(Long postId, Long userId, String content) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO news_comments(post_id, user_id, content) VALUES(?,?,?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setLong(1, postId);
            ps.setLong(2, userId);
            ps.setString(3, content);
            return ps;
        }, keyHolder);
        return keyHolder.getKey() == null ? null : keyHolder.getKey().longValue();
    }

    private boolean hasColumn(String tableName, String columnName) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM information_schema.COLUMNS " +
                        "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?",
                Integer.class,
                tableName, columnName
        );
        return count != null && count > 0;
    }

    private String getString(ResultSet rs, String columnName) throws SQLException {
        try {
            return rs.getString(columnName);
        } catch (SQLException ex) {
            return null;
        }
    }
}
