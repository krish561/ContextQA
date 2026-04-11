package com.contextqa.controller;

import com.contextqa.dto.EdgeDto;
import com.contextqa.service.EdgeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/edges")
@RequiredArgsConstructor
public class EdgeController {

    private final EdgeService edgeService;

    @PostMapping
    public ResponseEntity<EdgeDto> createEdge(@RequestBody CreateEdgeRequest request) {
        EdgeDto created = edgeService.createEdge(
                request.fromNodeId(),
                request.toNodeId(),
                request.edgeType(),
                request.weight()
        );
        return ResponseEntity.status(201).body(created);
    }

    record CreateEdgeRequest(String fromNodeId, String toNodeId, String edgeType, Double weight) {}
}