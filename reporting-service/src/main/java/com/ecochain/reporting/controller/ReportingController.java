package com.ecochain.reporting.controller;

import com.ecochain.reporting.dto.CreateProjectRequest;
import com.ecochain.reporting.dto.ProjectStats;
import com.ecochain.reporting.dto.SaveLogRequest;
import com.ecochain.reporting.entity.CalculationLog;
import com.ecochain.reporting.entity.Project;
import com.ecochain.reporting.service.ReportingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ReportingController {

    private final ReportingService reportingService;

    @PostMapping("/projects")
    public ResponseEntity<Project> createProject(
            @RequestHeader(value = "X-User-Id", required = false, defaultValue = "demo-user") String userId,
            @Valid @RequestBody CreateProjectRequest request) {
        return ResponseEntity.status(201).body(reportingService.createProject(userId, request));
    }

    @PostMapping("/projects/{id}/logs")
    public ResponseEntity<CalculationLog> saveLog(@PathVariable Long id, @Valid @RequestBody SaveLogRequest request) {
        return ResponseEntity.ok(reportingService.saveLog(id, request));
    }

    @GetMapping("/projects/{id}/stats")
    public ResponseEntity<ProjectStats> getStats(@PathVariable Long id) {
        return ResponseEntity.ok(reportingService.getProjectStats(id));
    }

    @GetMapping("/reports/export")
    public ResponseEntity<byte[]> exportReports(
            @RequestHeader(value = "X-User-Id", required = false, defaultValue = "demo-user") String userId) {
        byte[] csvBytes = reportingService.exportReports(userId);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=reports.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csvBytes);
    }
}
