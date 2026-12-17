package com.contextqa.service;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
@RequiredArgsConstructor
public class EntityIndex {
    private final EntityExtractor extractor;
    private final JdbcTemplate template;
    private final JdbcClient jdbc;

    public record Summary(UUID id, String name, String type, int passages, int sections) {}
    public record Stats(int entities, int mentions) {}
    private record Mention(UUID chunk, UUID entity) {}

    @Transactional
    public Stats rebuild(UUID id) {
        jdbc.sql("SELECT id FROM documents WHERE id=? FOR UPDATE").param(id)
                .query(UUID.class).optional().orElseThrow(() -> new NoSuchElementException("Document not found"));
        var chunks = jdbc.sql("""
                SELECT id, content FROM nodes WHERE doc_id=? AND node_type='leaf' AND content IS NOT NULL
                ORDER BY created_at, chunk_index, id
                """).param(id).query(EntityExtractor.Text.class).list();
        var entries = extractor.extract(chunks);
        clear(id);
        Map<UUID, EntityExtractor.Entity> records = new LinkedHashMap<>();
        List<Mention> links = new ArrayList<>();
        for (var entry : entries) {
            UUID entityId = UUID.randomUUID();
            records.put(entityId, entry);
            for (UUID chunk : entry.chunks()) links.add(new Mention(chunk, entityId));
        }
        template.batchUpdate("""
                INSERT INTO entities(id,name,entity_type,metadata)
                VALUES (?,?,?,jsonb_build_object('opennlpDocument', ?::text, 'aliases', to_jsonb(?::text[])))
                """, records.entrySet(), 250, (ps,row) -> {
            ps.setObject(1,row.getKey());
            ps.setString(2,row.getValue().name());
            ps.setString(3,row.getValue().type());
            ps.setString(4,id.toString());
            ps.setArray(5,ps.getConnection().createArrayOf("text",row.getValue().aliases().toArray()));
        });
        template.batchUpdate("INSERT INTO chunk_entities(chunk_id,entity_id) VALUES (?,?)", links, 500,
                (ps,link) -> { ps.setObject(1,link.chunk()); ps.setObject(2,link.entity()); });
        return new Stats(entries.size(), links.size());
    }

    void clear(UUID id) {
        jdbc.sql("DELETE FROM entities WHERE metadata->>'opennlpDocument' = ?").param(id.toString()).update();
    }

    public List<Summary> list(UUID id) {
        return jdbc.sql("""
                SELECT e.id,e.name,e.entity_type AS type,count(*) AS passages,count(DISTINCT n.parent_id) AS sections
                FROM entities e JOIN chunk_entities c ON e.id=c.entity_id JOIN nodes n ON n.id=c.chunk_id
                WHERE n.doc_id=? GROUP BY e.id ORDER BY passages DESC,e.name
                """).param(id).query(Summary.class).list();
    }
}
