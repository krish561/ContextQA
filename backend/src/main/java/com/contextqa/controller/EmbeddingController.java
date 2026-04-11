package com.contextqa.controller;

import com.contextqa.entity.Embedding;
import com.contextqa.service.EmbeddingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/embeddings")
@RequiredArgsConstructor
public class EmbeddingController {

    private final EmbeddingService embeddingService;

    @PostMapping
    public ResponseEntity<Embedding> createEmbedding(@RequestBody CreateEmbeddingRequest request) {
        Embedding created = embeddingService.createEmbedding(
                request.nodeId(),
                request.embedding(),
                request.modelName()
        );
        return ResponseEntity.ok(created);
    }

    record CreateEmbeddingRequest(String nodeId, float[] embedding, String modelName) {}
}