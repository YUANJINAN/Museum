package com.example.museum.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Repository
public class FavoriteRepository {
    private final JdbcTemplate jdbcTemplate;

    public FavoriteRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean exists(Long postId, Long userId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM post_favorites WHERE post_id = ? AND user_id = ?",
                Integer.class,
                postId, userId
        );
        return count != null && count > 0;
    }

    public int insert(Long postId, Long userId) {
        return jdbcTemplate.update(
                "INSERT INTO post_favorites(post_id, user_id) VALUES(?,?)",
                postId, userId
        );
    }

    public int delete(Long postId, Long userId) {
        return jdbcTemplate.update(
                "DELETE FROM post_favorites WHERE post_id = ? AND user_id = ?",
                postId, userId
        );
    }

    public Set<Long> listPostIdsByUser(Long userId, List<Long> postIds) {
        if (userId == null || postIds == null || postIds.isEmpty()) {
            return Set.of();
        }
        List<Object> args = new ArrayList<>();
        args.add(userId);
        args.addAll(postIds);
        String placeholders = String.join(",", Collections.nCopies(postIds.size(), "?"));
        List<Long> ids = jdbcTemplate.query(
                "SELECT post_id FROM post_favorites WHERE user_id = ? AND post_id IN (" + placeholders + ")",
                (rs, rowNum) -> rs.getLong("post_id"),
                args.toArray()
        );
        return new HashSet<>(ids);
    }

    public int countByUser(Long userId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM post_favorites WHERE user_id = ?",
                Integer.class,
                userId
        );
        return count == null ? 0 : count;
    }
}
