package com.example.museum.repository;

import com.example.museum.model.GraphEdge;
import com.example.museum.model.GraphNode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class GraphRepository {
    private final JdbcTemplate jdbcTemplate;

    public GraphRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<GraphNode> nodeMapper = (rs, rowNum) -> {
        GraphNode node = new GraphNode();
        node.setId(rs.getLong("id"));
        node.setLabel(rs.getString("label"));
        node.setNodeType(rs.getString("node_type"));
        node.setDescription(rs.getString("description"));
        return node;
    };

    private final RowMapper<GraphEdge> edgeMapper = (rs, rowNum) -> {
        GraphEdge edge = new GraphEdge();
        edge.setId(rs.getLong("id"));
        edge.setSourceId(rs.getLong("source_id"));
        edge.setTargetId(rs.getLong("target_id"));
        edge.setRelation(rs.getString("relation"));
        return edge;
    };

    public List<GraphNode> listNodes() {
        return jdbcTemplate.query("SELECT * FROM graph_nodes", nodeMapper);
    }

    public List<GraphEdge> listEdges() {
        return jdbcTemplate.query("SELECT * FROM graph_edges", edgeMapper);
    }

    public long countNodes() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(1) FROM graph_nodes", Long.class);
        return count == null ? 0L : count;
    }

    public long countEdges() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(1) FROM graph_edges", Long.class);
        return count == null ? 0L : count;
    }
}
