package com.contextqa.controller;

import com.contextqa.entity.IngestionRun;
import com.contextqa.service.IngestionRunService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/ingestion-runs")
@RequiredArgsConstructor
public class IngestionRunController {

    private final IngestionRunService ingestionRunService;

    @PostMapping
    public ResponseEntity<IngestionRun> startRun(@RequestBody StartRunRequest request) {
        IngestionRun run = ingestionRunService.startRun(
                request.documentId(),
                request.embeddingModel()
        );
        return ResponseEntity.ok(run);
    }

    @PatchMapping("/{runId}/complete")
    public ResponseEntity<IngestionRun> completeRun(
            @PathVariable UUID runId,
            @RequestBody CompleteRunRequest request) {
        IngestionRun run = ingestionRunService.completeRun(runId, request.stats());
        return ResponseEntity.ok(run);
    }

    @PatchMapping("/{runId}/fail")
    public ResponseEntity<IngestionRun> failRun(
            @PathVariable UUID runId,
            @RequestBody FailRunRequest request) {
        IngestionRun run = ingestionRunService.failRun(runId, request.errorLog());
        return ResponseEntity.ok(run);
    }

    record StartRunRequest(UUID documentId, String embeddingModel) {}
    record CompleteRunRequest(String stats) {}
    record FailRunRequest(String errorLog) {}
}