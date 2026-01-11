package com.ecochain.calculation.common.client;

import com.ecochain.calculation.model.EmissionFactor;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "emission-factor-service", url = "${emission-factor-service.url:http://localhost:8081}")
public interface EmissionFactorClient {

    @GetMapping("/api/v1/factors/logistics")
    EmissionFactor fetchLogisticsFactor(
            @RequestParam("transport_mode") String transport_mode,
            @RequestParam("vehicle_type") String vehicle_type);

    @GetMapping("/api/v1/factors/energy")
    EmissionFactor fetchEnergyFactor(
            @RequestParam("energy_source") String energy_source,
            @RequestParam("region") String region);

    @GetMapping("/api/v1/factors/procurement")
    EmissionFactor fetchProcurementFactor(
            @RequestParam("category") String category,
            @RequestParam("currency") String currency);
}
