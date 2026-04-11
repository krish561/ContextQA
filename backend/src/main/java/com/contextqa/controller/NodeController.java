package com.contextqa.controller;

import com.contextqa.entity.Node;
import com.contextqa.service.NodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/nodes")
@RequiredArgsConstructor
public class NodeController {

    private final NodeService nodeService;

    @PostMapping
    public ResponseEntity<Node> createNode(@RequestBody CreateNodeRequest request) {
        Node node = nodeService.createNode(
                request.documentId(),
                request.parentId(),
                request.nodeType(),
                request.title(),
                request.content()
        );
        return ResponseEntity.ok(node);
    }

    record CreateNodeRequest(
            UUID documentId,
            UUID parentId,
            String nodeType,
            String title,
            String content
    ) {}
}