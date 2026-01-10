package com.ecochain.calculation.service;

import com.ecochain.calculation.client.EmissionFactorClient;
import com.ecochain.calculation.dto.CalculationResponse;
import com.ecochain.calculation.dto.EnergyCalculationRequest;
import com.ecochain.calculation.dto.LogisticsCalculationRequest;
import com.ecochain.calculation.dto.ProcurementCalculationRequest;
import com.ecochain.calculation.model.EmissionFactor;
import com.ecochain.calculation.strategy.TransportCalculationStrategy;
import com.ecochain.calculation.strategy.impl.AirTransportStrategy;
import com.ecochain.calculation.strategy.impl.RailTransportStrategy;
import com.ecochain.calculation.strategy.impl.RoadTransportStrategy;
import com.ecochain.calculation.strategy.impl.SeaTransportStrategy;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Service
public class LogisticsCalculationService {

        private static final Logger logger = LoggerFactory.getLogger(LogisticsCalculationService.class);

        private final EmissionFactorClient emissionFactorClient;
        private final Map<String, TransportCalculationStrategy> transportStrategies;

        public LogisticsCalculationService(EmissionFactorClient emissionFactorClient) {
                this.emissionFactorClient = emissionFactorClient;
                this.transportStrategies = new HashMap<>();
                this.transportStrategies.put("ROAD", new RoadTransportStrategy());
                this.transportStrategies.put("AIR", new AirTransportStrategy());
                this.transportStrategies.put("SEA", new SeaTransportStrategy());
                this.transportStrategies.put("RAIL", new RailTransportStrategy());
        }

        @CircuitBreaker(name = "emissionFactorService", fallbackMethod = "calculateLogisticsFallback")
        @Retry(name = "emissionFactorService")
        @TimeLimiter(name = "emissionFactorService")
        public CompletableFuture<CalculationResponse> calculateLogistics(LogisticsCalculationRequest request) {
                TransportCalculationStrategy strategy = transportStrategies
                                .get(request.getTransport_mode().toUpperCase());

                if (strategy == null) {
                        throw new IllegalArgumentException(
                                        "Unsupported transport mode: " + request.getTransport_mode());
                }

                EmissionFactor factor = emissionFactorClient.fetchLogisticsFactor(
                                request.getTransport_mode().toUpperCase(),
                                request.getVehicle_type().toUpperCase());

                return CompletableFuture.completedFuture(strategy.calculate(request, factor));
        }

        protected CompletableFuture<CalculationResponse> calculateLogisticsFallback(LogisticsCalculationRequest request,
                        Exception exception) {
                if (transportStrategies == null) {
                        logger.error("Transport strategies map is null in fallback!");
                        // return specific error or rethrow
                        return CompletableFuture.failedFuture(new RuntimeException("Transport strategies unavailable"));
                }
                logger.warn("Emission Factor Service unavailable for logistics calculation, using fallback values. Error: {}",
                                exception.getMessage());

                EmissionFactor fallbackFactor = new EmissionFactor(
                                "FALLBACK-" + request.getTransport_mode().toUpperCase(),
                                new BigDecimal("0.1500"),
                                "kgCO2e/tkm",
                                "FALLBACK_SOURCE",
                                50.0,
                                "IPCC 2006 Guidelines",
                                2023,
                                "GLOBAL");

                TransportCalculationStrategy strategy = transportStrategies
                                .get(request.getTransport_mode().toUpperCase());
                CalculationResponse response = strategy.calculate(request, fallbackFactor);

                Map<String, Object> existingAuditTrail = response.getAudit_trail();
                existingAuditTrail.put("fallback", true);
                existingAuditTrail.put("transport_mode", request.getTransport_mode());
                existingAuditTrail.put("vehicle_type", request.getVehicle_type());
                existingAuditTrail.put("error", exception.getMessage());
                existingAuditTrail.put("warning", "Fallback emission factor used - data may not be accurate");

                return CompletableFuture.completedFuture(response);
        }

