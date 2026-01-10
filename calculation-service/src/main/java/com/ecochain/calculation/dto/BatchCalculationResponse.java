package com.ecochain.calculation.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BatchCalculationResponse {
    private List<CalculationResponse> logistics;
    private List<CalculationResponse> energy;
    private List<CalculationResponse> procurement;
}
