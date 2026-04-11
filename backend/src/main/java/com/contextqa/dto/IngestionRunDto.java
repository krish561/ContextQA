package com.contextqa.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record IngestionRunDto(
        UUID id,
        UUID documentId,
        String embeddingModel,
        String status,
        OffsetDateTime startedAt,
        OffsetDateTime finishedAt,
        String stats,
        String errorLog,
        UUID retryOfRunId,
        Integer attemptNo
) {}