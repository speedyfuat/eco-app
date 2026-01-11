package com.ecochain.calculation.model;

import java.math.BigDecimal;

public class EmissionFactor {

    private String factor_id;
    private BigDecimal coefficient;
    private String unit;
    private String source;
    private Double uncertainty;
    private String methodology;
    private Integer year;
    private String region;

    public EmissionFactor() {
    }

    public EmissionFactor(String factor_id, BigDecimal coefficient, String unit, String source, 
                         Double uncertainty, String methodology, Integer year, String region) {
        this.factor_id = factor_id;
        this.coefficient = coefficient;
        this.unit = unit;
        this.source = source;
        this.uncertainty = uncertainty;
        this.methodology = methodology;
        this.year = year;
        this.region = region;
    }

    public String getFactor_id() {
        return factor_id;
    }

    public void setFactor_id(String factor_id) {
        this.factor_id = factor_id;
    }

    public BigDecimal getCoefficient() {
        return coefficient;
    }

    public void setCoefficient(BigDecimal coefficient) {
        this.coefficient = coefficient;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public Double getUncertainty() {
        return uncertainty;
    }

    public void setUncertainty(Double uncertainty) {
        this.uncertainty = uncertainty;
    }

    public String getMethodology() {
        return methodology;
    }

    public void setMethodology(String methodology) {
        this.methodology = methodology;
    }

    public Integer getYear() {
        return year;
    }

    public void setYear(Integer year) {
        this.year = year;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }
}
