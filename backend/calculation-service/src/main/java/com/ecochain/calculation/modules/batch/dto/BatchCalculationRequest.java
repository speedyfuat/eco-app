package com.ecochain.calculation.modules.batch.dto;

import com.ecochain.calculation.modules.energy.dto.EnergyCalculationRequest;
import com.ecochain.calculation.modules.logistics.dto.LogisticsCalculationRequest;
import com.ecochain.calculation.modules.procurement.dto.ProcurementCalculationRequest;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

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
