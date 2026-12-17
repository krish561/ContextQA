package com.contextqa.service;

import com.contextqa.dto.IngestionRunDto;
import com.contextqa.entity.Document;
import com.contextqa.entity.Node;
import com.contextqa.repository.DocumentRepository;
import com.contextqa.repository.NodeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.ArrayList;
import com.contextqa.entity.Embedding;
import com.contextqa.repository.EmbeddingRepository;

import java.io.InputStream;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class IngestionPipelineService {

    private final DocumentRepository documentRepository;
    private final NodeRepository nodeRepository;
    private final IngestionRunService ingestionRunService;
    private final DocumentParsingService documentParsingService;

    private final EmbeddingProvider provider;
    private final EmbeddingRepository embeddingRepository;
    private final TransactionTemplate transactions;
    private final EntityIndex entityIndex;
    private static final int BATCH_SIZE = 50;

    public IngestionRunDto ingest(String documentId, InputStream fileStream) {
        UUID id = UUID.fromString(documentId);
        var run = ingestionRunService.startRun(documentId, provider.modelName());
        String runId = run.id().toString();
        try {
            var sections = documentParsingService.detectSections(documentParsingService.extractXml(fileStream));
            return transactions.execute(status -> index(id, runId, sections));
        } catch (RuntimeException error) {
            // The indexing transaction has rolled back. Record failure separately.
            return transactions.execute(status -> {
                var document = documentRepository.findById(id).orElseThrow();
                document.setStatus("failed");
                String message = error.getMessage();
                return ingestionRunService.failRun(runId, message == null || message.isBlank()
                        ? error.getClass().getSimpleName() : message);
            });
        }
    }

    private IngestionRunDto index(UUID id, String runId, List<DocumentParsingService.Section> sections) {
        Document document = documentRepository.findById(id).orElseThrow();
        Node stem = createNode(document, null, "stem", document.getTitle(), null, "/" + id);
        List<Node> batch = new ArrayList<>(BATCH_SIZE);
        int count = 0;
        for (var section : sections) {
            Node branch = createNode(document, stem, "branch", section.title(), null, stem.getPath());
            var chunks = documentParsingService.chunkText(section.content());
            for (int i = 0; i < chunks.size(); i++) {
                Node leaf = createNode(document, branch, "leaf", "Chunk " + (i + 1), chunks.get(i), branch.getPath());
                leaf.setChunkIndex(i);
                batch.add(leaf);
                count++;
                if (batch.size() == BATCH_SIZE) {
                    embedBatch(batch);
                    batch.clear();
                }
            }
        }
        if (count == 0) throw new IllegalArgumentException("Document contains no indexable text");
        if (!batch.isEmpty()) embedBatch(batch);
        nodeRepository.flush();
        entityIndex.rebuild(id);
        document.setStatus("grown");
        String stats = "{\"chunks\":" + count + ",\"sections\":" + sections.size() + "}";
        return ingestionRunService.completeRun(runId, stats);
    }

    private void embedBatch(List<Node> leaves) {
        var vectors = provider.embed(leaves.stream().map(Node::getContent).toList());
        if (vectors.size() != leaves.size()) throw new IllegalStateException("Incomplete embedding batch");
        List<Embedding> embeddings = new ArrayList<>();
        for (int i = 0; i < leaves.size(); i++) {
            float[] vector = vectors.get(i);
            if (vector.length != 384) throw new IllegalStateException("Expected 384 dimensions");
            Embedding embedding = new Embedding();
            embedding.setNode(leaves.get(i));
            embedding.setEmbedding(vector);
            embedding.setModelName(provider.modelName());
            embeddings.add(embedding);
        }
        embeddingRepository.saveAll(embeddings);
    }

    private Node createNode(Document document, Node parent, String nodeType,
                            String title, String content, String tempPath) {
        Node node = new Node();
        node.setDocument(document);
        node.setParent(parent);
        node.setNodeType(nodeType);
        node.setTitle(title);
        node.setContent(content);
        node.setPath(tempPath);

        Node saved = nodeRepository.save(node);

        // Build real path after ID is generated
        String realPath = parent == null
                ? "/" + document.getId() + "/" + saved.getId()
                : parent.getPath() + "/" + saved.getId();

        saved.setPath(realPath);
        return nodeRepository.save(saved);
    }
}
