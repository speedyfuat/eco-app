package com.ecochain.emissionfactor.etl;

import com.ecochain.emissionfactor.document.EmissionFactor;
import com.ecochain.emissionfactor.document.EmissionFactor.DataSource;
import com.ecochain.emissionfactor.repository.EmissionFactorRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Simple ETL service for loading emission factors into MongoDB.
 * Uses scheduled tasks instead of Spring Batch for simplicity.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmissionFactorETL {

    private final EmissionFactorRepository emissionFactorRepository;

    @Value("${app.emission-factor.etl.enabled:true}")
    private boolean etlEnabled;

    /**
     * Scheduled ETL execution - runs at 2 AM daily
     */
    @Scheduled(cron = "${app.emission-factor.etl.cron:0 0 2 * * ?}")
    public void runScheduledETL() {
        if (!etlEnabled) {
            log.info("ETL is disabled, skipping scheduled execution");
            return;
        }
        log.info("Starting scheduled ETL job execution");
        loadDefaultEmissionFactors();
        log.info("Scheduled ETL job execution completed");
    }

    /**
     * Load default emission factors if database is empty
     */
    public void loadDefaultEmissionFactors() {
        long existingCount = emissionFactorRepository.count();
        if (existingCount > 0) {
            log.info("Database already contains {} emission factors, skipping default load", existingCount);
            return;
        }

        log.info("Loading default emission factors into database");

        List<EmissionFactor> defaultFactors = createDefaultEmissionFactors();
        emissionFactorRepository.saveAll(defaultFactors);

        log.info("Successfully loaded {} default emission factors", defaultFactors.size());
    }

    private List<EmissionFactor> createDefaultEmissionFactors() {
        LocalDateTime now = LocalDateTime.now();

        return List.of(
                // Electricity Factors
                EmissionFactor.builder()
                        .id(UUID.randomUUID().toString())
                        .factorName("Grid Electricity - Turkey")
                        .categoryCode("ELECTRICITY")
                        .categoryName("Electricity")
                        .subCategory("Grid")
                        .sector("Energy")
                        .dataSource(DataSource.IPCC)
                        .sourceId("IPCC-ELEC-TR-2021")
                        .sourceUrl("https://www.ipcc.ch")
                        .factorValue(0.478)
                        .unitNumerator("kg_CO2e")
                        .unitDenominator("kWh")
                        .displayUnit("kgCO2e/kWh")
                        .validFrom(LocalDate.of(2021, 1, 1))
                        .validTo(LocalDate.of(2025, 12, 31))
                        .region("TR")
                        .countries(List.of("TR"))
                        .methodology("IPCC Guidelines 2021")
                        .isActive(true)
                        .isDeprecated(false)
                        .createdAt(now)
                        .updatedAt(now)
                        .metadata(Map.of("source", "IPCC", "year", "2021"))
                        .build(),

                // Fuel - Diesel
                EmissionFactor.builder()
                        .id(UUID.randomUUID().toString())
                        .factorName("Diesel Combustion")
                        .categoryCode("FUEL")
                        .categoryName("Fuel")
                        .subCategory("Diesel")
                        .sector("Transport")
                        .dataSource(DataSource.EPA)
                        .sourceId("EPA-FUEL-DIESEL-2023")
                        .sourceUrl("https://www.epa.gov/ghgemissions")
                        .factorValue(2.68)
                        .unitNumerator("kg_CO2e")
                        .unitDenominator("L")
                        .displayUnit("kgCO2e/L")
                        .validFrom(LocalDate.of(2023, 1, 1))
                        .validTo(LocalDate.of(2025, 12, 31))
                        .region("GLOBAL")
                        .countries(List.of("US", "EU", "TR"))
                        .methodology("EPA Emission Factors for GHG Inventories")
                        .isActive(true)
                        .isDeprecated(false)
                        .createdAt(now)
                        .updatedAt(now)
                        .metadata(Map.of("source", "EPA", "year", "2023"))
                        .build(),

                // Fuel - Natural Gas
                EmissionFactor.builder()
                        .id(UUID.randomUUID().toString())
                        .factorName("Natural Gas Combustion")
                        .categoryCode("FUEL")
                        .categoryName("Fuel")
                        .subCategory("Natural Gas")
                        .sector("Energy")
                        .dataSource(DataSource.EPA)
                        .sourceId("EPA-FUEL-NATGAS-2023")
                        .sourceUrl("https://www.epa.gov/ghgemissions")
                        .factorValue(2.0)
                        .unitNumerator("kg_CO2e")
                        .unitDenominator("m3")
                        .displayUnit("kgCO2e/m3")
                        .validFrom(LocalDate.of(2023, 1, 1))
                        .validTo(LocalDate.of(2025, 12, 31))
                        .region("GLOBAL")
                        .countries(List.of("US", "EU", "TR"))
                        .methodology("EPA Emission Factors for GHG Inventories")
                        .isActive(true)
                        .isDeprecated(false)
                        .createdAt(now)
                        .updatedAt(now)
                        .metadata(Map.of("source", "EPA", "year", "2023"))
                        .build(),

                // Transport - Road Freight
                EmissionFactor.builder()
                        .id(UUID.randomUUID().toString())
                        .factorName("Road Freight Transport")
                        .categoryCode("TRANSPORT")
                        .categoryName("Transport")
                        .subCategory("Road Freight")
                        .sector("Logistics")
                        .dataSource(DataSource.DEFRA)
                        .sourceId("DEFRA-ROAD-2023")
                        .sourceUrl(
                                "https://www.gov.uk/government/organisations/department-for-environment-food-rural-affairs")
                        .factorValue(0.062)
                        .unitNumerator("kg_CO2e")
                        .unitDenominator("tkm")
                        .displayUnit("kgCO2e/tkm")
                        .validFrom(LocalDate.of(2023, 1, 1))
                        .validTo(LocalDate.of(2025, 12, 31))
                        .region("EU")
                        .countries(List.of("GB", "EU"))
                        .methodology("DEFRA GHG Conversion Factors")
                        .isActive(true)
                        .isDeprecated(false)
                        .createdAt(now)
                        .updatedAt(now)
                        .metadata(Map.of("source", "DEFRA", "year", "2023"))
                        .build(),

                // Transport - Air Freight
                EmissionFactor.builder()
                        .id(UUID.randomUUID().toString())
                        .factorName("Air Freight Transport")
                        .categoryCode("TRANSPORT")
                        .categoryName("Transport")
                        .subCategory("Air Freight")
                        .sector("Logistics")
                        .dataSource(DataSource.DEFRA)
                        .sourceId("DEFRA-AIR-2023")
                        .sourceUrl(
                                "https://www.gov.uk/government/organisations/department-for-environment-food-rural-affairs")
                        .factorValue(0.602)
                        .unitNumerator("kg_CO2e")
                        .unitDenominator("tkm")
                        .displayUnit("kgCO2e/tkm")
                        .validFrom(LocalDate.of(2023, 1, 1))
                        .validTo(LocalDate.of(2025, 12, 31))
                        .region("GLOBAL")
                        .countries(List.of("GLOBAL"))
                        .methodology("DEFRA GHG Conversion Factors")
                        .isActive(true)
                        .isDeprecated(false)
                        .createdAt(now)
                        .updatedAt(now)
                        .metadata(Map.of("source", "DEFRA", "year", "2023"))
                        .build(),

                // Transport - Sea Freight
                EmissionFactor.builder()
                        .id(UUID.randomUUID().toString())
                        .factorName("Sea Freight Transport")
                        .categoryCode("TRANSPORT")
                        .categoryName("Transport")
                        .subCategory("Sea Freight")
                        .sector("Logistics")
                        .dataSource(DataSource.DEFRA)
                        .sourceId("DEFRA-SEA-2023")
                        .sourceUrl(
                                "https://www.gov.uk/government/organisations/department-for-environment-food-rural-affairs")
                        .factorValue(0.016)
                        .unitNumerator("kg_CO2e")
                        .unitDenominator("tkm")
                        .displayUnit("kgCO2e/tkm")
                        .validFrom(LocalDate.of(2023, 1, 1))
                        .validTo(LocalDate.of(2025, 12, 31))
                        .region("GLOBAL")
                        .countries(List.of("GLOBAL"))
                        .methodology("DEFRA GHG Conversion Factors")
                        .isActive(true)
                        .isDeprecated(false)
                        .createdAt(now)
                        .updatedAt(now)
                        .metadata(Map.of("source", "DEFRA", "year", "2023"))
                        .build(),

                // Business Travel - Car
                EmissionFactor.builder()
                        .id(UUID.randomUUID().toString())
                        .factorName("Business Travel - Car (Average)")
                        .categoryCode("BUSINESS_TRAVEL")
                        .categoryName("Business Travel")
                        .subCategory("Car")
                        .sector("Service")
                        .dataSource(DataSource.DEFRA)
                        .sourceId("DEFRA-CAR-2023")
                        .sourceUrl(
                                "https://www.gov.uk/government/organisations/department-for-environment-food-rural-affairs")
                        .factorValue(0.171)
                        .unitNumerator("kg_CO2e")
                        .unitDenominator("km")
                        .displayUnit("kgCO2e/km")
                        .validFrom(LocalDate.of(2023, 1, 1))
                        .validTo(LocalDate.of(2025, 12, 31))
                        .region("EU")
                        .countries(List.of("GB", "EU"))
                        .methodology("DEFRA GHG Conversion Factors")
                        .isActive(true)
                        .isDeprecated(false)
                        .createdAt(now)
                        .updatedAt(now)
                        .metadata(Map.of("source", "DEFRA", "year", "2023", "vehicle_type", "average"))
                        .build());
    }
}