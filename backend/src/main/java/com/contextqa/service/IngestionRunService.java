package com.contextqa.service;

import com.contextqa.dto.IngestionRunDto;
import com.contextqa.entity.Document;
import com.contextqa.entity.IngestionRun;
import com.contextqa.repository.DocumentRepository;
import com.contextqa.repository.IngestionRunRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class IngestionRunService {

    private static final String STATUS_RUNNING = "running";
    private static final String STATUS_COMPLETED = "completed";
    private static final String STATUS_FAILED = "failed";

    private final IngestionRunRepository ingestionRunRepository;
    private final DocumentRepository documentRepository;

    @Transactional
    public IngestionRunDto startRun(String documentId, String embeddingModel) {
        if (documentId == null || documentId.isBlank()) {
            throw new IllegalArgumentException("Document id must not be empty");
        }
        if (embeddingModel == null || embeddingModel.isBlank()) {
            throw new IllegalArgumentException("Embedding model must not be empty");
        }

        UUID docUuid = parseUuid(documentId, "Document");
        Document document = documentRepository.findById(docUuid)
                .orElseThrow(() -> new java.util.NoSuchElementException("Document not found: " + documentId));

        IngestionRun run = new IngestionRun();
        run.setDocument(document);
        run.setEmbeddingModel(embeddingModel);
        run.setStatus(STATUS_RUNNING);
        run.setAttemptNo(1);
        run.setStartedAt(OffsetDateTime.now(ZoneOffset.UTC));

        IngestionRun saved = ingestionRunRepository.save(run);
        return toDto(saved);
    }

    @Transactional
    public IngestionRunDto completeRun(String runId, String stats) {
        if (runId == null || runId.isBlank()) {
            throw new IllegalArgumentException("Run id must not be empty");
        }
        if (stats == null || stats.isBlank()) {
            throw new IllegalArgumentException("Stats must not be empty");
        }

        IngestionRun run = getRun(runId);
        ensureRunning(run, "complete");

        run.setStatus(STATUS_COMPLETED);
        run.setFinishedAt(OffsetDateTime.now());
        run.setStats(stats);
        run.setErrorLog(null);
        run.setFinishedAt(OffsetDateTime.now(ZoneOffset.UTC));

        return toDto(ingestionRunRepository.save(run));
    }

    @Transactional
    public IngestionRunDto failRun(String runId, String errorLog) {
        if (runId == null || runId.isBlank()) {
            throw new IllegalArgumentException("Run id must not be empty");
        }
        if (errorLog == null || errorLog.isBlank()) {
            throw new IllegalArgumentException("Error log must not be empty");
        }

        IngestionRun run = getRun(runId);
        ensureRunning(run, "fail");

        run.setStatus(STATUS_FAILED);
        run.setFinishedAt(OffsetDateTime.now());
        run.setErrorLog(errorLog);
        run.setStats(null);
        run.setFinishedAt(OffsetDateTime.now(ZoneOffset.UTC));

        return toDto(ingestionRunRepository.save(run));
    }

    @Transactional
    public IngestionRunDto retryRun(String runId) {

        if (runId == null || runId.isBlank()) {
            throw new IllegalArgumentException("Run id must not be empty");
        }

        IngestionRun previous = getRun(runId);

        // ✅ Only allow retry of failed runs
        if (!STATUS_FAILED.equalsIgnoreCase(previous.getStatus())) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT, "Only failed runs can be retried");
        }

        IngestionRun retry = new IngestionRun();
        retry.setDocument(previous.getDocument());
        retry.setEmbeddingModel(previous.getEmbeddingModel());
        retry.setStatus(STATUS_RUNNING);
        retry.setStartedAt(OffsetDateTime.now(ZoneOffset.UTC));

        // ✅ Link to ROOT run (not just previous)
        retry.setRetryOfRunId(
                previous.getRetryOfRunId() != null
                        ? previous.getRetryOfRunId()
                        : previous.getId()
        );

        // ✅ Increment attempt number
        int prevAttempt = previous.getAttemptNo() != null ? previous.getAttemptNo() : 1;
        retry.setAttemptNo(prevAttempt + 1);

        // ✅ Fresh state
        retry.setStats(null);
        retry.setErrorLog(null);
        retry.setFinishedAt(null);

        IngestionRun saved = ingestionRunRepository.save(retry);
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public IngestionRunDto status(String id) {
        return toDto(getRun(id));
    }

    @Transactional(readOnly = true)
    public java.util.List<IngestionRunDto> history(UUID id) {
        if (!documentRepository.existsById(id)) throw new java.util.NoSuchElementException("Document not found");
        return ingestionRunRepository.findByDocumentIdOrderByStartedAtDesc(id).stream().map(this::toDto).toList();
    }

    private IngestionRun getRun(String runId) {
        UUID uuid = parseUuid(runId, "Run");
        return ingestionRunRepository.findById(uuid)
                .orElseThrow(() -> new java.util.NoSuchElementException("Ingestion run not found: " + runId));
    }

    private void ensureRunning(IngestionRun run, String action) {
        if (!STATUS_RUNNING.equalsIgnoreCase(run.getStatus())) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT, "Cannot " + action + " run because status is " + run.getStatus());
        }
    }

    private UUID parseUuid(String value, String label) {
        try {
            return UUID.fromString(value == null ? "" : value);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(label + " id is not a valid UUID: " + value);
        }
    }

    private IngestionRunDto toDto(IngestionRun r) {
        return new IngestionRunDto(
                r.getId(),
                r.getDocument().getId(),
                r.getEmbeddingModel(),
                r.getStatus(),
                r.getStartedAt(),
                r.getFinishedAt(),
                r.getStats(),
                r.getErrorLog(),
                r.getRetryOfRunId(),
                r.getAttemptNo()
        );
    }
}