        @CircuitBreaker(name = "emissionFactorService", fallbackMethod = "calculateEnergyFallback")
        @Retry(name = "emissionFactorService")
        @TimeLimiter(name = "emissionFactorService")
        public CompletableFuture<CalculationResponse> calculateEnergy(EnergyCalculationRequest request) {
                EmissionFactor factor = emissionFactorClient.fetchEnergyFactor(
                                request.getEnergy_source().toUpperCase(),
                                request.getRegion().toUpperCase());

                BigDecimal baseEmissions = request.getConsumption_kwh().multiply(factor.getCoefficient());
                BigDecimal adjustedEmissions = baseEmissions;

                Map<String, Object> auditTrail = new HashMap<>();
                auditTrail.put("consumption_kwh", request.getConsumption_kwh());
                auditTrail.put("energy_source", request.getEnergy_source());
                auditTrail.put("region", request.getRegion());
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

        private CompletableFuture<CalculationResponse> calculateEnergyFallback(EnergyCalculationRequest request,
                        Exception exception) {
                logger.warn("Emission Factor Service unavailable for energy calculation, using fallback values. Error: {}",
                                exception.getMessage());

                Map<String, Object> auditTrail = new HashMap<>();
                auditTrail.put("fallback", true);
                auditTrail.put("consumption_kwh", request.getConsumption_kwh());
                auditTrail.put("energy_source", request.getEnergy_source());
                auditTrail.put("region", request.getRegion());
                auditTrail.put("error", exception.getMessage());

                EmissionFactor fallbackFactor = new EmissionFactor(
                                "FALLBACK-" + request.getEnergy_source().toUpperCase(),
                                new BigDecimal("0.5000"),
                                "kgCO2e/kWh",
                                "FALLBACK_SOURCE",
                                50.0,
                                "IPCC 2006 Guidelines",
                                2023,
                                "GLOBAL");

                BigDecimal baseEmissions = request.getConsumption_kwh().multiply(fallbackFactor.getCoefficient());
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

        @CircuitBreaker(name = "emissionFactorService", fallbackMethod = "calculateProcurementFallback")
        @Retry(name = "emissionFactorService")
        @TimeLimiter(name = "emissionFactorService")
        public CompletableFuture<CalculationResponse> calculateProcurement(ProcurementCalculationRequest request) {
                EmissionFactor factor = emissionFactorClient.fetchProcurementFactor(
                                request.getCategory().toUpperCase(),
                                request.getCurrency().toUpperCase());

                BigDecimal baseEmissions = request.getSpend_amount().multiply(factor.getCoefficient());
                BigDecimal adjustedEmissions = baseEmissions;

                Map<String, Object> auditTrail = new HashMap<>();
                auditTrail.put("spend_amount", request.getSpend_amount());
                auditTrail.put("currency", request.getCurrency());
                auditTrail.put("category", request.getCategory());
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

        private CompletableFuture<CalculationResponse> calculateProcurementFallback(
                        ProcurementCalculationRequest request,
                        Exception exception) {
                logger.warn("Emission Factor Service unavailable for procurement calculation, using fallback values. Error: {}",
                                exception.getMessage());

                Map<String, Object> auditTrail = new HashMap<>();
                auditTrail.put("fallback", true);
                auditTrail.put("spend_amount", request.getSpend_amount());
                auditTrail.put("currency", request.getCurrency());
                auditTrail.put("category", request.getCategory());
                auditTrail.put("error", exception.getMessage());

                EmissionFactor fallbackFactor = new EmissionFactor(
                                "FALLBACK-" + request.getCategory().toUpperCase(),
                                new BigDecimal("0.8000"),
                                "kgCO2e/USD",
                                "FALLBACK_SOURCE",
                                50.0,
                                "IPCC 2006 Guidelines",
                                2023,
                                "GLOBAL");

                BigDecimal baseEmissions = request.getSpend_amount().multiply(fallbackFactor.getCoefficient());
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

        public CompletableFuture<com.ecochain.calculation.dto.BatchCalculationResponse> calculateBatch(
                        com.ecochain.calculation.dto.BatchCalculationRequest request) {
                CompletableFuture<java.util.List<CalculationResponse>> logisticsFuture = processLogisticsBatch(
                                request.getLogistics());
                CompletableFuture<java.util.List<CalculationResponse>> energyFuture = processEnergyBatch(
                                request.getEnergy());
                CompletableFuture<java.util.List<CalculationResponse>> procurementFuture = processProcurementBatch(
                                request.getProcurement());

                return CompletableFuture.allOf(logisticsFuture, energyFuture, procurementFuture)
                                .thenApply(v -> new com.ecochain.calculation.dto.BatchCalculationResponse(
                                                logisticsFuture.join(),
                                                energyFuture.join(),
                                                procurementFuture.join()));
        }

        private CompletableFuture<java.util.List<CalculationResponse>> processLogisticsBatch(
                        java.util.List<LogisticsCalculationRequest> requests) {
                if (requests == null || requests.isEmpty()) {
                        return CompletableFuture.completedFuture(java.util.Collections.emptyList());
                }

                java.util.List<CompletableFuture<CalculationResponse>> futures = requests.stream()
                                .map(this::calculateLogistics)
                                .collect(java.util.stream.Collectors.toList());

                return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                                .thenApply(v -> futures.stream()
                                                .map(CompletableFuture::join)
                                                .collect(java.util.stream.Collectors.toList()));
        }

        private CompletableFuture<java.util.List<CalculationResponse>> processEnergyBatch(
                        java.util.List<EnergyCalculationRequest> requests) {
                if (requests == null || requests.isEmpty()) {
                        return CompletableFuture.completedFuture(java.util.Collections.emptyList());
                }

                java.util.List<CompletableFuture<CalculationResponse>> futures = requests.stream()
                                .map(this::calculateEnergy)
                                .collect(java.util.stream.Collectors.toList());

                return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                                .thenApply(v -> futures.stream()
                                                .map(CompletableFuture::join)
                                                .collect(java.util.stream.Collectors.toList()));
        }

        private CompletableFuture<java.util.List<CalculationResponse>> processProcurementBatch(
                        java.util.List<ProcurementCalculationRequest> requests) {
                if (requests == null || requests.isEmpty()) {
                        return CompletableFuture.completedFuture(java.util.Collections.emptyList());
                }

                java.util.List<CompletableFuture<CalculationResponse>> futures = requests.stream()
                                .map(this::calculateProcurement)
                                .collect(java.util.stream.Collectors.toList());

                return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                                .thenApply(v -> futures.stream()
                                                .map(CompletableFuture::join)
                                                .collect(java.util.stream.Collectors.toList()));
        }
}
