package com.contextqa.controller;

import com.contextqa.dto.IngestionRunDto;
import com.contextqa.service.IngestionRunService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ingestion-runs")
@RequiredArgsConstructor
public class IngestionRunController {

    private final IngestionRunService ingestionRunService;

    @GetMapping("/{id}")
    public IngestionRunDto status(@PathVariable String id) {
        return ingestionRunService.status(id);
    }

    @PostMapping
    public ResponseEntity<IngestionRunDto> startRun(@RequestBody StartRunRequest request) {
        IngestionRunDto created = ingestionRunService.startRun(
                request.documentId(),
                request.embeddingModel()
        );
        return ResponseEntity.status(201).body(created);
    }

    @PatchMapping("/{id}/complete")
    public ResponseEntity<IngestionRunDto> completeRun(
            @PathVariable String id,
            @RequestBody CompleteRunRequest request) {

        IngestionRunDto updated = ingestionRunService.completeRun(id, request.stats());
        return ResponseEntity.ok(updated);
    }

    @PatchMapping("/{id}/fail")
    public ResponseEntity<IngestionRunDto> failRun(
            @PathVariable String id,
            @RequestBody FailRunRequest request) {

        IngestionRunDto updated = ingestionRunService.failRun(id, request.errorLog());
        return ResponseEntity.ok(updated);
    }

    @PatchMapping("/{id}/retry")
    public ResponseEntity<IngestionRunDto> retryRun(@PathVariable String id) {
        IngestionRunDto retry = ingestionRunService.retryRun(id);
        return ResponseEntity.status(201).body(retry);
    }

    public record StartRunRequest(String documentId, String embeddingModel) {}
    public record CompleteRunRequest(String stats) {}
    public record FailRunRequest(String errorLog) {}
}