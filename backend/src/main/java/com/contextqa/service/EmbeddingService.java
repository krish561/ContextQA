package com.contextqa.service;

import com.contextqa.entity.Embedding;
import com.contextqa.entity.Node;
import com.contextqa.repository.EmbeddingRepository;
import com.contextqa.repository.NodeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmbeddingService {

    private final EmbeddingRepository embeddingRepository;
    private final NodeRepository nodeRepository;
    @Transactional
    public Embedding createEmbedding(String nodeId, float[] embedding, String modelName) {
        Node node = nodeRepository.findById(UUID.fromString(nodeId))
                .orElseThrow(() -> new RuntimeException("Node not found: " + nodeId));

        Embedding e = new Embedding();
        e.setNode(node);
        e.setEmbedding(embedding);
        e.setModelName(modelName);

        embeddingRepository.save(e);
        return e;
    }
}