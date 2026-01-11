package com.ecochain.calculation.modules.procurement.service;

import com.ecochain.calculation.common.client.EmissionFactorClient;
import com.ecochain.calculation.common.dto.CalculationResponse;
import com.ecochain.calculation.modules.procurement.dto.ProcurementCalculationRequest;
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
public class ProcurementService {

    private static final Logger logger = LoggerFactory.getLogger(ProcurementService.class);
    private final EmissionFactorClient emissionFactorClient;

    public ProcurementService(EmissionFactorClient emissionFactorClient) {
        this.emissionFactorClient = emissionFactorClient;
    }

    @CircuitBreaker(name = "emissionFactorService", fallbackMethod = "calculateProcurementFallback")
    @Retry(name = "emissionFactorService")
    @TimeLimiter(name = "emissionFactorService")
    public CompletableFuture<CalculationResponse> calculateProcurement(ProcurementCalculationRequest request) {
        // Null safety checks
        String category = request.getCategory() != null ? request.getCategory().toUpperCase() : "OFFICE_SUPPLIES";
        String currency = request.getCurrency() != null ? request.getCurrency().toUpperCase() : "USD";
        BigDecimal spendAmount = request.getSpend_amount() != null ? request.getSpend_amount() : BigDecimal.ZERO;
        
        EmissionFactor factor = emissionFactorClient.fetchProcurementFactor(category, currency);

        BigDecimal baseEmissions = spendAmount.multiply(factor.getCoefficient());
        BigDecimal adjustedEmissions = baseEmissions;

        Map<String, Object> auditTrail = new HashMap<>();
        auditTrail.put("spend_amount", spendAmount);
        auditTrail.put("currency", currency);
        auditTrail.put("category", category);
        auditTrail.put("factor_coefficient", factor.getCoefficient());
        auditTrail.put("factor_unit", factor.getUnit());

        return CompletableFuture.completedFuture(new CalculationResponse(
                adjustedEmissions.setScale(4, RoundingMode.HALF_UP),
                factor.getMethodology(),
                factor.getSource(),
                factor.getUncertainty(),
                factor.getFactor_id(),
                "Emissions = Spend_Amount × Emission_Factor",
                auditTrail));
    }

    public CompletableFuture<CalculationResponse> calculateProcurementFallback(
            ProcurementCalculationRequest request,
            Exception exception) {
        logger.warn("Emission Factor Service unavailable for procurement calculation, using fallback values. Error: {}",
                exception.getMessage());

        // Null safety for fallback
        String category = request.getCategory() != null ? request.getCategory().toUpperCase() : "OFFICE_SUPPLIES";
        String currency = request.getCurrency() != null ? request.getCurrency().toUpperCase() : "USD";
        BigDecimal spendAmount = request.getSpend_amount() != null ? request.getSpend_amount() : BigDecimal.ZERO;

        Map<String, Object> auditTrail = new HashMap<>();
        auditTrail.put("fallback", true);
        auditTrail.put("spend_amount", spendAmount);
        auditTrail.put("currency", currency);
        auditTrail.put("category", category);
        auditTrail.put("error", exception.getMessage());

        EmissionFactor fallbackFactor = new EmissionFactor(
                "FALLBACK-" + category,
                new BigDecimal("0.8000"),
                "kgCO2e/USD",
                "FALLBACK_SOURCE",
                50.0,
                "IPCC 2006 Guidelines",
                2023,
                "GLOBAL");

        BigDecimal baseEmissions = spendAmount.multiply(fallbackFactor.getCoefficient());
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
                "Emissions = Spend_Amount × Emission_Factor",
                auditTrail));
    }
}
