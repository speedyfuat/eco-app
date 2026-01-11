package com.ecochain.calculation.common.strategy.impl;

import com.ecochain.calculation.common.dto.CalculationResponse;
import com.ecochain.calculation.modules.logistics.dto.LogisticsCalculationRequest;
import com.ecochain.calculation.model.EmissionFactor;
import com.ecochain.calculation.common.strategy.TransportCalculationStrategy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;

public class RoadTransportStrategy implements TransportCalculationStrategy {

    private static final String TRANSPORT_MODE = "ROAD";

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
        auditTrail.put("adjustment_factor", 1.0);

        return new CalculationResponse(
                adjustedEmissions.setScale(4, RoundingMode.HALF_UP),
                factor.getMethodology(),
                factor.getSource(),
                factor.getUncertainty(),
                factor.getFactor_id(),
                "Emissions = Weight × Distance × Emission_Factor",
                auditTrail);
    }

    @Override
    public String getTransportMode() {
        return TRANSPORT_MODE;
    }

    @Override
    public BigDecimal applyMethodologyAdjustments(BigDecimal baseEmissions, EmissionFactor factor) {
        return baseEmissions;
    }
}
