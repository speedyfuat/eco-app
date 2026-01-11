package com.ecochain.emissionfactor.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

/**
 * Tracks the history of changes to emission factors for version management.
 * Each time an emission factor is updated, a snapshot is saved here.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "emission_factor_history")
public class EmissionFactorHistory {

    @Id
    private String id;

    /**
     * The ID of the emission factor this history entry belongs to.
     */
    @Indexed
    private String factorId;

    /**
     * Version number (incremented with each change).
     */
    private Integer version;

    /**
     * Type of change: CREATE, UPDATE, DEPRECATE, RESTORE
     */
    @Indexed
    private ChangeType changeType;

    /**
     * Complete snapshot of the emission factor at the time of change.
     */
    private EmissionFactor snapshot;

    /**
     * When the change was made.
     */
    @Indexed
    private LocalDateTime changedAt;

    /**
     * User or system that made the change.
     */
    private String changedBy;

    /**
     * Reason for the change.
     */
    private String changeReason;

    /**
     * Summary of what fields were changed (for UPDATE operations).
     */
    private String changeSummary;

    public enum ChangeType {
        CREATE,      // Initial creation
        UPDATE,      // Value or metadata update
        DEPRECATE,   // Marked as deprecated
        RESTORE,     // Restored from a previous version
        DELETE       // Soft delete
    }
}
