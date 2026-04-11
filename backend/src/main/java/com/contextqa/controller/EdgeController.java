package com.contextqa.controller;

import com.contextqa.entity.Edge;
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
    public ResponseEntity<Edge> createEdge(@RequestBody CreateEdgeRequest request) {
        Edge created = edgeService.createEdge(
                request.fromNodeId(),
                request.toNodeId(),
                request.edgeType(),
                request.weight()
        );
        return ResponseEntity.ok(created);
    }

    record CreateEdgeRequest(String fromNodeId, String toNodeId, String edgeType, Double weight) {}
}