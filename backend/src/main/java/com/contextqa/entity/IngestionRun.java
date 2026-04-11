package com.contextqa.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "ingestion_runs")
@Data
public class IngestionRun {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne
    @JoinColumn(name = "doc_id")
    private Document document;

    @Column(name = "embedding_model", length = 100)
    private String embeddingModel;

    @Column(length = 20)
    private String status = "running"; // running, completed, failed, partial

    @Column(name = "started_at", nullable = false)
    private OffsetDateTime startedAt;

    @Column(name = "finished_at")
    private OffsetDateTime finishedAt;

    @Column(columnDefinition = "jsonb")
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.JSON)
    private String stats; // {"chunks": 42, "sections": 5, "errors": []}

    @Column(name = "error_log", columnDefinition = "TEXT")
    private String errorLog;

    @Column(name = "retry_of_run_id")
    private UUID retryOfRunId;

    @Column(name = "attempt_no", nullable = false)
    private Integer attemptNo = 1;

}