package com.ecochain.calculation.modules.logistics.controller;

import com.ecochain.calculation.common.dto.CalculationResponse;
import com.ecochain.calculation.modules.logistics.dto.LogisticsCalculationRequest;
import com.ecochain.calculation.modules.logistics.service.LogisticsService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/v1/calculate/logistics")
public class LogisticsController {

    private final LogisticsService logisticsService;

    public LogisticsController(LogisticsService logisticsService) {
        this.logisticsService = logisticsService;
    }

    @PostMapping
    public CompletableFuture<ResponseEntity<CalculationResponse>> calculateLogistics(
            @Valid @RequestBody LogisticsCalculationRequest request) {
        return logisticsService.calculateLogistics(request)
                .thenApply(ResponseEntity::ok);
    }
}
