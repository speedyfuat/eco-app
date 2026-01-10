package com.ecochain.reporting.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectStats {
    private Long projectId;
    private String projectName;
    private BigDecimal totalEmissions;
    private Map<String, BigDecimal> emissionsByScope;
    private int totalLogs;
}
