package com.ecochain.calculation.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.Valid;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BatchCalculationRequest {
    @Valid
    private List<LogisticsCalculationRequest> logistics;

    @Valid
    private List<EnergyCalculationRequest> energy;

    @Valid
    private List<ProcurementCalculationRequest> procurement;
}
