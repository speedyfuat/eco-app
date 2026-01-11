package com.ecochain.user.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "projects", indexes = {
    @Index(name = "idx_projects_organization", columnList = "organization_id"),
    @Index(name = "idx_projects_slug", columnList = "slug"),
    @Index(name = "idx_projects_status", columnList = "status"),
    @Index(name = "idx_projects_year", columnList = "reporting_year")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(nullable = false, unique = true, length = 100)
    private String slug;

    @Column(length = 1000)
    private String description;

    @Column(name = "reporting_year")
    private Integer reportingYear;

    @Column(name = "baseline_year")
    private Integer baselineYear;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private ProjectStatus status;

    @Column(name = "base_currency", length = 3)
    private String baseCurrency;

    @Column(name = "reporting_boundary")
    private String reportingBoundary;

    @Column(name = "target_reduction_percentage")
    private Double targetReductionPercentage;

    @Column(name = "target_year")
    private Integer targetYear;

    @Column(name = "carbon_budget")
    private Double carbonBudget;

    @Column(name = "carbon_budget_unit", length = 20)
    private String carbonBudgetUnit;

    @Column(name = "verification_status")
    private String verificationStatus;

    @Column(name = "last_verified_date")
    private LocalDate lastVerifiedDate;

    @Column(name = "verified_by")
    private String verifiedBy;

    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<AuditLog> auditLogs = new HashSet<>();

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "updated_by")
    private Long updatedBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    public enum ProjectStatus {
        DRAFT,
        ACTIVE,
        ON_HOLD,
        COMPLETED,
        ARCHIVED,
        DELETED
    }
}