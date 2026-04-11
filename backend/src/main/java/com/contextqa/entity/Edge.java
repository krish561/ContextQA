package com.contextqa.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "edges")
@Data
public class Edge {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne
    @JoinColumn(name = "from_node")
    private Node fromNode;

    @ManyToOne
    @JoinColumn(name = "to_node")
    private Node toNode;

    @Column(name = "edge_type", length = 50)
    private String edgeType = "graft";

    @Column(name = "weight")
    private Double weight = 1.0;

    @Column(columnDefinition = "jsonb")
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.JSON)
    private String metadata = "{}";

    @CreationTimestamp
    @Column(name = "created_at")
    private OffsetDateTime createdAt;
}