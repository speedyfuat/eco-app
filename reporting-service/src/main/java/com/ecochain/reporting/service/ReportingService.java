package com.ecochain.reporting.service;

import com.ecochain.reporting.dto.CreateProjectRequest;
import com.ecochain.reporting.dto.ProjectStats;
import com.ecochain.reporting.dto.SaveLogRequest;
import com.ecochain.reporting.entity.CalculationLog;
import com.ecochain.reporting.entity.Project;
import com.ecochain.reporting.repository.CalculationLogRepository;
import com.ecochain.reporting.repository.ProjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReportingService {

    private final ProjectRepository projectRepository;
    private final CalculationLogRepository logRepository;

    @Transactional
    public Project createProject(String ownerId, CreateProjectRequest request) {
        Project project = Project.builder()
                .name(request.getName())
                .description(request.getDescription())
                .ownerId(ownerId)
                .build();
        return projectRepository.save(project);
    }

    @Transactional
    public CalculationLog saveLog(Long projectId, SaveLogRequest request) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("Project not found"));

        CalculationLog log = CalculationLog.builder()
                .project(project)
                .totalCo2(request.getTotalCo2())
                .scope(request.getScope())
                .details(request.getDetails())
                .build();
        return logRepository.save(log);
    }

    public ProjectStats getProjectStats(Long projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("Project not found"));

        List<CalculationLog> logs = logRepository.findByProjectId(projectId);

        BigDecimal total = logs.stream()
                .map(CalculationLog::getTotalCo2)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, BigDecimal> byScope = logs.stream()
                .collect(Collectors.groupingBy(
                        log -> log.getScope() != null ? log.getScope() : "UNKNOWN",
                        Collectors.reducing(BigDecimal.ZERO, CalculationLog::getTotalCo2, BigDecimal::add)));

        return ProjectStats.builder()
                .projectId(project.getId())
                .projectName(project.getName())
                .totalEmissions(total)
                .emissionsByScope(byScope)
                .totalLogs(logs.size())
                .build();
    }

    public byte[] exportReports(String ownerId) {
        List<Project> projects = projectRepository.findByOwnerId(ownerId);
        StringWriter sw = new StringWriter();
        PrintWriter writer = new PrintWriter(sw);

        writer.println("Project ID,Project Name,Total Emissions (kgCO2e),Log Count,Created At");

        for (Project p : projects) {
            ProjectStats stats = getProjectStats(p.getId()); // Inefficient N+1 but acceptable for prototype alignment
            writer.printf("%d,%s,%.4f,%d,%s%n",
                    p.getId(),
                    p.getName().replace(",", " "),
                    stats.getTotalEmissions(),
                    stats.getTotalLogs(),
                    p.getCreatedAt());
        }

        return sw.toString().getBytes();
    }
}
