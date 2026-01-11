package com.ecochain.emissionfactor.controller;

import com.ecochain.emissionfactor.etl.EmissionFactorETL;
import com.ecochain.emissionfactor.etl.SyncResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Controller for managing emission factor synchronization with external sources.
 */
@Slf4j
@RestController
@RequestMapping("/api/factors/sync")
@RequiredArgsConstructor
public class SyncController {

    private final EmissionFactorETL etlService;

    /**
     * Trigger a manual sync from all external sources (EPA, DEFRA, IPCC).
     */
    @PostMapping("/all")
    public ResponseEntity<SyncResult> syncAll() {
        log.info("Manual sync triggered for all sources");
        SyncResult result = etlService.syncFromExternalSources();
        return ResponseEntity.ok(result);
    }

    /**
     * Sync from EPA only.
     */
    @PostMapping("/epa")
    public ResponseEntity<Map<String, Object>> syncEpa() {
        log.info("Manual sync triggered for EPA");
        int count = etlService.syncFromEpa();
        return ResponseEntity.ok(Map.of(
                "source", "EPA",
                "factorsSynced", count
        ));
    }

    /**
     * Sync from DEFRA only.
     */
    @PostMapping("/defra")
    public ResponseEntity<Map<String, Object>> syncDefra() {
        log.info("Manual sync triggered for DEFRA");
        int count = etlService.syncFromDefra();
        return ResponseEntity.ok(Map.of(
                "source", "DEFRA",
                "factorsSynced", count
        ));
    }

    /**
     * Sync from IPCC only.
     */
    @PostMapping("/ipcc")
    public ResponseEntity<Map<String, Object>> syncIpcc() {
        log.info("Manual sync triggered for IPCC");
        int count = etlService.syncFromIpcc();
        return ResponseEntity.ok(Map.of(
                "source", "IPCC",
                "factorsSynced", count
        ));
    }

    /**
     * Load default emission factors (resets to built-in factors).
     */
    @PostMapping("/defaults")
    public ResponseEntity<Map<String, String>> loadDefaults() {
        log.info("Loading default emission factors");
        etlService.loadDefaultEmissionFactors();
        return ResponseEntity.ok(Map.of(
                "status", "success",
                "message", "Default emission factors loaded"
        ));
    }
}
