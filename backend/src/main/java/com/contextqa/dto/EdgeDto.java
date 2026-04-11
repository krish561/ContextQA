package com.contextqa.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record EdgeDto(
        UUID id,
        UUID fromNodeId,
        UUID toNodeId,
        String edgeType,
        Double weight,
        String metadata,
        OffsetDateTime createdAt
) {}