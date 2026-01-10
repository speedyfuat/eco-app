package com.ecochain.user.repository;

import com.ecochain.user.entity.Organization;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrganizationRepository extends JpaRepository<Organization, Long> {

    Optional<Organization> findBySlug(String slug);

    @Query("SELECT o FROM Organization o WHERE o.slug LIKE %:keyword% OR o.name LIKE %:keyword%")
    Page<Organization> searchOrganizations(@Param("keyword") String keyword, Pageable pageable);

    @Query("SELECT o FROM Organization o WHERE o.subscriptionEndDate < :currentDate AND o.status = 'ACTIVE'")
    List<Organization> findOrganizationsWithExpiredSubscriptions(@Param("currentDate") LocalDate currentDate);

    @Query("SELECT o FROM Organization o WHERE o.status = :status")
    List<Organization> findByStatus(@Param("status") Organization.OrganizationStatus status);

    @Query("SELECT o FROM Organization o WHERE o.subscriptionPlan = :plan")
    List<Organization> findBySubscriptionPlan(@Param("plan") Organization.SubscriptionPlan plan);

    @Query("SELECT COUNT(o) FROM Organization o WHERE o.status = 'ACTIVE'")
    long countActiveOrganizations();

    boolean existsBySlug(String slug);
}