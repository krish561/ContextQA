package com.contextqa.repository;

import com.contextqa.dto.SearchResult;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class ContextRepository {
    private final JdbcClient jdbc;

    public record Chunk(UUID id, UUID documentId, String title, String filename, UUID sectionId,
                        String section, OffsetDateTime sectionTime, Integer position, String content) {}

    public List<Chunk> windows(List<SearchResult> anchors) {
        if (anchors.isEmpty()) return List.of();
        // Fetch each anchor and its immediate siblings, never crossing section boundaries.
        return jdbc.sql("""
                SELECT DISTINCT n.id, d.id AS document_id, d.title, d.filename,
                       n.parent_id AS section_id, b.title AS section, b.created_at AS section_time,
                       n.chunk_index AS position, n.content
                FROM nodes a
                JOIN nodes n ON n.doc_id = a.doc_id AND (n.id = a.id OR
                     (n.parent_id = a.parent_id AND n.chunk_index BETWEEN a.chunk_index - 1 AND a.chunk_index + 1))
                JOIN documents d ON d.id = n.doc_id
                LEFT JOIN nodes b ON b.id = n.parent_id
                WHERE a.id IN (:ids) AND n.node_type = 'leaf' AND d.status = 'grown'
                  AND n.content IS NOT NULL
                """).param("ids", anchors.stream().map(SearchResult::nodeId).toList())
                .query(Chunk.class).list();
    }
}
