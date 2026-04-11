package com.contextqa.service;

import com.contextqa.entity.Document;
import com.contextqa.entity.Node;
import com.contextqa.repository.DocumentRepository;
import com.contextqa.repository.NodeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NodeService {

    private final NodeRepository nodeRepository;
    private final DocumentRepository documentRepository;

    public Node createNode(UUID documentId, UUID parentId, String nodeType, String title, String content) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new RuntimeException("Document not found: " + documentId));

        Node parent = null;
        if (parentId != null) {
            parent = nodeRepository.findById(parentId)
                    .orElseThrow(() -> new RuntimeException("Parent node not found: " + parentId));
        }

        Node node = new Node();
        node.setDocument(document);
        node.setParent(parent);
        node.setNodeType(nodeType);
        node.setTitle(title);
        node.setContent(content);
        node.setPath("temp"); // temporary value so NOT NULL is satisfied

        Node saved = nodeRepository.save(node); // ID is generated here

        // Now build the real path using the generated ID
        String path = (parent == null)
                ? "/" + documentId + "/" + saved.getId()
                : parent.getPath() + "/" + saved.getId();

        saved.setPath(path);
        return nodeRepository.save(saved);
    }
}