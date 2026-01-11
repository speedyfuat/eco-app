package com.ecochain.emissionfactor.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO for returning version history entries.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VersionHistoryDTO {
    
    private String id;
    private String factorId;
    private Integer version;
    private String changeType;
    private LocalDateTime changedAt;
    private String changedBy;
    private String changeReason;
    private String changeSummary;
    
    // Selected fields from the snapshot
    private String factorName;
    private Double factorValue;
    private String categoryCode;
    private String region;
}
