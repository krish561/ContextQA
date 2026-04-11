package com.contextqa.controller;

import com.contextqa.dto.NodeDto;
import com.contextqa.service.NodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/nodes")
@RequiredArgsConstructor
public class NodeController {

    private final NodeService nodeService;

    @PostMapping
    public ResponseEntity<NodeDto> createNode(@RequestBody CreateNodeRequest request) {
        NodeDto node = nodeService.createNode(
                request.documentId(),
                request.parentId(),
                request.nodeType(),
                request.title(),
                request.content()
        );

        return ResponseEntity.status(201).body(node);
    }

    public record CreateNodeRequest(
            String documentId,
            String parentId,
            String nodeType,
            String title,
            String content
    ) {}
}