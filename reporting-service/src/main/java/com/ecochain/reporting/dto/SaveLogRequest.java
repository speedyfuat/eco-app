package com.ecochain.reporting.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SaveLogRequest {
    @NotNull
    private BigDecimal totalCo2;
    private String scope;
    private String details;
}
