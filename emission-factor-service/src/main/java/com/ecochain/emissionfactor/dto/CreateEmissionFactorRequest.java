package com.ecochain.emissionfactor.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateEmissionFactorRequest {
    @NotBlank
    private String factorName;
    @NotBlank
    private String categoryCode;
    @NotBlank
    private String dataSource;
    @NotNull
    private Double factorValue;
    @NotBlank
    private String unitNumerator;

    private String unitDenominator;
    private String region;
    private LocalDate validFrom;
    private LocalDate validTo;

    private Map<String, Object> metadata;
}
