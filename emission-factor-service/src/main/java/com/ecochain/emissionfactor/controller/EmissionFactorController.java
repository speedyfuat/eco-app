package com.ecochain.emissionfactor.controller;

import com.ecochain.emissionfactor.dto.CreateEmissionFactorRequest;
import com.ecochain.emissionfactor.dto.EmissionFactorDTO;
import com.ecochain.emissionfactor.service.EmissionFactorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/factors")
@RequiredArgsConstructor
public class EmissionFactorController {

    private final EmissionFactorService service;

    @GetMapping
    public ResponseEntity<List<EmissionFactorDTO>> searchFactors(
            @RequestParam(required = false) String region,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String source) {
        return ResponseEntity.ok(service.searchFactors(region, year, category, source));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EmissionFactorDTO> getFactor(@PathVariable String id) {
        return ResponseEntity.ok(service.getFactorById(id));
    }

    @PostMapping
    public ResponseEntity<EmissionFactorDTO> createFactor(@Valid @RequestBody CreateEmissionFactorRequest request) {
        return ResponseEntity.status(201).body(service.createFactor(request));
    }
}
