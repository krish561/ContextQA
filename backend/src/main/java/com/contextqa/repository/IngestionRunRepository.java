package com.contextqa.repository;

import com.contextqa.entity.IngestionRun;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface IngestionRunRepository extends JpaRepository<IngestionRun, UUID> {

    List<IngestionRun> findByDocumentIdOrderByStartedAtDesc(UUID documentId);

    List<IngestionRun> findByDocumentId(UUID documentId);

    List<IngestionRun> findByStatus(String status);

    IngestionRun findTopByDocumentIdOrderByStartedAtDesc(UUID documentId);
}