package com.contextqa.service;

import com.contextqa.dto.EmbeddingDto;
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
    public EmbeddingDto createEmbedding(String nodeId, float[] embedding, String modelName) {

        if (embedding == null || embedding.length != 384) {
            throw new RuntimeException("Embedding must be a 384-dimensional vector");
        }

        if (modelName == null || modelName.isBlank()) {
            throw new RuntimeException("Model name must not be empty");
        }

        Node node = nodeRepository.findById(UUID.fromString(nodeId))
                .orElseThrow(() -> new RuntimeException("Node not found: " + nodeId));

        Embedding e = new Embedding();
        e.setNode(node);
        e.setEmbedding(embedding);
        e.setModelName(modelName);

        Embedding saved = embeddingRepository.save(e);
        return toDto(saved);
    }

    private EmbeddingDto toDto(Embedding e) {
        return new EmbeddingDto(
                e.getId(),
                e.getNode().getId(),
                e.getModelName(),
                e.getCreatedAt()
        );
    }
}