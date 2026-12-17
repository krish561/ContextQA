package com.contextqa.service;

import com.contextqa.dto.EdgeDto;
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
    public EdgeDto createEdge(String fromNodeId, String toNodeId, String edgeType, Double weight) {
        Node fromNode = nodeRepository.findById(UUID.fromString(fromNodeId == null ? "" : fromNodeId))
                .orElseThrow(() -> new java.util.NoSuchElementException("From node not found: " + fromNodeId));

        Node toNode = nodeRepository.findById(UUID.fromString(toNodeId == null ? "" : toNodeId))
                .orElseThrow(() -> new java.util.NoSuchElementException("To node not found: " + toNodeId));

        Edge edge = new Edge();
        edge.setFromNode(fromNode);
        edge.setToNode(toNode);
        edge.setEdgeType(edgeType != null ? edgeType : "graft");
        edge.setWeight(weight != null ? weight : 1.0);

        Edge saved = edgeRepository.save(edge);
        return toDto(saved);
    }

    private EdgeDto toDto(Edge e) {
        return new EdgeDto(
                e.getId(),
                e.getFromNode().getId(),
                e.getToNode().getId(),
                e.getEdgeType(),
                e.getWeight(),
                e.getMetadata(),
                e.getCreatedAt()
        );
    }
}