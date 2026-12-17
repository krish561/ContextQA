package com.contextqa;

import com.contextqa.entity.Document;
import com.contextqa.repository.DocumentRepository;
import com.contextqa.service.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class EntityIndexTest {
    @Autowired DocumentRepository documents;
    @Autowired DocumentService documentService;
    @Autowired IngestionPipelineService pipeline;
    @Autowired EntityIndex index;
    @Autowired EntityManager em;
    @Autowired SearchService search;

    @Test void entitiesSpanSectionsAndRebuildWithoutChangingPassages() {
        Document doc = new Document();
        doc.setTitle("Named mentions");
        var id = documents.save(doc).getId();
        var html = """
                <html><body><p>1. Travel</p><p>Barack Obama visited New York on Monday.</p>
                <p>2. Talks</p><p>Barack Obama held a meeting in Washington.</p>
                <p>3. Return</p><p>Obama returned home after the meeting.</p></body></html>
                """;
        var run = pipeline.ingest(id.toString(), new ByteArrayInputStream(html.getBytes(StandardCharsets.UTF_8)));
        assertEquals("completed", run.status(), run.errorLog());
        em.flush();
        var before = index.list(id);
        assertTrue(before.stream().anyMatch(e -> e.name().equals("Barack Obama") && e.sections()==3), before.toString());
        assertTrue(before.stream().noneMatch(e -> e.name().equals("The")));
        var result = search.compare("barack obama", id, 10);
        assertTrue(result.hybrid().stream().anyMatch(h -> h.passage().section().startsWith("3.")
                && h.signals().entities().contains("Barack Obama")));
        assertTrue(search.compare("Obama", id, 10, false).hybrid().stream().allMatch(h -> h.signals().entities().isEmpty()));
        assertTrue(search.compare("Obama", UUID.randomUUID(), 10).hybrid().isEmpty());
        assertEquals(before.size(), index.rebuild(id).entities());
        assertEquals(before.size(), index.list(id).size());
        assertEquals(result.vector(),search.compare("barack obama", id, 10).vector());
        documentService.delete(id);
        assertEquals(0L, ((Number)em.createNativeQuery("SELECT count(*) FROM entities WHERE metadata->>'opennlpDocument' = :id")
                .setParameter("id",id.toString()).getSingleResult()).longValue());
    }
}
