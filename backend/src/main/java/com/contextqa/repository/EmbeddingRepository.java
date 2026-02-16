package com.contextqa.repository;

import com.contextqa.entity.Embedding;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface EmbeddingRepository extends JpaRepository<Embedding, UUID> {

    List<Embedding> findByNodeId(UUID nodeId);

    List<Embedding> findByModelName(String modelName);
}