package com.ecochain.emissionfactor.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmissionFactorDTO {
    private String id;
    private String factorName;
    private String categoryCode;
    private String categoryName;
    private String subCategory;
    private String dataSource;
    private String sourceUrl;
    private Double factorValue;
    private String unitNumerator;
    private String unitDenominator;
    private String displayUnit;
    private Map<String, Object> metadata;
    private LocalDate validFrom;
    private LocalDate validTo;
    private String region;
    private String methodology;
    private Double uncertainty;
}
