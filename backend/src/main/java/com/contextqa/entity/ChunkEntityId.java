package com.contextqa.entity;

import jakarta.persistence.Embeddable;
import lombok.Data;

import java.io.Serializable;
import java.util.UUID;

@Embeddable
@Data
public class ChunkEntityId implements Serializable {

    private UUID chunkId;
    private UUID entityId;
}