package com.contextqa.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "resources")
@Data
public class Resource {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 20)
    private String kind; // 'local' or 'remote'

    @Column(length = 50)
    private String provider; // 'onnx', 'nim', 'openai', 'ollama'

    @Column(columnDefinition = "jsonb")
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.JSON)
    private String capabilities; // {"embedding": true, "generation": false}

    @Column(columnDefinition = "jsonb")
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.JSON)
    private String config; // API keys, endpoints, file paths

    private Integer priority = 10;

    @Column(name = "resource_cost", columnDefinition = "jsonb")
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.JSON)
    private String resourceCost; // {"ram_mb": 2048, "latency_ms": 500}

    @Column(length = 20)
    private String status = "active"; // active, disabled, error

    @CreationTimestamp
    @Column(name = "created_at")
    private OffsetDateTime createdAt;
}