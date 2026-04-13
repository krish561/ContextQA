package com.contextqa.service;

import com.contextqa.dto.IngestionRunDto;
import com.contextqa.entity.Document;
import com.contextqa.entity.Node;
import com.contextqa.repository.DocumentRepository;
import com.contextqa.repository.NodeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    @Transactional
    public IngestionRunDto ingest(String documentId, InputStream fileStream) {

        // Step 1: Validate document exists
        Document document = documentRepository.findById(UUID.fromString(documentId))
                .orElseThrow(() -> new RuntimeException("Document not found: " + documentId));

        // Step 2: Start ingestion run
        IngestionRunDto run = ingestionRunService.startRun(documentId, "none");

        try {
            // Step 3: Extract XML
            String xml = documentParsingService.extractXml(fileStream);

            // Step 4: Detect sections
            List<DocumentParsingService.Section> sections =
                    documentParsingService.detectSections(xml);

            // Step 5: Create stem node
            Node stem = createNode(document, null, "stem", document.getTitle(), null, "/" + documentId);

            int totalChunks = 0;

            // Step 6: For each section, create branch + leaves
            for (DocumentParsingService.Section section : sections) {
                String branchPath = stem.getPath() + "/" + stem.getId();
                Node branch = createNode(document, stem, "branch", section.title(), null, branchPath);

                List<String> chunks = documentParsingService.chunkText(section.content());

                for (int i = 0; i < chunks.size(); i++) {
                    String leafPath = branch.getPath() + "/" + branch.getId();
                    Node leaf = createNode(document, branch, "leaf", "Chunk " + (i + 1), chunks.get(i), leafPath);
                    leaf.setChunkIndex(i);
                    nodeRepository.save(leaf);
                    totalChunks++;
                }
            }

            // Step 7: Update document status
            document.setStatus("grown");
            documentRepository.save(document);

            // Step 8: Complete ingestion run
            String stats = "{\"chunks\": " + totalChunks + ", \"sections\": " + sections.size() + "}";
            return ingestionRunService.completeRun(run.id().toString(), stats);

        } catch (Exception e) {
            // Step 9: Fail ingestion run on error
            return ingestionRunService.failRun(run.id().toString(), e.getMessage());
        }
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
//    public DocumentParsingService getDocumentParsingService() {
//        return documentParsingService;
//    }
}