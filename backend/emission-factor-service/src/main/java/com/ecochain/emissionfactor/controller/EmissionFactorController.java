package com.ecochain.emissionfactor.controller;

import com.ecochain.emissionfactor.document.EmissionFactor;
import com.ecochain.emissionfactor.document.EmissionFactorHistory;
import com.ecochain.emissionfactor.dto.CreateEmissionFactorRequest;
import com.ecochain.emissionfactor.dto.DeprecateRequest;
import com.ecochain.emissionfactor.dto.EmissionFactorDTO;
import com.ecochain.emissionfactor.dto.ImportResult;
import com.ecochain.emissionfactor.dto.UpdateEmissionFactorRequest;
import com.ecochain.emissionfactor.dto.VersionHistoryDTO;
import com.ecochain.emissionfactor.service.CsvImportService;
import com.ecochain.emissionfactor.service.EmissionFactorService;
import com.ecochain.emissionfactor.service.EmissionFactorVersionService;
import com.ecochain.emissionfactor.service.ExcelImportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/factors")
@RequiredArgsConstructor
public class EmissionFactorController {

    private final EmissionFactorService service;
    private final CsvImportService csvImportService;
    private final ExcelImportService excelImportService;
    private final EmissionFactorVersionService versionService;

    @GetMapping
    public ResponseEntity<List<EmissionFactorDTO>> searchFactors(
            @RequestParam(value = "region", required = false) String region,
            @RequestParam(value = "year", required = false) Integer year,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "source", required = false) String source) {
        return ResponseEntity.ok(service.searchFactors(region, year, category, source));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EmissionFactorDTO> getFactor(@PathVariable("id") String id) {
        return ResponseEntity.ok(service.getFactorById(id));
    }

    @PostMapping
    public ResponseEntity<EmissionFactorDTO> createFactor(@Valid @RequestBody CreateEmissionFactorRequest request) {
        return ResponseEntity.status(201).body(service.createFactor(request));
    }

    /**
     * Update an existing emission factor. 
     * This creates a new version and records in history.
     */
    @PutMapping("/{id}")
    public ResponseEntity<EmissionFactorDTO> updateFactor(
            @PathVariable("id") String id,
            @RequestBody UpdateEmissionFactorRequest request,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        
        log.info("Updating factor {} by user {}", id, userId);
        
        EmissionFactorDTO updated = service.updateFactor(id, request, userId);
        return ResponseEntity.ok(updated);
    }

    /**
     * Import emission factors from a CSV file.
     * 
     * Expected CSV columns: factorName, categoryCode, factorValue, unitNumerator, unitDenominator
     * Optional: categoryName, subCategory, sector, dataSource, region, validFrom, validTo, methodology
     */
    @PostMapping(value = "/import/csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImportResult> importFromCsv(@RequestParam("file") MultipartFile file) {
        log.info("Received CSV import request: {}", file.getOriginalFilename());
        
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(
                    ImportResult.builder()
                            .fileName(file.getOriginalFilename())
                            .fileType("CSV")
                            .totalRows(0)
                            .build()
            );
        }
        
        ImportResult result = csvImportService.importFromCsv(file);
        
        if (result.hasErrors() && result.getSuccessCount() == 0) {
            return ResponseEntity.badRequest().body(result);
        }
        
        return ResponseEntity.ok(result);
    }

    /**
     * Import emission factors from an Excel file (.xlsx).
     * 
     * Processes all sheets unless a specific sheet name is provided.
     * Expected columns same as CSV import.
     */
    @PostMapping(value = "/import/excel", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImportResult> importFromExcel(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "sheetName", required = false) String sheetName) {
        
        log.info("Received Excel import request: {}, sheet: {}", 
                file.getOriginalFilename(), sheetName != null ? sheetName : "all");
        
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(
                    ImportResult.builder()
                            .fileName(file.getOriginalFilename())
                            .fileType("EXCEL")
                            .totalRows(0)
                            .build()
            );
        }
        
        ImportResult result = excelImportService.importFromExcel(file, sheetName);
        
        if (result.hasErrors() && result.getSuccessCount() == 0) {
            return ResponseEntity.badRequest().body(result);
        }
        
        return ResponseEntity.ok(result);
    }

    // ==================== VERSION MANAGEMENT ENDPOINTS ====================

    /**
     * Get the version history of an emission factor.
     */
    @GetMapping("/{id}/history")
    public ResponseEntity<List<VersionHistoryDTO>> getHistory(@PathVariable("id") String id) {
        log.info("Fetching version history for factor: {}", id);
        
        List<VersionHistoryDTO> history = versionService.getHistory(id).stream()
                .map(this::toHistoryDTO)
                .toList();
        
        return ResponseEntity.ok(history);
    }

    /**
     * Get a specific version snapshot.
     */
    @GetMapping("/{id}/version/{version}")
    public ResponseEntity<EmissionFactorDTO> getVersion(
            @PathVariable("id") String id,
            @PathVariable("version") Integer version) {
        
        return versionService.getVersion(id, version)
                .map(f -> ResponseEntity.ok(toDTO(f)))
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Deprecate an emission factor.
     */
    @PostMapping("/{id}/deprecate")
    public ResponseEntity<EmissionFactorDTO> deprecate(
            @PathVariable("id") String id,
            @RequestBody DeprecateRequest request,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        
        log.info("Deprecating factor {} by user {}", id, userId);
        
        EmissionFactor deprecated = versionService.deprecate(
                id, 
                request.getReplacementFactorId(), 
                userId, 
                request.getReason()
        );
        
        return ResponseEntity.ok(toDTO(deprecated));
    }

    /**
     * Rollback to a previous version.
     */
    @PostMapping("/{id}/rollback/{version}")
    public ResponseEntity<EmissionFactorDTO> rollback(
            @PathVariable("id") String id,
            @PathVariable("version") Integer version,
            @RequestParam(value = "reason", required = false) String reason,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        
        log.info("Rolling back factor {} to version {} by user {}", id, version, userId);
        
        EmissionFactor restored = versionService.rollbackToVersion(id, version, userId, reason);
        return ResponseEntity.ok(toDTO(restored));
    }

    /**
     * Compare two versions of an emission factor.
     */
    @GetMapping("/{id}/compare")
    public ResponseEntity<Map<String, Object>> compareVersions(
            @PathVariable("id") String id,
            @RequestParam("v1") Integer version1,
            @RequestParam("v2") Integer version2) {
        
        String comparison = versionService.compareVersions(id, version1, version2);
        
        return ResponseEntity.ok(Map.of(
                "factorId", id,
                "version1", version1,
                "version2", version2,
                "changes", comparison
        ));
    }

    // ==================== HELPER METHODS ====================

    private VersionHistoryDTO toHistoryDTO(EmissionFactorHistory history) {
        EmissionFactor snapshot = history.getSnapshot();
        
        return VersionHistoryDTO.builder()
                .id(history.getId())
                .factorId(history.getFactorId())
                .version(history.getVersion())
                .changeType(history.getChangeType().name())
                .changedAt(history.getChangedAt())
                .changedBy(history.getChangedBy())
                .changeReason(history.getChangeReason())
                .changeSummary(history.getChangeSummary())
                .factorName(snapshot != null ? snapshot.getFactorName() : null)
                .factorValue(snapshot != null ? snapshot.getFactorValue() : null)
                .categoryCode(snapshot != null ? snapshot.getCategoryCode() : null)
                .region(snapshot != null ? snapshot.getRegion() : null)
                .build();
    }

    private EmissionFactorDTO toDTO(EmissionFactor factor) {
        return EmissionFactorDTO.builder()
                .id(factor.getId())
                .factorName(factor.getFactorName())
                .categoryCode(factor.getCategoryCode())
                .categoryName(factor.getCategoryName())
                .subCategory(factor.getSubCategory())
                .dataSource(factor.getDataSource() != null ? factor.getDataSource().name() : null)
                .sourceUrl(factor.getSourceUrl())
                .factorValue(factor.getFactorValue())
                .unitNumerator(factor.getUnitNumerator())
                .unitDenominator(factor.getUnitDenominator())
                .displayUnit(factor.getDisplayUnit())
                .region(factor.getRegion())
                .validFrom(factor.getValidFrom())
                .validTo(factor.getValidTo())
                .methodology(factor.getMethodology())
                .build();
    }
}
