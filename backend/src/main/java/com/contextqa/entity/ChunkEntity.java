package com.contextqa.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.io.Serializable;
import java.util.UUID;

@Entity
@Table(name = "chunk_entities")
@Data
public class ChunkEntity implements Serializable {

    @EmbeddedId
    private ChunkEntityId id;

    @ManyToOne
    @MapsId("chunkId")
    @JoinColumn(name = "chunk_id")
    private Node chunk;

    @ManyToOne
    @MapsId("entityId")
    @JoinColumn(name = "entity_id")
    private EntityModel entity;

    @Column(name = "relevance_score")
    private Float relevanceScore = 1.0f;
}