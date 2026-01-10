package com.ecochain.user.repository;

import com.ecochain.user.entity.Project;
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
public interface ProjectRepository extends JpaRepository<Project, Long> {

    List<Project> findByOrganizationId(Long organizationId);

    Optional<Project> findByOrganizationIdAndSlug(Long organizationId, String slug);

    @Query("SELECT p FROM Project p WHERE p.organization.id = :organizationId AND p.status = :status")
    List<Project> findByOrganizationIdAndStatus(@Param("organizationId") Long organizationId, @Param("status") Project.ProjectStatus status);

    @Query("SELECT p FROM Project p WHERE p.organization.id = :organizationId AND p.reportingYear = :reportingYear")
    List<Project> findByOrganizationIdAndReportingYear(@Param("organizationId") Long organizationId, @Param("reportingYear") Integer reportingYear);

    @Query("SELECT p FROM Project p WHERE p.name LIKE %:keyword% OR p.description LIKE %:keyword%")
    Page<Project> searchProjects(@Param("keyword") String keyword, Pageable pageable);

    @Query("SELECT p FROM Project p WHERE p.organization.id = :organizationId AND p.startDate BETWEEN :startDate AND :endDate")
    List<Project> findByOrganizationIdAndDateRange(@Param("organizationId") Long organizationId, @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Query("SELECT COUNT(p) FROM Project p WHERE p.organization.id = :organizationId AND p.status = 'ACTIVE'")
    long countActiveProjectsByOrganizationId(@Param("organizationId") Long organizationId);

    @Query("SELECT p FROM Project p WHERE p.status = :status")
    List<Project> findByStatus(@Param("status") Project.ProjectStatus status);

    boolean existsByOrganizationIdAndSlug(Long organizationId, String slug);
}