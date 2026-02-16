package com.contextqa.repository;

import com.contextqa.entity.Edge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface EdgeRepository extends JpaRepository<Edge, UUID> {

    List<Edge> findByFromNodeId(UUID fromNodeId);

    List<Edge> findByToNodeId(UUID toNodeId);

    List<Edge> findByEdgeType(String edgeType);
}