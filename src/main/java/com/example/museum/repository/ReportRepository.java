package com.example.museum.repository;

import com.example.museum.model.Report;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class ReportRepository {
    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<Report> rowMapper = (rs, rowNum) -> {
        Report report = new Report();
        report.setId(rs.getLong("id"));
        report.setReporterId(rs.getLong("reporter_id"));
        report.setReportType(rs.getString("report_type"));
        report.setDetail(rs.getString("detail"));
        report.setContact(rs.getString("contact"));
        if (rs.getTimestamp("created_at") != null) {
            report.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        }
        return report;
    };

    public ReportRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Long insert(Report report) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO reports(reporter_id, report_type, detail, contact) VALUES(?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            if (report.getReporterId() == null) {
                ps.setNull(1, java.sql.Types.BIGINT);
            } else {
                ps.setLong(1, report.getReporterId());
            }
            ps.setString(2, report.getReportType());
            ps.setString(3, report.getDetail());
            ps.setString(4, report.getContact());
            return ps;
        }, keyHolder);
        return keyHolder.getKey() == null ? null : keyHolder.getKey().longValue();
    }

    public long countReports() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(1) FROM reports", Long.class);
        return count == null ? 0L : count;
    }

    public List<Report> listRecent(int limit) {
        int size = Math.max(1, limit);
        return jdbcTemplate.query(
                "SELECT * FROM reports ORDER BY created_at DESC LIMIT ?",
                rowMapper,
                size
        );
    }

    public List<Report> listAll(Integer limit) {
        int size = (limit == null || limit <= 0) ? 100 : limit;
        return jdbcTemplate.query(
                "SELECT * FROM reports ORDER BY created_at DESC LIMIT ?",
                rowMapper,
                size
        );
    }

    public List<Report> listAllPaged(int offset, int limit) {
        int safeOffset = Math.max(0, offset);
        int safeLimit = Math.max(1, limit);
        return jdbcTemplate.query(
                "SELECT * FROM reports ORDER BY created_at DESC LIMIT ? OFFSET ?",
                rowMapper,
                safeLimit,
                safeOffset
        );
    }

    public int deleteById(Long reportId) {
        return jdbcTemplate.update("DELETE FROM reports WHERE id = ?", reportId);
    }

    public Map<String, Long> countByMonth(int months) {
        int size = Math.max(1, months);
        int offset = size - 1;
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT DATE_FORMAT(created_at, '%Y-%m') AS month_key, COUNT(1) AS total " +
                        "FROM reports " +
                        "WHERE created_at >= DATE_SUB(DATE_FORMAT(CURDATE(), '%Y-%m-01'), INTERVAL ? MONTH) " +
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
}
