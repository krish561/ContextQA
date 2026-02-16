package com.contextqa.repository;

import com.contextqa.entity.ChunkEntity;
import com.contextqa.entity.ChunkEntityId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ChunkEntityRepository extends JpaRepository<ChunkEntity, ChunkEntityId> {

    List<ChunkEntity> findByChunkId(UUID chunkId);

    List<ChunkEntity> findByEntityId(UUID entityId);
}