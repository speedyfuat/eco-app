package com.ecochain.calculation.common.strategy.impl;

import com.ecochain.calculation.common.dto.CalculationResponse;
import com.ecochain.calculation.modules.logistics.dto.LogisticsCalculationRequest;
import com.ecochain.calculation.model.EmissionFactor;
import com.ecochain.calculation.common.strategy.TransportCalculationStrategy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;

public class AirTransportStrategy implements TransportCalculationStrategy {

    private static final String TRANSPORT_MODE = "AIR";
    private static final BigDecimal RADIATIVE_FORCING_FACTOR = new BigDecimal("1.901");

    @Override
    public CalculationResponse calculate(LogisticsCalculationRequest request, EmissionFactor factor) {
        BigDecimal activityData = request.getWeight().multiply(request.getDistance());
        BigDecimal baseEmissions = activityData.multiply(factor.getCoefficient());
        BigDecimal adjustedEmissions = applyMethodologyAdjustments(baseEmissions, factor);

        Map<String, Object> auditTrail = new HashMap<>();
        auditTrail.put("weight_kg", request.getWeight());
        auditTrail.put("distance_km", request.getDistance());
        auditTrail.put("activity_data", activityData);
        auditTrail.put("factor_coefficient", factor.getCoefficient());
        auditTrail.put("factor_unit", factor.getUnit());
        auditTrail.put("vehicle_type", request.getVehicle_type());
        auditTrail.put("radiative_forcing_factor", RADIATIVE_FORCING_FACTOR);
        auditTrail.put("adjustment_applied", "RADIATIVE_FORCING");

        return new CalculationResponse(
                adjustedEmissions.setScale(4, RoundingMode.HALF_UP),
                factor.getMethodology() + " with Radiative Forcing",
                factor.getSource(),
                factor.getUncertainty(),
                factor.getFactor_id(),
                "Emissions = Weight × Distance × Emission_Factor × RF_Factor (1.901)",
                auditTrail);
    }

    @Override
    public String getTransportMode() {
        return TRANSPORT_MODE;
    }

    @Override
    public BigDecimal applyMethodologyAdjustments(BigDecimal baseEmissions, EmissionFactor factor) {
        return baseEmissions.multiply(RADIATIVE_FORCING_FACTOR);
    }
}
