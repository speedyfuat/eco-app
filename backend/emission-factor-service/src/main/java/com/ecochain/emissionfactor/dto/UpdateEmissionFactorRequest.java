package com.ecochain.emissionfactor.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.Map;

/**
 * Request DTO for updating an emission factor.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateEmissionFactorRequest {
    
    private String factorName;
    private String categoryCode;
    private String categoryName;
    private String subCategory;
    private String sector;
    private String dataSource;
    private Double factorValue;
    private String unitNumerator;
    private String unitDenominator;
    private String displayUnit;
    private String region;
    private LocalDate validFrom;
    private LocalDate validTo;
    private String methodology;
    private String notes;
    private Map<String, Object> metadata;
    
    /**
     * Reason for the update (required for version tracking).
     */
    private String changeReason;
}
