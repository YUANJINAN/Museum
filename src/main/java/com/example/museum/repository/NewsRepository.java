package com.example.museum.repository;

import com.example.museum.model.NewsPost;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class NewsRepository {
    private final JdbcTemplate jdbcTemplate;
    private final String authorNameExpr;

    public NewsRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.authorNameExpr = hasColumn("users", "display_name")
                ? "COALESCE(u.display_name, u.username)"
                : "u.username";
    }

    private final RowMapper<NewsPost> rowMapper = (rs, rowNum) -> {
        NewsPost post = new NewsPost();
        post.setId(rs.getLong("id"));
        post.setAuthorId(rs.getLong("author_id"));
        post.setAuthorName(rs.getString("author_name"));
        post.setType(rs.getString("type"));
        post.setTitle(rs.getString("title"));
        post.setContent(rs.getString("content"));
        post.setTags(rs.getString("tags"));
        post.setLikeCount(rs.getInt("like_count"));
        post.setCommentCount(rs.getInt("comment_count"));
        post.setFavoriteCount(rs.getInt("favorite_count"));
        post.setStatus(rs.getInt("status"));
        if (rs.getTimestamp("created_at") != null) {
            post.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        }
        if (rs.getTimestamp("updated_at") != null) {
            post.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
        }
        return post;
    };

    public List<NewsPost> listPosts(String type, String keyword, Long authorId) {
        return listPosts(type, keyword, authorId, null);
    }

    public List<NewsPost> listPosts(String type, String keyword, Long authorId, Integer limit) {
        StringBuilder sql = new StringBuilder(
                "SELECT p.*, " + authorNameExpr + " AS author_name FROM news_posts p " +
                "JOIN users u ON p.author_id = u.id WHERE p.status = 1"
        );
        List<Object> args = new ArrayList<>();
        appendPostFilters(sql, args, type, keyword, authorId);
        sql.append(" ORDER BY p.created_at DESC");
        if (limit != null && limit > 0) {
            sql.append(" LIMIT ?");
            args.add(limit);
        }
        return jdbcTemplate.query(sql.toString(), rowMapper, args.toArray());
    }

    public long countPosts(String type, String keyword, Long authorId) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(1) FROM news_posts p WHERE p.status = 1");
        List<Object> args = new ArrayList<>();
        appendPostFilters(sql, args, type, keyword, authorId);
        Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
        return count == null ? 0L : count;
    }

    public List<NewsPost> listPostsPaged(String type, String keyword, Long authorId, int offset, int limit) {
        int safeOffset = Math.max(0, offset);
        int safeLimit = Math.max(1, limit);
        StringBuilder sql = new StringBuilder(
                "SELECT p.*, " + authorNameExpr + " AS author_name FROM news_posts p " +
                        "JOIN users u ON p.author_id = u.id WHERE p.status = 1"
        );
        List<Object> args = new ArrayList<>();
        appendPostFilters(sql, args, type, keyword, authorId);
        sql.append(" ORDER BY p.created_at DESC LIMIT ? OFFSET ?");
        args.add(safeLimit);
        args.add(safeOffset);
        return jdbcTemplate.query(sql.toString(), rowMapper, args.toArray());
    }

    public Optional<NewsPost> findById(Long id) {
        List<NewsPost> list = jdbcTemplate.query(
                "SELECT p.*, " + authorNameExpr + " AS author_name FROM news_posts p " +
                "JOIN users u ON p.author_id = u.id WHERE p.id = ?",
                rowMapper,
                id
        );
        return list.stream().findFirst();
    }

    public Long insert(NewsPost post) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO news_posts(author_id, type, title, content, tags) VALUES(?,?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setLong(1, post.getAuthorId());
            ps.setString(2, post.getType());
            ps.setString(3, post.getTitle());
            ps.setString(4, post.getContent());
            ps.setString(5, post.getTags());
            return ps;
        }, keyHolder);
        return keyHolder.getKey() == null ? null : keyHolder.getKey().longValue();
    }

    public int update(Long id, String title, String content, String tags, String type) {
        return jdbcTemplate.update(
                "UPDATE news_posts SET title = ?, content = ?, tags = ?, type = ? WHERE id = ?",
                title, content, tags, type, id
        );
    }

    public int delete(Long id) {
        return jdbcTemplate.update("UPDATE news_posts SET status = 0 WHERE id = ?", id);
    }

    public int incrementLike(Long postId, int delta) {
        return jdbcTemplate.update("UPDATE news_posts SET like_count = like_count + ? WHERE id = ?", delta, postId);
    }

    public int incrementFavorite(Long postId, int delta) {
        return jdbcTemplate.update("UPDATE news_posts SET favorite_count = favorite_count + ? WHERE id = ?", delta, postId);
    }

    public int incrementComment(Long postId, int delta) {
        return jdbcTemplate.update("UPDATE news_posts SET comment_count = comment_count + ? WHERE id = ?", delta, postId);
    }

    public long countPosts() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(1) FROM news_posts WHERE status = 1", Long.class);
        return count == null ? 0L : count;
    }

    public List<NewsPost> listRecent(int limit) {
        int size = Math.max(1, limit);
        return jdbcTemplate.query(
                "SELECT p.*, " + authorNameExpr + " AS author_name FROM news_posts p " +
                        "JOIN users u ON p.author_id = u.id WHERE p.status = 1 ORDER BY p.created_at DESC LIMIT ?",
                rowMapper,
                size
        );
    }

    public List<NewsPost> listPostsLikedByUser(Long userId, Integer limit) {
        return listPostsByUserAction(
                "post_likes",
                "user_id",
                userId,
                limit
        );
    }

    public List<NewsPost> listPostsFavoritedByUser(Long userId, Integer limit) {
        return listPostsByUserAction(
                "post_favorites",
                "user_id",
                userId,
                limit
        );
    }

    public Map<String, Long> countByMonth(int months) {
        int size = Math.max(1, months);
        int offset = size - 1;
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT DATE_FORMAT(created_at, '%Y-%m') AS month_key, COUNT(1) AS total " +
                        "FROM news_posts " +
                        "WHERE status = 1 " +
                        "AND created_at >= DATE_SUB(DATE_FORMAT(CURDATE(), '%Y-%m-01'), INTERVAL ? MONTH) " +
                        "GROUP BY DATE_FORMAT(created_at, '%Y-%m')",
                offset
        );
        Map<String, Long> result = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Object keyObj = row.get("month_key");
            if (keyObj == null) {
                continue;
            }
            Object totalObj = row.get("total");
            long total = totalObj instanceof Number ? ((Number) totalObj).longValue() : 0L;
            result.put(String.valueOf(keyObj), total);
        }
        return result;
    }

    private void appendPostFilters(StringBuilder sql, List<Object> args, String type, String keyword, Long authorId) {
        if (type != null && !type.isBlank()) {
            sql.append(" AND p.type = ?");
            args.add(type);
        }
        if (authorId != null) {
            sql.append(" AND p.author_id = ?");
            args.add(authorId);
        }
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (p.title LIKE ? OR p.content LIKE ? OR p.tags LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            args.add(like);
            args.add(like);
            args.add(like);
        }
    }

    private List<NewsPost> listPostsByUserAction(String relationTable,
                                                 String userIdColumn,
                                                 Long userId,
                                                 Integer limit) {
        String relationAlias = "r";
        StringBuilder sql = new StringBuilder(
                "SELECT p.*, " + authorNameExpr + " AS author_name FROM " + relationTable + " " + relationAlias + " " +
                        "JOIN news_posts p ON " + relationAlias + ".post_id = p.id " +
                        "JOIN users u ON p.author_id = u.id " +
                        "WHERE " + relationAlias + "." + userIdColumn + " = ? AND p.status = 1 " +
                        "ORDER BY " + relationAlias + ".created_at DESC"
        );
        List<Object> args = new ArrayList<>();
        args.add(userId);
        if (limit != null && limit > 0) {
            sql.append(" LIMIT ?");
            args.add(limit);
        }
        return jdbcTemplate.query(sql.toString(), rowMapper, args.toArray());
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
