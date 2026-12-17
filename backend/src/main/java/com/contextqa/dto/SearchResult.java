package com.contextqa.dto;

import java.util.UUID;

public record SearchResult(UUID documentId, String documentTitle, String filename,
                           String section, UUID sectionId, UUID nodeId, Integer chunkIndex,
                           String content, String modelName, double similarity) {}
