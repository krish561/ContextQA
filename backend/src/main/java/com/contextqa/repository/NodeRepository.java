package com.contextqa.repository;

import com.contextqa.entity.Node;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface NodeRepository extends JpaRepository<Node, UUID> {

    List<Node> findByDocumentIdOrderByCreatedAtAsc(UUID documentId);

    List<Node> findByDocumentId(UUID documentId);

    List<Node> findByNodeType(String nodeType);
}