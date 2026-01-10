package com.ecochain.calculation.strategy;

import com.ecochain.calculation.dto.CalculationResponse;
import com.ecochain.calculation.dto.LogisticsCalculationRequest;
import com.ecochain.calculation.model.EmissionFactor;

import java.math.BigDecimal;

public interface TransportCalculationStrategy {

    CalculationResponse calculate(LogisticsCalculationRequest request, EmissionFactor factor);

    String getTransportMode();

    BigDecimal applyMethodologyAdjustments(BigDecimal baseEmissions, EmissionFactor factor);
}
