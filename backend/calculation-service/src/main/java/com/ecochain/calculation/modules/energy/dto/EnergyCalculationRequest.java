package com.ecochain.calculation.modules.energy.dto;

import java.math.BigDecimal;

public class EnergyCalculationRequest {

    private BigDecimal consumption_kwh;
    private String energy_source;
    private String region;

    public EnergyCalculationRequest() {
    }

    public EnergyCalculationRequest(BigDecimal consumption_kwh, String energy_source, String region) {
        this.consumption_kwh = consumption_kwh;
        this.energy_source = energy_source;
        this.region = region;
    }

    public BigDecimal getConsumption_kwh() {
        return consumption_kwh;
    }

    public void setConsumption_kwh(BigDecimal consumption_kwh) {
        this.consumption_kwh = consumption_kwh;
    }

    public String getEnergy_source() {
        return energy_source;
    }

    public void setEnergy_source(String energy_source) {
        this.energy_source = energy_source;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }
}
