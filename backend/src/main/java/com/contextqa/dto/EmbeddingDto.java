package com.contextqa.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record EmbeddingDto(
        UUID id,
        UUID nodeId,
        String modelName,
        OffsetDateTime createdAt
) {}