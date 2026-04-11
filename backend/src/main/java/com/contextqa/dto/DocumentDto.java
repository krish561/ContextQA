package com.contextqa.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record DocumentDto(
        UUID id,
        String title,
        String filename,
        OffsetDateTime uploadedAt,
        String metadata,
        String status
) {}