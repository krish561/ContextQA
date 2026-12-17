package com.contextqa.repository;

import com.contextqa.dto.SearchResult;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class SearchRepository {
    private final JdbcClient jdbc;

    public record Link(UUID source, UUID target, double weight) {}

    public List<Link> links(List<UUID> ids) {
        if (ids.isEmpty()) return List.of();
        return jdbc.sql("""
                SELECT from_node AS source, to_node AS target, weight
                FROM edges WHERE from_node IN (:ids) AND to_node IN (:ids)
                  AND from_node <> to_node AND weight > 0
                """).param("ids", ids).query(Link.class).list();
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public List<SearchResult> nearest(float[] vector, String model, UUID documentId, int limit) {
        // pgvector defaults to 40 candidates, before document/model filtering.
        jdbc.sql("SET LOCAL hnsw.ef_search = 100").update();
        jdbc.sql("SET LOCAL hnsw.iterative_scan = strict_order").update();
        return retrieve(vector, model, documentId, limit, null, List.of());
    }

    public List<SearchResult> keywords(float[] vector, String model, UUID documentId, String text) {
        return retrieve(vector, model, documentId, 20, text, List.of());
    }

    public record EntityMatch(UUID id, String name) {}
    public record Evidence(UUID chunkId, String name) {}

    public List<EntityMatch> resolve(java.util.Set<String> phrases, UUID documentId) {
        if (phrases.isEmpty()) return List.of();
        String sql = """
                SELECT id, name FROM entities
                WHERE EXISTS (SELECT FROM jsonb_array_elements_text(metadata->'aliases') a(term)
                              WHERE a.term IN (:phrases))
                """ + (documentId == null ? "" : " AND metadata->>'opennlpDocument'=:doc");
        var q = jdbc.sql(sql).param("phrases", phrases);
        if (documentId != null) q.param("doc", documentId.toString());
        return q.query(EntityMatch.class).list();
    }

    public List<Evidence> evidence(List<UUID> entities, List<UUID> chunks) {
        if (entities.isEmpty() || chunks.isEmpty()) return List.of();
        return jdbc.sql("""
                SELECT c.chunk_id, e.name FROM chunk_entities c JOIN entities e ON e.id=c.entity_id
                WHERE c.entity_id IN (:entities) AND c.chunk_id IN (:chunks) ORDER BY e.name
                """).param("entities", entities).param("chunks", chunks).query(Evidence.class).list();
    }

    public List<SearchResult> related(float[] vector, String model, UUID documentId, List<UUID> entities) {
        return retrieve(vector, model, documentId, 12, null, entities);
    }

    private List<SearchResult> retrieve(float[] vector, String model, UUID documentId, int limit,
                                        String text, List<UUID> entities) {
        // Parse natural language into escaped lexemes, never raw tsquery operators.
        String filter = text == null ? "" : """
                CROSS JOIN (
                    SELECT string_agg(quote_literal(term), ' | ')::tsquery AS terms
                    FROM unnest(tsvector_to_array(to_tsvector('english', :text))) AS terms(term)
                ) q
                """;
        String order = text == null ? " ORDER BY e.embedding <=> CAST(:vector AS vector)" : """
                AND to_tsvector('english', n.content) @@ q.terms
                ORDER BY ts_rank(to_tsvector('english', n.content), q.terms) DESC, n.id
                """;
        if (!entities.isEmpty()) {
            // Rank all matching mentions across sections before limiting to the closest passages.
            filter = """
                    JOIN (SELECT chunk_id, count(*) AS matches FROM chunk_entities
                          WHERE entity_id IN (:entities) GROUP BY chunk_id) m ON m.chunk_id = n.id
                    """;
            order = " ORDER BY m.matches DESC, e.embedding <=> CAST(:vector AS vector), n.id";
        }
        String sql = """
                SELECT d.id AS document_id, d.title AS document_title, d.filename,
                       b.title AS section, b.id AS section_id, n.id AS node_id, n.chunk_index, n.content,
                       e.model_name, 1 - (e.embedding <=> CAST(:vector AS vector)) AS similarity
                FROM embeddings e
                JOIN nodes n ON n.id = e.node_id
                JOIN documents d ON d.id = n.doc_id
                LEFT JOIN nodes b ON b.id = n.parent_id
                """ + filter + """
                WHERE e.model_name = :model AND d.status = 'grown' AND n.node_type = 'leaf'
                  AND n.content IS NOT NULL AND vector_norm(e.embedding) > 0
                """ + (documentId == null ? "" : " AND d.id = :documentId\n") + order + " LIMIT :limit";
        var query = jdbc.sql(sql).param("vector", Arrays.toString(vector))
                .param("model", model).param("limit", limit);
        if (!entities.isEmpty()) query.param("entities", entities);
        if (text != null) query.param("text", text);
        if (documentId != null) query.param("documentId", documentId);
        return query.query(SearchResult.class).list();
    }
}
