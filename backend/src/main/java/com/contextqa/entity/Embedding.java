package com.contextqa.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Array;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "embeddings")
@Data
public class Embedding {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne
    @JoinColumn(name = "node_id")
    private Node node;

    @JdbcTypeCode(SqlTypes.VECTOR)
    @Array(length = 384)
    @Column(columnDefinition = "vector(384)")
    private float[] embedding;

    @Column(name = "model_name", nullable = false, length = 100)
    private String modelName;

    @CreationTimestamp
    @Column(name = "created_at")
    private OffsetDateTime createdAt;
}