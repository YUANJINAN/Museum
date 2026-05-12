package com.example.museum.repository;

import com.example.museum.model.Session;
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
public class SessionRepository {
    private final JdbcTemplate jdbcTemplate;

    public SessionRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<Session> rowMapper = (rs, rowNum) -> {
        Session session = new Session();
        session.setId(rs.getLong("id"));
        session.setUserId(rs.getLong("user_id"));
        session.setToken(rs.getString("token"));
        session.setExpiresAt(rs.getTimestamp("expires_at").toLocalDateTime());
        session.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        if (rs.getTimestamp("last_seen_at") != null) {
            session.setLastSeenAt(rs.getTimestamp("last_seen_at").toLocalDateTime());
        }
        return session;
    };

    public Long insert(Session session) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO user_sessions(user_id, token, expires_at) VALUES(?,?,?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setLong(1, session.getUserId());
            ps.setString(2, session.getToken());
            ps.setTimestamp(3, java.sql.Timestamp.valueOf(session.getExpiresAt()));
            return ps;
        }, keyHolder);
        return keyHolder.getKey() == null ? null : keyHolder.getKey().longValue();
    }

    public Optional<Session> findByToken(String token) {
        List<Session> list = jdbcTemplate.query(
                "SELECT * FROM user_sessions WHERE token = ? LIMIT 1",
                rowMapper,
                token
        );
        return list.stream().findFirst();
    }

    public int deleteByToken(String token) {
        return jdbcTemplate.update("DELETE FROM user_sessions WHERE token = ?", token);
    }

    public int updateLastSeen(String token) {
        return jdbcTemplate.update("UPDATE user_sessions SET last_seen_at = NOW() WHERE token = ?", token);
    }

    public int deleteExpired() {
        return jdbcTemplate.update("DELETE FROM user_sessions WHERE expires_at <= NOW()");
    }
}
