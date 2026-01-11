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
@Table(name = "organizations", indexes = {
    @Index(name = "idx_organizations_slug", columnList = "slug", unique = true),
    @Index(name = "idx_organizations_name", columnList = "name"),
    @Index(name = "idx_organizations_status", columnList = "status")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Organization {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 255)
    private String name;

    @Column(nullable = false, unique = true, length = 100)
    private String slug;

    @Column(length = 500)
    private String description;

    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @Column(name = "website_url", length = 500)
    private String websiteUrl;

    @Column(name = "industry_sector", length = 100)
    private String industrySector;

    @Column(name = "company_size")
    private Integer companySize;

    @Column(name = "tax_id", length = 50)
    private String taxId;

    @Column(name = "registration_number", length = 100)
    private String registrationNumber;

    @Embedded
    private Address address;

    @OneToMany(mappedBy = "organization", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<Project> projects = new HashSet<>();

    @OneToMany(mappedBy = "organization", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<User> users = new HashSet<>();

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private OrganizationStatus status;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private SubscriptionPlan subscriptionPlan;

    @Column(name = "subscription_start_date")
    private LocalDate subscriptionStartDate;

    @Column(name = "subscription_end_date")
    private LocalDate subscriptionEndDate;

    @Column(name = "max_projects")
    private Integer maxProjects;

    @Column(name = "max_users")
    private Integer maxUsers;

    @Column(name = "storage_quota_gb")
    private Long storageQuotaGb;

    @Column(name = "api_rate_limit")
    private Integer apiRateLimit;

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

    @Embeddable
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Address {
        @Column(length = 255)
        private String street;

        @Column(length = 100)
        private String city;

        @Column(length = 100)
        private String state;

        @Column(length = 20)
        private String postalCode;

        @Column(length = 100)
        private String country;

        @Column(length = 20)
        private String countryCode;
    }

    public enum OrganizationStatus {
        ACTIVE,
        PENDING_VERIFICATION,
        SUSPENDED,
        CANCELLED,
        DELETED
    }

    public enum SubscriptionPlan {
        FREE,
        STARTER,
        PROFESSIONAL,
        ENTERPRISE,
        CUSTOM
    }
}