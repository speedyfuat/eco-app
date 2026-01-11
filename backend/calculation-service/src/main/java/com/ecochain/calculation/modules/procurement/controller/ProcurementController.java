package com.ecochain.calculation.modules.procurement.controller;

import com.ecochain.calculation.common.dto.CalculationResponse;
import com.ecochain.calculation.modules.procurement.dto.ProcurementCalculationRequest;
import com.ecochain.calculation.modules.procurement.service.ProcurementService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/v1/calculate")
public class ProcurementController {

    private final ProcurementService procurementService;

    public ProcurementController(ProcurementService procurementService) {
        this.procurementService = procurementService;
    }

    @PostMapping("/procurement")
    public CompletableFuture<ResponseEntity<CalculationResponse>> calculateProcurement(
            @Valid @RequestBody ProcurementCalculationRequest request) {
        return procurementService.calculateProcurement(request)
                .thenApply(ResponseEntity::ok);
    }

    @PostMapping("/spend")
    public CompletableFuture<ResponseEntity<CalculationResponse>> calculateSpend(
            @Valid @RequestBody ProcurementCalculationRequest request) {
        return procurementService.calculateProcurement(request)
                .thenApply(ResponseEntity::ok);
    }
}
