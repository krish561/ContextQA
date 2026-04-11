package com.contextqa.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record NodeDto(
        UUID id,
        UUID documentId,
        UUID parentId,
        String nodeType,
        String title,
        String content,
        Integer chunkIndex,
        String path,
        String metadata,
        OffsetDateTime createdAt
) {}