package com.ecochain.calculation.modules.logistics.service;

import com.ecochain.calculation.common.client.EmissionFactorClient;
import com.ecochain.calculation.common.dto.CalculationResponse;
import com.ecochain.calculation.modules.logistics.dto.LogisticsCalculationRequest;
import com.ecochain.calculation.common.strategy.TransportCalculationStrategy;
import com.ecochain.calculation.common.strategy.impl.AirTransportStrategy;
import com.ecochain.calculation.common.strategy.impl.RailTransportStrategy;
import com.ecochain.calculation.common.strategy.impl.RoadTransportStrategy;
import com.ecochain.calculation.common.strategy.impl.SeaTransportStrategy;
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
public class LogisticsService {

    private static final Logger logger = LoggerFactory.getLogger(LogisticsService.class);

    private final EmissionFactorClient emissionFactorClient;
    private final Map<String, TransportCalculationStrategy> transportStrategies;

    public LogisticsService(EmissionFactorClient emissionFactorClient) {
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
        // Null safety checks for all fields
        String transportMode = request.getTransport_mode();
        String vehicleType = request.getVehicle_type();
        BigDecimal weight = request.getWeight();
        BigDecimal distance = request.getDistance();
        
        if (transportMode == null || transportMode.isBlank()) {
            transportMode = "ROAD";
            logger.info("transport_mode not provided, using default: ROAD");
        }
        if (vehicleType == null || vehicleType.isBlank()) {
            vehicleType = "TRUCK";
            logger.info("vehicle_type not provided, using default: TRUCK");
        }
        if (weight == null) {
            weight = BigDecimal.valueOf(1000);
            logger.info("weight not provided, using default: 1000");
        }
        if (distance == null) {
            distance = BigDecimal.valueOf(100);
            logger.info("distance not provided, using default: 100");
        }
        
        // Set validated values back to request for strategy use
        request.setWeight(weight);
        request.setDistance(distance);
        request.setTransport_mode(transportMode);
        request.setVehicle_type(vehicleType);
        
        TransportCalculationStrategy strategy = transportStrategies.get(transportMode.toUpperCase());

        if (strategy == null) {
            throw new IllegalArgumentException("Unsupported transport mode: " + transportMode);
        }

        EmissionFactor factor = emissionFactorClient.fetchLogisticsFactor(
                transportMode.toUpperCase(),
                vehicleType.toUpperCase());

        return CompletableFuture.completedFuture(strategy.calculate(request, factor));
    }

    public CompletableFuture<CalculationResponse> calculateLogisticsFallback(LogisticsCalculationRequest request,
            Throwable throwable) {
        logger.warn("Emission Factor Service unavailable for logistics calculation, using fallback values. Error: {}",
                throwable.getMessage());

        // Null safety for all fields in fallback
        String transportMode = request.getTransport_mode() != null ? request.getTransport_mode().toUpperCase() : "ROAD";
        String vehicleType = request.getVehicle_type() != null ? request.getVehicle_type().toUpperCase() : "TRUCK";
        BigDecimal weight = request.getWeight() != null ? request.getWeight() : BigDecimal.valueOf(1000);
        BigDecimal distance = request.getDistance() != null ? request.getDistance() : BigDecimal.valueOf(100);

        // Set validated values back to request
        request.setWeight(weight);
        request.setDistance(distance);
        request.setTransport_mode(transportMode);
        request.setVehicle_type(vehicleType);

        EmissionFactor fallbackFactor = new EmissionFactor(
                "FALLBACK-" + transportMode,
                new BigDecimal("0.1500"),
                "kgCO2e/tkm",
                "FALLBACK_SOURCE",
                50.0,
                "IPCC 2006 Guidelines",
                2023,
                "GLOBAL");

        TransportCalculationStrategy strategy = transportStrategies.get(transportMode);

        if (strategy == null)
            strategy = new RoadTransportStrategy();

        CalculationResponse response = strategy.calculate(request, fallbackFactor);

        Map<String, Object> existingAuditTrail = response.getAudit_trail();
        existingAuditTrail.put("fallback", true);
        existingAuditTrail.put("transport_mode", transportMode);
        existingAuditTrail.put("vehicle_type", vehicleType);
        existingAuditTrail.put("error", throwable.getMessage());
        existingAuditTrail.put("warning", "Fallback emission factor used - data may not be accurate");

        return CompletableFuture.completedFuture(response);
    }
}
