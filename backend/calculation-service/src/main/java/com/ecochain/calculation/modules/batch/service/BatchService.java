package com.ecochain.calculation.modules.batch.service;

import com.ecochain.calculation.common.dto.CalculationResponse;
import com.ecochain.calculation.modules.batch.dto.BatchCalculationRequest;
import com.ecochain.calculation.modules.batch.dto.BatchCalculationResponse;
import com.ecochain.calculation.modules.energy.dto.EnergyCalculationRequest;
import com.ecochain.calculation.modules.energy.service.EnergyService;
import com.ecochain.calculation.modules.logistics.dto.LogisticsCalculationRequest;
import com.ecochain.calculation.modules.logistics.service.LogisticsService;
import com.ecochain.calculation.modules.procurement.dto.ProcurementCalculationRequest;
import com.ecochain.calculation.modules.procurement.service.ProcurementService;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Service
public class BatchService {

    private final LogisticsService logisticsService;
    private final EnergyService energyService;
    private final ProcurementService procurementService;

    public BatchService(LogisticsService logisticsService,
            EnergyService energyService,
            ProcurementService procurementService) {
        this.logisticsService = logisticsService;
        this.energyService = energyService;
        this.procurementService = procurementService;
    }

    public CompletableFuture<BatchCalculationResponse> calculateBatch(BatchCalculationRequest request) {
        CompletableFuture<List<CalculationResponse>> logisticsFuture = processLogisticsBatch(request.getLogistics());
        CompletableFuture<List<CalculationResponse>> energyFuture = processEnergyBatch(request.getEnergy());
        CompletableFuture<List<CalculationResponse>> procurementFuture = processProcurementBatch(
                request.getProcurement());

        return CompletableFuture.allOf(logisticsFuture, energyFuture, procurementFuture)
                .thenApply(v -> new BatchCalculationResponse(
                        logisticsFuture.join(),
                        energyFuture.join(),
                        procurementFuture.join()));
    }

    private CompletableFuture<List<CalculationResponse>> processLogisticsBatch(
            List<LogisticsCalculationRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            return CompletableFuture.completedFuture(Collections.emptyList());
        }

        List<CompletableFuture<CalculationResponse>> futures = requests.stream()
                .map(logisticsService::calculateLogistics)
                .collect(Collectors.toList());

        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                .thenApply(v -> futures.stream()
                        .map(CompletableFuture::join)
                        .collect(Collectors.toList()));
    }

    private CompletableFuture<List<CalculationResponse>> processEnergyBatch(List<EnergyCalculationRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            return CompletableFuture.completedFuture(Collections.emptyList());
        }

        List<CompletableFuture<CalculationResponse>> futures = requests.stream()
                .map(energyService::calculateEnergy)
                .collect(Collectors.toList());

        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                .thenApply(v -> futures.stream()
                        .map(CompletableFuture::join)
                        .collect(Collectors.toList()));
    }

    private CompletableFuture<List<CalculationResponse>> processProcurementBatch(
            List<ProcurementCalculationRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            return CompletableFuture.completedFuture(Collections.emptyList());
        }

        List<CompletableFuture<CalculationResponse>> futures = requests.stream()
                .map(procurementService::calculateProcurement)
                .collect(Collectors.toList());

        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                .thenApply(v -> futures.stream()
                        .map(CompletableFuture::join)
                        .collect(Collectors.toList()));
    }
}
