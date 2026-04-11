package com.contextqa.service;

import com.contextqa.entity.Document;
import com.contextqa.entity.IngestionRun;
import com.contextqa.repository.DocumentRepository;
import com.contextqa.repository.IngestionRunRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class IngestionRunService {

    private final IngestionRunRepository ingestionRunRepository;
    private final DocumentRepository documentRepository;

    public IngestionRun startRun(UUID documentId, String embeddingModel) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new RuntimeException("Document not found: " + documentId));

        IngestionRun run = new IngestionRun();
        run.setDocument(document);
        run.setEmbeddingModel(embeddingModel);
        run.setStatus("running");

        return ingestionRunRepository.save(run);
    }

    public IngestionRun completeRun(UUID runId, String stats) {
        IngestionRun run = ingestionRunRepository.findById(runId)
                .orElseThrow(() -> new RuntimeException("Ingestion run not found: " + runId));

        run.setStatus("completed");
        run.setFinishedAt(OffsetDateTime.now());
        run.setStats(stats);

        return ingestionRunRepository.save(run);
    }

    public IngestionRun failRun(UUID runId, String errorLog) {
        IngestionRun run = ingestionRunRepository.findById(runId)
                .orElseThrow(() -> new RuntimeException("Ingestion run not found: " + runId));

        run.setStatus("failed");
        run.setFinishedAt(OffsetDateTime.now());
        run.setErrorLog(errorLog);

        return ingestionRunRepository.save(run);
    }
}