package com.ecochain.calculation.dto;

import java.math.BigDecimal;

public class LogisticsCalculationRequest {

    private BigDecimal weight;
    private BigDecimal distance;
    private String transport_mode;
    private String vehicle_type;

    public LogisticsCalculationRequest() {
    }

    public LogisticsCalculationRequest(BigDecimal weight, BigDecimal distance, 
                                      String transport_mode, String vehicle_type) {
        this.weight = weight;
        this.distance = distance;
        this.transport_mode = transport_mode;
        this.vehicle_type = vehicle_type;
    }

    public BigDecimal getWeight() {
        return weight;
    }

    public void setWeight(BigDecimal weight) {
        this.weight = weight;
    }

    public BigDecimal getDistance() {
        return distance;
    }

    public void setDistance(BigDecimal distance) {
        this.distance = distance;
    }

    public String getTransport_mode() {
        return transport_mode;
    }

    public void setTransport_mode(String transport_mode) {
        this.transport_mode = transport_mode;
    }

    public String getVehicle_type() {
        return vehicle_type;
    }

    public void setVehicle_type(String vehicle_type) {
        this.vehicle_type = vehicle_type;
    }
}
