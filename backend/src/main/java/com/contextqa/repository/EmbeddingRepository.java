package com.contextqa.repository;

import com.contextqa.entity.Embedding;
import org.springframework.data.jpa.repository.JpaRepository;
//import org.springframework.data.jpa.repository.Modifying;
//import org.springframework.data.jpa.repository.Query;
//import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface EmbeddingRepository extends JpaRepository<Embedding, UUID> {

    List<Embedding> findByNodeId(UUID nodeId);

    List<Embedding> findByModelName(String modelName);

//    @Modifying
//    @Transactional
//    @Query(value = "INSERT INTO embeddings (id, node_id, embedding, model_name, created_at) " +
//            "VALUES (gen_random_uuid(), :nodeId, CAST(:embedding AS vector), :modelName, NOW())",
//            nativeQuery = true)
//    void insertEmbedding(@Param("nodeId") UUID nodeId,
//                         @Param("embedding") String embedding,
//                         @Param("modelName") String modelName);
}