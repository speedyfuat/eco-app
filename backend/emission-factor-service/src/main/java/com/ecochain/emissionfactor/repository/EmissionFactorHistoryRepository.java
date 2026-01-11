package com.ecochain.emissionfactor.repository;

import com.ecochain.emissionfactor.document.EmissionFactorHistory;
import com.ecochain.emissionfactor.document.EmissionFactorHistory.ChangeType;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository for emission factor history/audit records.
 */
@Repository
public interface EmissionFactorHistoryRepository extends MongoRepository<EmissionFactorHistory, String> {

    /**
     * Find all history entries for a specific factor, ordered by version descending.
     */
    List<EmissionFactorHistory> findByFactorIdOrderByVersionDesc(String factorId);

    /**
     * Find a specific version of an emission factor.
     */
    Optional<EmissionFactorHistory> findByFactorIdAndVersion(String factorId, Integer version);

    /**
     * Find the latest version number for a factor.
     */
    Optional<EmissionFactorHistory> findTopByFactorIdOrderByVersionDesc(String factorId);

    /**
     * Find changes made by a specific user.
     */
    List<EmissionFactorHistory> findByChangedByOrderByChangedAtDesc(String changedBy);

    /**
     * Find changes of a specific type.
     */
    List<EmissionFactorHistory> findByChangeTypeOrderByChangedAtDesc(ChangeType changeType);

    /**
     * Find changes within a date range.
     */
    List<EmissionFactorHistory> findByChangedAtBetweenOrderByChangedAtDesc(
            LocalDateTime start, LocalDateTime end);

    /**
     * Count versions for a specific factor.
     */
    long countByFactorId(String factorId);
}
