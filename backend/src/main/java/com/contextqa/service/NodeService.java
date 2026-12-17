package com.contextqa.service;

import com.contextqa.dto.NodeDto;
import com.contextqa.entity.Document;
import com.contextqa.entity.Node;
import com.contextqa.repository.DocumentRepository;
import com.contextqa.repository.NodeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NodeService {

    private final NodeRepository nodeRepository;
    private final DocumentRepository documentRepository;

    @Transactional
    public NodeDto createNode(String documentId, String parentId, String nodeType, String title, String content) {

        if (nodeType == null || !java.util.Set.of("stem", "branch", "leaf").contains(nodeType))
            throw new IllegalArgumentException("Expected stem, branch or leaf");
        Document document = documentRepository.findById(UUID.fromString(documentId == null ? "" : documentId))
                .orElseThrow(() -> new java.util.NoSuchElementException("Document not found: " + documentId));

        Node node = new Node();
        node.setDocument(document);
        node.setNodeType(nodeType);
        node.setTitle(title);
        node.setContent(content);
        node.setPath("/temp");

        Node parent = null;

        if (parentId != null) {
            parent = nodeRepository.findById(UUID.fromString(parentId))
                    .orElseThrow(() -> new java.util.NoSuchElementException("Parent node not found: " + parentId));

            // ✅ Prevent cross-document corruption
            if (!parent.getDocument().getId().equals(document.getId())) {
                throw new IllegalArgumentException("Parent node belongs to a different document");
            }

            node.setParent(parent);
        }

        Node saved = nodeRepository.save(node);

        // ✅ Use already-fetched parent (no extra DB hit)
        String path = (parent == null)
                ? "/" + documentId + "/" + saved.getId()
                : parent.getPath() + "/" + saved.getId();

        saved.setPath(path);
        Node updated = nodeRepository.save(saved);

        return toDto(updated);
    }

    @Transactional(readOnly = true)
    public java.util.List<NodeDto> hierarchy(UUID id) {
        if (!documentRepository.existsById(id)) throw new java.util.NoSuchElementException("Document not found");
        return nodeRepository.findByDocumentIdOrderByCreatedAtAsc(id).stream().map(this::toDto).toList();
    }

    private NodeDto toDto(Node n) {
        return new NodeDto(
                n.getId(),
                n.getDocument().getId(),
                n.getParent() != null ? n.getParent().getId() : null,
                n.getNodeType(),
                n.getTitle(),
                n.getContent(),
                n.getChunkIndex(),
                n.getPath(),
                n.getMetadata(),
                n.getCreatedAt()
        );
    }
}