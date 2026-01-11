package com.ecochain.calculation.modules.batch.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import com.ecochain.calculation.common.dto.CalculationResponse;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BatchCalculationResponse {
    private List<CalculationResponse> logistics;
    private List<CalculationResponse> energy;
    private List<CalculationResponse> procurement;
}
