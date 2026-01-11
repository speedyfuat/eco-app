package com.ecochain.calculation.modules.energy.controller;

import com.ecochain.calculation.common.dto.CalculationResponse;
import com.ecochain.calculation.modules.energy.dto.EnergyCalculationRequest;
import com.ecochain.calculation.modules.energy.service.EnergyService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/v1/calculate/energy")
public class EnergyController {

    private final EnergyService energyService;

    public EnergyController(EnergyService energyService) {
        this.energyService = energyService;
    }

    @PostMapping
    public CompletableFuture<ResponseEntity<CalculationResponse>> calculateEnergy(
            @Valid @RequestBody EnergyCalculationRequest request) {
        return energyService.calculateEnergy(request)
                .thenApply(ResponseEntity::ok);
    }
}
