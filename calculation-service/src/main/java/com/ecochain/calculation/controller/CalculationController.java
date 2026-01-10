package com.ecochain.calculation.controller;

import com.ecochain.calculation.dto.CalculationResponse;
import com.ecochain.calculation.dto.EnergyCalculationRequest;
import com.ecochain.calculation.dto.LogisticsCalculationRequest;
import com.ecochain.calculation.dto.ProcurementCalculationRequest;
import com.ecochain.calculation.service.LogisticsCalculationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/v1/calculate")
public class CalculationController {

    private final LogisticsCalculationService logisticsCalculationService;

    public CalculationController(LogisticsCalculationService logisticsCalculationService) {
        this.logisticsCalculationService = logisticsCalculationService;
    }

    @PostMapping("/logistics")
    public CompletableFuture<ResponseEntity<CalculationResponse>> calculateLogistics(
            @Valid @RequestBody LogisticsCalculationRequest request) {
        return logisticsCalculationService.calculateLogistics(request)
                .thenApply(ResponseEntity::ok);
    }

    @PostMapping("/energy")
    public CompletableFuture<ResponseEntity<CalculationResponse>> calculateEnergy(
            @Valid @RequestBody EnergyCalculationRequest request) {
        return logisticsCalculationService.calculateEnergy(request)
                .thenApply(ResponseEntity::ok);
    }

    @PostMapping("/procurement")
    public CompletableFuture<ResponseEntity<CalculationResponse>> calculateProcurement(
            @Valid @RequestBody ProcurementCalculationRequest request) {
        return logisticsCalculationService.calculateProcurement(request)
                .thenApply(ResponseEntity::ok);
    }

    @PostMapping("/batch")
    public CompletableFuture<ResponseEntity<com.ecochain.calculation.dto.BatchCalculationResponse>> calculateBatch(
            @Valid @RequestBody com.ecochain.calculation.dto.BatchCalculationRequest request) {
        return logisticsCalculationService.calculateBatch(request)
                .thenApply(ResponseEntity::ok);
    }

    @PostMapping("/spend")
    public CompletableFuture<ResponseEntity<CalculationResponse>> calculateSpend(
            @Valid @RequestBody ProcurementCalculationRequest request) {
        return logisticsCalculationService.calculateProcurement(request)
                .thenApply(ResponseEntity::ok);
    }
}
