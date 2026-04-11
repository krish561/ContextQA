package com.contextqa.service;

import com.contextqa.entity.Edge;
import com.contextqa.entity.Node;
import com.contextqa.repository.EdgeRepository;
import com.contextqa.repository.NodeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EdgeService {

    private final EdgeRepository edgeRepository;
    private final NodeRepository nodeRepository;

    @Transactional
    public Edge createEdge(String fromNodeId, String toNodeId, String edgeType, Double weight) {
        Node fromNode = nodeRepository.findById(UUID.fromString(fromNodeId))
                .orElseThrow(() -> new RuntimeException("From node not found: " + fromNodeId));

        Node toNode = nodeRepository.findById(UUID.fromString(toNodeId))
                .orElseThrow(() -> new RuntimeException("To node not found: " + toNodeId));

        Edge edge = new Edge();
        edge.setFromNode(fromNode);
        edge.setToNode(toNode);
        edge.setEdgeType(edgeType);
        edge.setWeight(weight != null ? weight : 1.0);

        return edgeRepository.save(edge);
    }
}