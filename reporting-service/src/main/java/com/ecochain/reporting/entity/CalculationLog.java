package com.ecochain.reporting.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "calculation_logs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CalculationLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(name = "total_co2", nullable = false)
    private BigDecimal totalCo2;

    @Column(name = "scope")
    private String scope;

    @Column(columnDefinition = "TEXT")
    private String details; // JSON or descriptive string

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
