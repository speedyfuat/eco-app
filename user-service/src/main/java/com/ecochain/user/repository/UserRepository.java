package com.ecochain.user.repository;

import com.ecochain.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findByUsername(String username);

    Optional<User> findByKeycloakId(String keycloakId);

    List<User> findByOrganizationId(Long organizationId);

    Page<User> findByOrganizationId(Long organizationId, Pageable pageable);

    @Query("SELECT u FROM User u WHERE u.organization.id = :organizationId AND u.status = 'ACTIVE'")
    List<User> findActiveUsersByOrganizationId(@Param("organizationId") Long organizationId);

    @Query("SELECT u FROM User u WHERE u.organization.id = :organizationId AND u.role = :role")
    List<User> findByOrganizationIdAndRole(@Param("organizationId") Long organizationId, @Param("role") User.UserRole role);

    @Query("SELECT u FROM User u WHERE u.email LIKE %:keyword% OR u.firstName LIKE %:keyword% OR u.lastName LIKE %:keyword%")
    Page<User> searchUsers(@Param("keyword") String keyword, Pageable pageable);

    @Query("SELECT u FROM User u WHERE u.lastLoginAt BETWEEN :startDate AND :endDate")
    List<User> findUsersByLastLoginBetween(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);

    @Query("SELECT COUNT(u) FROM User u WHERE u.organization.id = :organizationId")
    long countByOrganizationId(@Param("organizationId") Long organizationId);

    @Query("SELECT COUNT(u) FROM User u WHERE u.organization.id = :organizationId AND u.status = 'ACTIVE'")
    long countActiveUsersByOrganizationId(@Param("organizationId") Long organizationId);
}