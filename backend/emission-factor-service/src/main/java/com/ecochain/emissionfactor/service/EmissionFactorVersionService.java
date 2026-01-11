package com.ecochain.emissionfactor.service;

import com.ecochain.emissionfactor.document.EmissionFactor;
import com.ecochain.emissionfactor.document.EmissionFactorHistory;
import com.ecochain.emissionfactor.document.EmissionFactorHistory.ChangeType;
import com.ecochain.emissionfactor.repository.EmissionFactorHistoryRepository;
import com.ecochain.emissionfactor.repository.EmissionFactorRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Service for managing emission factor versions and tracking changes.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmissionFactorVersionService {

    private final EmissionFactorRepository factorRepository;
    private final EmissionFactorHistoryRepository historyRepository;

    /**
     * Record the creation of a new emission factor.
     */
    public void recordCreation(EmissionFactor factor, String createdBy) {
        createHistoryEntry(factor, ChangeType.CREATE, createdBy, "Initial creation", 1);
    }

    /**
     * Update an emission factor and record the change.
     * 
     * @param factorId The ID of the factor to update
     * @param updatedFactor The updated factor data
     * @param changedBy Who made the change
     * @param changeReason Why the change was made
     * @return The updated emission factor
     */
    public EmissionFactor updateWithHistory(String factorId, EmissionFactor updatedFactor, 
                                            String changedBy, String changeReason) {
        
        Optional<EmissionFactor> existingOpt = factorRepository.findById(factorId);
        if (existingOpt.isEmpty()) {
            throw new IllegalArgumentException("Emission factor not found: " + factorId);
        }
        
        EmissionFactor existing = existingOpt.get();
        
        // Calculate next version
        int nextVersion = getNextVersion(factorId);
        
        // Build change summary
        String changeSummary = buildChangeSummary(existing, updatedFactor);
        
        // Update the factor
        updatedFactor.setId(factorId);
        updatedFactor.setUpdatedAt(LocalDateTime.now());
        EmissionFactor saved = factorRepository.save(updatedFactor);
        
        // Record in history
        createHistoryEntry(saved, ChangeType.UPDATE, changedBy, changeReason, nextVersion, changeSummary);
        
        log.info("Updated emission factor {} to version {}", factorId, nextVersion);
        return saved;
    }

    /**
     * Deprecate an emission factor and optionally specify a replacement.
     */
    public EmissionFactor deprecate(String factorId, String replacementFactorId, 
                                    String changedBy, String reason) {
        
        Optional<EmissionFactor> existingOpt = factorRepository.findById(factorId);
        if (existingOpt.isEmpty()) {
            throw new IllegalArgumentException("Emission factor not found: " + factorId);
        }
        
        EmissionFactor factor = existingOpt.get();
        factor.setIsDeprecated(true);
        factor.setIsActive(false);
        factor.setReplacedByFactorId(replacementFactorId);
        factor.setUpdatedAt(LocalDateTime.now());
        
        EmissionFactor saved = factorRepository.save(factor);
        
        int nextVersion = getNextVersion(factorId);
        String summary = replacementFactorId != null 
                ? "Deprecated, replaced by: " + replacementFactorId
                : "Deprecated, no replacement specified";
        
        createHistoryEntry(saved, ChangeType.DEPRECATE, changedBy, reason, nextVersion, summary);
        
        log.info("Deprecated emission factor {}, replacement: {}", factorId, replacementFactorId);
        return saved;
    }

    /**
     * Rollback an emission factor to a previous version.
     */
    public EmissionFactor rollbackToVersion(String factorId, Integer targetVersion, 
                                            String changedBy, String reason) {
        
        Optional<EmissionFactorHistory> historyOpt = 
                historyRepository.findByFactorIdAndVersion(factorId, targetVersion);
        
        if (historyOpt.isEmpty()) {
            throw new IllegalArgumentException(
                    "Version " + targetVersion + " not found for factor: " + factorId);
        }
        
        EmissionFactorHistory history = historyOpt.get();
        EmissionFactor snapshot = history.getSnapshot();
        
        // Restore the snapshot
        snapshot.setUpdatedAt(LocalDateTime.now());
        EmissionFactor restored = factorRepository.save(snapshot);
        
        int nextVersion = getNextVersion(factorId);
        String summary = "Rolled back to version " + targetVersion;
        
        createHistoryEntry(restored, ChangeType.RESTORE, changedBy, reason, nextVersion, summary);
        
        log.info("Rolled back emission factor {} to version {}", factorId, targetVersion);
        return restored;
    }

    /**
     * Get the full version history for an emission factor.
     */
    public List<EmissionFactorHistory> getHistory(String factorId) {
        return historyRepository.findByFactorIdOrderByVersionDesc(factorId);
    }

    /**
     * Get a specific version snapshot.
     */
    public Optional<EmissionFactor> getVersion(String factorId, Integer version) {
        return historyRepository.findByFactorIdAndVersion(factorId, version)
                .map(EmissionFactorHistory::getSnapshot);
    }

    /**
     * Get the total number of versions for a factor.
     */
    public long getVersionCount(String factorId) {
        return historyRepository.countByFactorId(factorId);
    }

    /**
     * Compare two versions of an emission factor.
     */
    public String compareVersions(String factorId, Integer version1, Integer version2) {
        Optional<EmissionFactorHistory> h1 = historyRepository.findByFactorIdAndVersion(factorId, version1);
        Optional<EmissionFactorHistory> h2 = historyRepository.findByFactorIdAndVersion(factorId, version2);
        
        if (h1.isEmpty() || h2.isEmpty()) {
            throw new IllegalArgumentException("One or both versions not found");
        }
        
        EmissionFactor f1 = h1.get().getSnapshot();
        EmissionFactor f2 = h2.get().getSnapshot();
        
        return buildChangeSummary(f1, f2);
    }

    private int getNextVersion(String factorId) {
        return historyRepository.findTopByFactorIdOrderByVersionDesc(factorId)
                .map(h -> h.getVersion() + 1)
                .orElse(1);
    }

    private void createHistoryEntry(EmissionFactor factor, ChangeType changeType, 
                                    String changedBy, String reason, int version) {
        createHistoryEntry(factor, changeType, changedBy, reason, version, null);
    }

    private void createHistoryEntry(EmissionFactor factor, ChangeType changeType, 
                                    String changedBy, String reason, int version, String summary) {
        EmissionFactorHistory history = EmissionFactorHistory.builder()
                .id(UUID.randomUUID().toString())
                .factorId(factor.getId())
                .version(version)
                .changeType(changeType)
                .snapshot(factor)
                .changedAt(LocalDateTime.now())
                .changedBy(changedBy != null ? changedBy : "SYSTEM")
                .changeReason(reason)
                .changeSummary(summary)
                .build();
        
        historyRepository.save(history);
        log.debug("Created history entry for factor {}, version {}, type {}", 
                factor.getId(), version, changeType);
    }

    private String buildChangeSummary(EmissionFactor oldFactor, EmissionFactor newFactor) {
        StringBuilder changes = new StringBuilder();
        
        if (oldFactor.getFactorValue() != null && newFactor.getFactorValue() != null 
                && !oldFactor.getFactorValue().equals(newFactor.getFactorValue())) {
            changes.append(String.format("factorValue: %s → %s; ", 
                    oldFactor.getFactorValue(), newFactor.getFactorValue()));
        }
        
        if (!equals(oldFactor.getFactorName(), newFactor.getFactorName())) {
            changes.append(String.format("factorName: '%s' → '%s'; ", 
                    oldFactor.getFactorName(), newFactor.getFactorName()));
        }
        
        if (!equals(oldFactor.getCategoryCode(), newFactor.getCategoryCode())) {
            changes.append(String.format("categoryCode: %s → %s; ", 
                    oldFactor.getCategoryCode(), newFactor.getCategoryCode()));
        }
        
        if (!equals(oldFactor.getRegion(), newFactor.getRegion())) {
            changes.append(String.format("region: %s → %s; ", 
                    oldFactor.getRegion(), newFactor.getRegion()));
        }
        
        if (!equals(oldFactor.getValidFrom(), newFactor.getValidFrom())) {
            changes.append(String.format("validFrom: %s → %s; ", 
                    oldFactor.getValidFrom(), newFactor.getValidFrom()));
        }
        
        if (!equals(oldFactor.getValidTo(), newFactor.getValidTo())) {
            changes.append(String.format("validTo: %s → %s; ", 
                    oldFactor.getValidTo(), newFactor.getValidTo()));
        }
        
        return changes.length() > 0 ? changes.toString() : "No significant changes detected";
    }

    private boolean equals(Object a, Object b) {
        if (a == null && b == null) return true;
        if (a == null || b == null) return false;
        return a.equals(b);
    }
}
