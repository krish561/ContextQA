package com.contextqa.controller;

import com.contextqa.dto.EmbeddingDto;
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
    public ResponseEntity<EmbeddingDto> createEmbedding(@RequestBody CreateEmbeddingRequest request) {

        EmbeddingDto created = embeddingService.createEmbedding(
                request.nodeId(),
                request.embedding(),
                request.modelName()
        );

        return ResponseEntity.status(201).body(created);
    }

    record CreateEmbeddingRequest(String nodeId, float[] embedding, String modelName) {}
}