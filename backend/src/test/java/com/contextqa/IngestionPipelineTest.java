package com.contextqa;

import com.contextqa.dto.IngestionRunDto;
import com.contextqa.entity.*;
import com.contextqa.repository.*;
import com.contextqa.service.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class IngestionPipelineTest {
    private final DocumentRepository documents = mock(DocumentRepository.class);
    private final NodeRepository nodes = mock(NodeRepository.class);
    private final EmbeddingRepository embeddings = mock(EmbeddingRepository.class);
    private final IngestionRunService runs = mock(IngestionRunService.class);
    private final PlatformTransactionManager manager = mock(PlatformTransactionManager.class);
    private final Document document = new Document();
    private final UUID id = UUID.randomUUID();
    private final String runId = UUID.randomUUID().toString();

    private IngestionPipelineService pipeline(EmbeddingProvider provider) {
        document.setId(id);
        document.setTitle("Example");
        when(manager.getTransaction(any())).thenAnswer(call -> new SimpleTransactionStatus());
        when(documents.findById(id)).thenReturn(Optional.of(document));
        when(nodes.save(any(Node.class))).thenAnswer(call -> {
            Node node = call.getArgument(0);
            if (node.getId() == null) node.setId(UUID.randomUUID());
            return node;
        });
        String modelName = provider.modelName();
        when(runs.startRun(id.toString(), modelName)).thenReturn(new IngestionRunDto(
                UUID.fromString(runId), id, modelName, "running", null, null, null, null, null, 1));
        return new IngestionPipelineService(documents, nodes, runs, new DocumentParsingService(provider),
                provider, embeddings, new TransactionTemplate(manager), mock(EntityIndex.class));
    }

    @Test
    void pdfProducesSearchableLeafBeforeCompletion() throws IOException {
        var provider = new MiniLmEmbeddingProvider();
        List<Embedding> saved = new ArrayList<>();
        when(embeddings.saveAll(anyList())).thenAnswer(call -> {
            assertEquals("germinating", document.getStatus());
            saved.addAll(call.getArgument(0));
            return saved;
        });
        pipeline(provider).ingest(id.toString(), pdf());
        assertEquals(1, saved.size());
        var embedding = saved.getFirst();
        assertEquals(384, embedding.getEmbedding().length);
        assertEquals(provider.modelName(), embedding.getModelName());
        assertEquals("leaf", embedding.getNode().getNodeType());
        assertTrue(embedding.getNode().getContent().contains("kitten"));
        assertEquals("grown", document.getStatus());
        verify(runs).completeRun(eq(runId), anyString());
        verify(manager).commit(any());
    }

    @Test
    void incompleteBatchRollsBackAndRecordsFailure() throws IOException {
        var provider = mock(EmbeddingProvider.class);
        when(provider.modelName()).thenReturn("broken");
        when(provider.maxTokens()).thenReturn(125);
        when(provider.embed(anyList())).thenReturn(List.of());
        pipeline(provider).ingest(id.toString(), pdf());
        verify(manager).rollback(any());
        verify(manager).commit(any());
        verify(runs).failRun(runId, "Incomplete embedding batch");
        verifyNoInteractions(embeddings);
        assertEquals("failed", document.getStatus());
    }

    static InputStream pdf() throws IOException {
        try (var pdf = new PDDocument(); var bytes = new ByteArrayOutputStream()) {
            var page = new PDPage();
            pdf.addPage(page);
            try (var content = new PDPageContentStream(pdf, page)) {
                content.beginText();
                content.setFont(PDType1Font.HELVETICA, 12);
                content.newLineAtOffset(50, 700);
                content.showText("A kitten sleeps on the bed.");
                content.endText();
            }
            pdf.save(bytes);
            return new ByteArrayInputStream(bytes.toByteArray());
        }
    }
}
