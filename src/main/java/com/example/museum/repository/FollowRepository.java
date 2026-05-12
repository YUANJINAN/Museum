package com.example.museum.repository;

import com.example.museum.dto.FollowedAuthorSummary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Repository
public class FollowRepository {
    private final JdbcTemplate jdbcTemplate;
    private final String followeeNameExpr;

    public FollowRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.followeeNameExpr = hasColumn("users", "display_name")
                ? "COALESCE(u.display_name, u.username)"
                : "u.username";
    }

    public boolean exists(Long followerId, Long followeeId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM user_follows WHERE follower_id = ? AND followee_id = ?",
                Integer.class,
                followerId, followeeId
        );
        return count != null && count > 0;
    }

    public int insert(Long followerId, Long followeeId) {
        return jdbcTemplate.update(
                "INSERT INTO user_follows(follower_id, followee_id) VALUES(?,?)",
                followerId, followeeId
        );
    }

    public int delete(Long followerId, Long followeeId) {
        return jdbcTemplate.update(
                "DELETE FROM user_follows WHERE follower_id = ? AND followee_id = ?",
                followerId, followeeId
        );
    }

    public Set<Long> listFolloweeIdsByFollower(Long followerId, List<Long> followeeIds) {
        if (followerId == null || followeeIds == null || followeeIds.isEmpty()) {
            return Set.of();
        }
        List<Object> args = new ArrayList<>();
        args.add(followerId);
        args.addAll(followeeIds);
        String placeholders = String.join(",", Collections.nCopies(followeeIds.size(), "?"));
        List<Long> ids = jdbcTemplate.query(
                "SELECT followee_id FROM user_follows WHERE follower_id = ? AND followee_id IN (" + placeholders + ")",
                (rs, rowNum) -> rs.getLong("followee_id"),
                args.toArray()
        );
        return new HashSet<>(ids);
    }

    public int countFollowers(Long followeeId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM user_follows WHERE followee_id = ?",
                Integer.class,
                followeeId
        );
        return count == null ? 0 : count;
    }

    public int countByFollower(Long followerId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM user_follows WHERE follower_id = ?",
                Integer.class,
                followerId
        );
        return count == null ? 0 : count;
    }

    public List<FollowedAuthorSummary> listFollowedAuthors(Long followerId, Integer limit) {
        StringBuilder sql = new StringBuilder(
                "SELECT u.id AS author_id, u.username, " + followeeNameExpr + " AS author_name, uf.created_at AS followed_at, " +
                        "(SELECT COUNT(1) FROM user_follows f2 WHERE f2.followee_id = u.id) AS follower_count, " +
                        "(SELECT COUNT(1) FROM news_posts p WHERE p.author_id = u.id AND p.status = 1) AS post_count " +
                        "FROM user_follows uf JOIN users u ON uf.followee_id = u.id " +
                        "WHERE uf.follower_id = ? AND u.status = 1 ORDER BY uf.created_at DESC"
        );
        List<Object> args = new ArrayList<>();
        args.add(followerId);
        if (limit != null && limit > 0) {
            sql.append(" LIMIT ?");
            args.add(limit);
        }
        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> {
            FollowedAuthorSummary author = new FollowedAuthorSummary();
            author.setAuthorId(rs.getLong("author_id"));
            author.setUsername(rs.getString("username"));
            author.setAuthorName(rs.getString("author_name"));
            author.setFollowerCount(rs.getInt("follower_count"));
            author.setPostCount(rs.getInt("post_count"));
            if (rs.getTimestamp("followed_at") != null) {
                author.setFollowedAt(rs.getTimestamp("followed_at").toLocalDateTime());
            }
            return author;
        }, args.toArray());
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
}
