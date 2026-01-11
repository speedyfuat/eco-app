package com.ecochain.calculation.modules.energy.service;

import com.ecochain.calculation.common.client.EmissionFactorClient;
import com.ecochain.calculation.common.dto.CalculationResponse;
import com.ecochain.calculation.modules.energy.dto.EnergyCalculationRequest;
import com.ecochain.calculation.model.EmissionFactor;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Service
public class EnergyService {

    private static final Logger logger = LoggerFactory.getLogger(EnergyService.class);
    private final EmissionFactorClient emissionFactorClient;

    public EnergyService(EmissionFactorClient emissionFactorClient) {
        this.emissionFactorClient = emissionFactorClient;
    }

    @CircuitBreaker(name = "emissionFactorService", fallbackMethod = "calculateEnergyFallback")
    @Retry(name = "emissionFactorService")
    @TimeLimiter(name = "emissionFactorService")
    public CompletableFuture<CalculationResponse> calculateEnergy(EnergyCalculationRequest request) {
        // Null safety checks
        String energySource = request.getEnergy_source() != null ? request.getEnergy_source().toUpperCase() : "GRID";
        String region = request.getRegion() != null ? request.getRegion().toUpperCase() : "GLOBAL";
        BigDecimal consumptionKwh = request.getConsumption_kwh() != null ? request.getConsumption_kwh() : BigDecimal.ZERO;
        
        if (consumptionKwh.compareTo(BigDecimal.ZERO) == 0) {
            logger.info("consumption_kwh not provided or zero, using default: 0");
        }

        EmissionFactor factor = emissionFactorClient.fetchEnergyFactor(energySource, region);

        BigDecimal baseEmissions = consumptionKwh.multiply(factor.getCoefficient());
        BigDecimal adjustedEmissions = baseEmissions;

        Map<String, Object> auditTrail = new HashMap<>();
        auditTrail.put("consumption_kwh", consumptionKwh);
        auditTrail.put("energy_source", energySource);
        auditTrail.put("region", region);
        auditTrail.put("factor_coefficient", factor.getCoefficient());
        auditTrail.put("factor_unit", factor.getUnit());

        return CompletableFuture.completedFuture(new CalculationResponse(
                adjustedEmissions.setScale(4, RoundingMode.HALF_UP),
                factor.getMethodology(),
                factor.getSource(),
                factor.getUncertainty(),
                factor.getFactor_id(),
                "Emissions = Consumption_kWh × Emission_Factor",
                auditTrail));
    }

    public CompletableFuture<CalculationResponse> calculateEnergyFallback(EnergyCalculationRequest request,
            Exception exception) {
        logger.warn("Emission Factor Service unavailable for energy calculation, using fallback values. Error: {}",
                exception.getMessage());

        // Null safety for fallback
        String energySource = request.getEnergy_source() != null ? request.getEnergy_source().toUpperCase() : "GRID";
        String region = request.getRegion() != null ? request.getRegion().toUpperCase() : "GLOBAL";
        BigDecimal consumptionKwh = request.getConsumption_kwh() != null ? request.getConsumption_kwh() : BigDecimal.ZERO;

        Map<String, Object> auditTrail = new HashMap<>();
        auditTrail.put("fallback", true);
        auditTrail.put("consumption_kwh", consumptionKwh);
        auditTrail.put("energy_source", energySource);
        auditTrail.put("region", region);
        auditTrail.put("error", exception.getMessage());

        EmissionFactor fallbackFactor = new EmissionFactor(
                "FALLBACK-" + energySource,
                new BigDecimal("0.5000"),
                "kgCO2e/kWh",
                "FALLBACK_SOURCE",
                50.0,
                "IPCC 2006 Guidelines",
                2023,
                "GLOBAL");

        BigDecimal baseEmissions = consumptionKwh.multiply(fallbackFactor.getCoefficient());
        BigDecimal adjustedEmissions = baseEmissions;

        auditTrail.put("factor_coefficient", fallbackFactor.getCoefficient());
        auditTrail.put("factor_unit", fallbackFactor.getUnit());
        auditTrail.put("warning", "Fallback emission factor used - data may not be accurate");

        return CompletableFuture.completedFuture(new CalculationResponse(
                adjustedEmissions.setScale(4, RoundingMode.HALF_UP),
                fallbackFactor.getMethodology(),
                fallbackFactor.getSource(),
                fallbackFactor.getUncertainty(),
                fallbackFactor.getFactor_id(),
                "Emissions = Consumption_kWh × Emission_Factor",
                auditTrail));
    }
}
