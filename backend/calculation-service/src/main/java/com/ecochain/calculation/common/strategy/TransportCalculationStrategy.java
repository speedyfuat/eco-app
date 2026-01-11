package com.ecochain.calculation.common.strategy;

import com.ecochain.calculation.common.dto.CalculationResponse;
import com.ecochain.calculation.modules.logistics.dto.LogisticsCalculationRequest;
import com.ecochain.calculation.model.EmissionFactor;

import java.math.BigDecimal;

public interface TransportCalculationStrategy {

    CalculationResponse calculate(LogisticsCalculationRequest request, EmissionFactor factor);

    String getTransportMode();

    BigDecimal applyMethodologyAdjustments(BigDecimal baseEmissions, EmissionFactor factor);
}
