package com.ecochain.calculation.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

public class CalculationResponse {

    private BigDecimal total_co2e_kg;
    private String calculation_method;
    private String factor_source;
    private Double uncertainty_percentage;
    private String factor_reference_id;
    private String formula_used;
    private LocalDateTime calculated_at;
    private Map<String, Object> audit_trail;

    public CalculationResponse() {
        this.calculated_at = LocalDateTime.now();
    }

    public CalculationResponse(BigDecimal total_co2e_kg, String calculation_method, 
                              String factor_source, Double uncertainty_percentage,
                              String factor_reference_id, String formula_used,
                              Map<String, Object> audit_trail) {
        this.total_co2e_kg = total_co2e_kg;
        this.calculation_method = calculation_method;
        this.factor_source = factor_source;
        this.uncertainty_percentage = uncertainty_percentage;
        this.factor_reference_id = factor_reference_id;
        this.formula_used = formula_used;
        this.audit_trail = audit_trail;
        this.calculated_at = LocalDateTime.now();
    }

    public BigDecimal getTotal_co2e_kg() {
        return total_co2e_kg;
    }

    public void setTotal_co2e_kg(BigDecimal total_co2e_kg) {
        this.total_co2e_kg = total_co2e_kg;
    }

    public String getCalculation_method() {
        return calculation_method;
    }

    public void setCalculation_method(String calculation_method) {
        this.calculation_method = calculation_method;
    }

    public String getFactor_source() {
        return factor_source;
    }

    public void setFactor_source(String factor_source) {
        this.factor_source = factor_source;
    }

    public Double getUncertainty_percentage() {
        return uncertainty_percentage;
    }

    public void setUncertainty_percentage(Double uncertainty_percentage) {
        this.uncertainty_percentage = uncertainty_percentage;
    }

    public String getFactor_reference_id() {
        return factor_reference_id;
    }

    public void setFactor_reference_id(String factor_reference_id) {
        this.factor_reference_id = factor_reference_id;
    }

    public String getFormula_used() {
        return formula_used;
    }

    public void setFormula_used(String formula_used) {
        this.formula_used = formula_used;
    }

    public LocalDateTime getCalculated_at() {
        return calculated_at;
    }

    public void setCalculated_at(LocalDateTime calculated_at) {
        this.calculated_at = calculated_at;
    }

    public Map<String, Object> getAudit_trail() {
        return audit_trail;
    }

    public void setAudit_trail(Map<String, Object> audit_trail) {
        this.audit_trail = audit_trail;
    }
}
