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
import java.util.Map;
import java.util.stream.Collectors;
import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.io.ByteArrayOutputStream;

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

        public List<Project> getProjects(String ownerId) {
                return projectRepository.findByOwnerId(ownerId);
        }

        public Project getProject(Long id) {
                return projectRepository.findById(id)
                                .orElseThrow(() -> new RuntimeException("Project not found: " + id));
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
                                                Collectors.reducing(BigDecimal.ZERO, CalculationLog::getTotalCo2,
                                                                BigDecimal::add)));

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
                        ProjectStats stats = getProjectStats(p.getId()); // Inefficient N+1 but acceptable for prototype
                                                                         // alignment
                        writer.printf("%d,%s,%.4f,%d,%s%n",
                                        p.getId(),
                                        p.getName().replace(",", " "),
                                        stats.getTotalEmissions(),
                                        stats.getTotalLogs(),
                                        p.getCreatedAt());
                }

                return sw.toString().getBytes();
        }

        public byte[] exportReportsPdf(String ownerId) {
                List<Project> projects = projectRepository.findByOwnerId(ownerId);
                ByteArrayOutputStream out = new ByteArrayOutputStream();

                try {
                        Document document = new Document();
                        PdfWriter.getInstance(document, out);
                        document.open();

                        // Title
                        Font fontTitle = new Font(Font.HELVETICA, 18, Font.BOLD);
                        Paragraph title = new Paragraph("EcoChain Carbon Report", fontTitle);
                        title.setAlignment(Paragraph.ALIGN_CENTER);
                        document.add(title);
                        document.add(new Paragraph(" ")); // Spacer

                        // Table
                        PdfPTable table = new PdfPTable(5);
                        table.setWidthPercentage(100);
                        table.setWidths(new float[] { 1, 3, 2, 1, 2 });
                        table.setSpacingBefore(10);

                        // Headers
                        String[] headers = { "ID", "Project Name", "Total CO2e", "Logs", "Date" };
                        Font headerFont = new Font(Font.HELVETICA, 12, Font.BOLD, Color.WHITE);

                        for (String header : headers) {
                                PdfPCell cell = new PdfPCell(new Phrase(header, headerFont));
                                cell.setBackgroundColor(Color.DARK_GRAY);
                                cell.setPadding(5);
                                cell.setHorizontalAlignment(Paragraph.ALIGN_CENTER);
                                table.addCell(cell);
                        }

                        // content
                        Font contentFont = new Font(Font.HELVETICA, 10);

                        for (Project p : projects) {
                                ProjectStats stats = getProjectStats(p.getId());

                                table.addCell(new Phrase(String.valueOf(p.getId()), contentFont));
                                table.addCell(new Phrase(p.getName(), contentFont));
                                table.addCell(new Phrase(stats.getTotalEmissions().toPlainString(), contentFont));
                                table.addCell(new Phrase(String.valueOf(stats.getTotalLogs()), contentFont));
                                table.addCell(new Phrase(p.getCreatedAt().toString().substring(0, 10), contentFont));
                        }

                        document.add(table);
                        document.close();

                } catch (Exception e) {
                        throw new RuntimeException("Error generating PDF report", e);
                }

                return out.toByteArray();
        }
}
