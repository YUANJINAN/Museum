package com.example.museum.repository;

import com.example.museum.model.User;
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
public class UserRepository {
    private final JdbcTemplate jdbcTemplate;
    private final boolean hasDisplayNameColumn;
    private final boolean hasRoleColumn;
    private final String selectColumns;

    public UserRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.hasDisplayNameColumn = hasColumn("users", "display_name");
        this.hasRoleColumn = hasColumn("users", "role");
        this.selectColumns = "id, username, password_hash, email, phone, "
                + (hasDisplayNameColumn ? "display_name" : "username AS display_name")
                + ", " + (hasRoleColumn ? "role" : "CASE WHEN username = 'system' THEN 'ADMIN' ELSE 'USER' END AS role")
                + ", status, created_at, updated_at";
    }

    private final RowMapper<User> rowMapper = (rs, rowNum) -> {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setUsername(rs.getString("username"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setEmail(rs.getString("email"));
        user.setPhone(rs.getString("phone"));
        user.setDisplayName(rs.getString("display_name"));
        user.setRole(rs.getString("role"));
        user.setStatus(rs.getInt("status"));
        user.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        user.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
        return user;
    };

    public Optional<User> findByUsername(String username) {
        List<User> list = jdbcTemplate.query(
                "SELECT " + selectColumns + " FROM users WHERE username = ? LIMIT 1",
                rowMapper,
                username
        );
        return list.stream().findFirst();
    }

    public Optional<User> findByLogin(String login) {
        List<User> list = jdbcTemplate.query(
                "SELECT " + selectColumns + " FROM users WHERE username = ? OR email = ? OR phone = ? LIMIT 1",
                rowMapper,
                login, login, login
        );
        return list.stream().findFirst();
    }

    public Optional<User> findByEmail(String email) {
        List<User> list = jdbcTemplate.query(
                "SELECT " + selectColumns + " FROM users WHERE email = ? LIMIT 1",
                rowMapper,
                email
        );
        return list.stream().findFirst();
    }

    public Optional<User> findByPhone(String phone) {
        List<User> list = jdbcTemplate.query(
                "SELECT " + selectColumns + " FROM users WHERE phone = ? LIMIT 1",
                rowMapper,
                phone
        );
        return list.stream().findFirst();
    }

    public Optional<User> findById(Long id) {
        List<User> list = jdbcTemplate.query(
                "SELECT " + selectColumns + " FROM users WHERE id = ? LIMIT 1",
                rowMapper,
                id
        );
        return list.stream().findFirst();
    }

    public Long insert(User user) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        if (hasDisplayNameColumn && hasRoleColumn) {
            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(
                        "INSERT INTO users(username, password_hash, email, phone, display_name, role, status) VALUES(?,?,?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS
                );
                ps.setString(1, user.getUsername());
                ps.setString(2, user.getPasswordHash());
                ps.setString(3, user.getEmail());
                ps.setString(4, user.getPhone());
                ps.setString(5, user.getDisplayName());
                ps.setString(6, user.getRole() == null ? "USER" : user.getRole());
                ps.setInt(7, user.getStatus() == null ? 1 : user.getStatus());
                return ps;
            }, keyHolder);
        } else if (hasDisplayNameColumn) {
            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(
                        "INSERT INTO users(username, password_hash, email, phone, display_name, status) VALUES(?,?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS
                );
                ps.setString(1, user.getUsername());
                ps.setString(2, user.getPasswordHash());
                ps.setString(3, user.getEmail());
                ps.setString(4, user.getPhone());
                ps.setString(5, user.getDisplayName());
                ps.setInt(6, user.getStatus() == null ? 1 : user.getStatus());
                return ps;
            }, keyHolder);
        } else if (hasRoleColumn) {
            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(
                        "INSERT INTO users(username, password_hash, email, phone, role, status) VALUES(?,?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS
                );
                ps.setString(1, user.getUsername());
                ps.setString(2, user.getPasswordHash());
                ps.setString(3, user.getEmail());
                ps.setString(4, user.getPhone());
                ps.setString(5, user.getRole() == null ? "USER" : user.getRole());
                ps.setInt(6, user.getStatus() == null ? 1 : user.getStatus());
                return ps;
            }, keyHolder);
        } else {
            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(
                        "INSERT INTO users(username, password_hash, email, phone, status) VALUES(?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS
                );
                ps.setString(1, user.getUsername());
                ps.setString(2, user.getPasswordHash());
                ps.setString(3, user.getEmail());
                ps.setString(4, user.getPhone());
                ps.setInt(5, user.getStatus() == null ? 1 : user.getStatus());
                return ps;
            }, keyHolder);
        }
        return keyHolder.getKey() == null ? null : keyHolder.getKey().longValue();
    }

    public int updateProfile(Long id, String email, String phone, String displayName, String passwordHash) {
        if (hasDisplayNameColumn) {
            return jdbcTemplate.update(
                    "UPDATE users SET email = ?, phone = ?, display_name = ?, password_hash = COALESCE(?, password_hash) WHERE id = ?",
                    email, phone, displayName, passwordHash, id
            );
        }
        return jdbcTemplate.update(
                "UPDATE users SET email = ?, phone = ?, password_hash = COALESCE(?, password_hash) WHERE id = ?",
                email, phone, passwordHash, id
        );
    }

    public long countUsers() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(1) FROM users WHERE status = 1", Long.class);
        return count == null ? 0L : count;
    }

    public long countUsers(String keyword) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(1) FROM users WHERE 1=1");
        List<Object> args = new ArrayList<>();
        appendKeywordFilter(sql, args, keyword);
        Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
        return count == null ? 0L : count;
    }

    public boolean isAdmin(Long userId) {
        if (userId == null) {
            return false;
        }
        Integer count;
        if (hasRoleColumn) {
            count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(1) FROM users WHERE id = ? AND status = 1 AND role = 'ADMIN'",
                    Integer.class,
                    userId
            );
        } else {
            count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(1) FROM users WHERE id = ? AND status = 1 AND username = 'system'",
                    Integer.class,
                    userId
            );
        }
        return count != null && count > 0;
    }

    public List<User> listUsers(String keyword, Integer limit) {
        StringBuilder sql = new StringBuilder("SELECT " + selectColumns + " FROM users WHERE 1=1");
        List<Object> args = new ArrayList<>();
        appendKeywordFilter(sql, args, keyword);
        sql.append(" ORDER BY id DESC");
        if (limit != null && limit > 0) {
            sql.append(" LIMIT ?");
            args.add(limit);
        }
        return jdbcTemplate.query(sql.toString(), rowMapper, args.toArray());
    }

    public List<User> listUsers(String keyword, int offset, int limit) {
        int safeOffset = Math.max(0, offset);
        int safeLimit = Math.max(1, limit);
        StringBuilder sql = new StringBuilder("SELECT " + selectColumns + " FROM users WHERE 1=1");
        List<Object> args = new ArrayList<>();
        appendKeywordFilter(sql, args, keyword);
        sql.append(" ORDER BY id DESC LIMIT ? OFFSET ?");
        args.add(safeLimit);
        args.add(safeOffset);
        return jdbcTemplate.query(sql.toString(), rowMapper, args.toArray());
    }

    public int updateStatus(Long userId, Integer status) {
        return jdbcTemplate.update("UPDATE users SET status = ? WHERE id = ?", status, userId);
    }

    public int updateRole(Long userId, String role) {
        if (hasRoleColumn) {
            return jdbcTemplate.update("UPDATE users SET role = ? WHERE id = ?", role, userId);
        }
        return 0;
    }

    public int deleteById(Long userId) {
        return jdbcTemplate.update("DELETE FROM users WHERE id = ?", userId);
    }

    public long countByEmail(String email) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM users WHERE email = ?",
                Long.class,
                email
        );
        return count == null ? 0L : count;
    }

    public long countByPhone(String phone) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM users WHERE phone = ?",
                Long.class,
                phone
        );
        return count == null ? 0L : count;
    }

    public long countByEmailExcludeId(String email, Long userId) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM users WHERE email = ? AND id <> ?",
                Long.class,
                email, userId
        );
        return count == null ? 0L : count;
    }

    public long countByPhoneExcludeId(String phone, Long userId) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM users WHERE phone = ? AND id <> ?",
                Long.class,
                phone, userId
        );
        return count == null ? 0L : count;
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

    private void appendKeywordFilter(StringBuilder sql, List<Object> args, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return;
        }
        String like = "%" + keyword.trim() + "%";
        sql.append(" AND (username LIKE ? OR email LIKE ? OR phone LIKE ? OR ");
        if (hasDisplayNameColumn) {
            sql.append("display_name LIKE ?)");
        } else {
            sql.append("username LIKE ?)");
        }
        args.add(like);
        args.add(like);
        args.add(like);
        args.add(like);
    }
}
