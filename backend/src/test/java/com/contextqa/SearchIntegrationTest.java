package com.contextqa;

import com.contextqa.entity.Document;
import com.contextqa.repository.DocumentRepository;
import com.contextqa.service.IngestionPipelineService;
import com.contextqa.service.SearchService;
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
class SearchIntegrationTest {
    @Autowired DocumentRepository documents;
    @Autowired IngestionPipelineService pipeline;
    @Autowired SearchService search;
    @Autowired EntityManager entityManager;
    @Autowired com.contextqa.service.EdgeService edges;

    @Test
    void storedVectorsReturnClosestSectionWithProvenance() {
        Document doc = new Document();
        doc.setTitle("Search test");
        doc.setFilename("example.html");
        var id = documents.save(doc).getId();
        String html = """
                <html><body><p>1. Animals</p><p>A kitten sleeps on a bed.</p>
                <p>2. Databases</p><p>PostgreSQL uses indexes to accelerate queries.</p></body></html>
                """;
        var run = pipeline.ingest(id.toString(), new ByteArrayInputStream(html.getBytes(StandardCharsets.UTF_8)));
        assertEquals("completed", run.status(), run.errorLog());
        entityManager.flush();
        entityManager.clear();

        var hits = search.search("Where do cats sleep?", id, 50);
        assertEquals(2, hits.size());
        assertEquals("1. Animals", hits.getFirst().section());
        assertEquals(id, hits.getFirst().documentId());
        assertTrue(hits.getFirst().similarity() > hits.getLast().similarity());
        assertEquals(1, search.search("Where do cats sleep?", id, 1).size());
        assertTrue(search.search("cats", UUID.randomUUID(), 5).isEmpty());

        edges.createEdge(hits.getFirst().nodeId().toString(), hits.getLast().nodeId().toString(), "graft", .8);
        entityManager.flush();
        var comparison = search.compare("Where do cats sleep?", id, 1);
        assertEquals(2, comparison.candidateCount());
        assertEquals(1, comparison.hybrid().size());
        assertEquals(hits.getFirst().nodeId(), comparison.vector().getFirst().passage().nodeId());
        assertEquals(.8, comparison.hybrid().getFirst().signals().edgeWeight(), 1e-6);
        assertTrue(search.compare("cats", UUID.randomUUID(), 10).hybrid().isEmpty());
    }
}
