package com.ecochain.emissionfactor.client;

import com.ecochain.emissionfactor.document.EmissionFactor;
import com.ecochain.emissionfactor.document.EmissionFactor.DataSource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Client for fetching emission factors from IPCC 
 * (Intergovernmental Panel on Climate Change).
 * 
 * IPCC publishes the Emission Factor Database (EFDB):
 * https://www.ipcc-nggip.iges.or.jp/EFDB/
 * 
 * This client provides predefined factors based on IPCC guidelines.
 * The IPCC factors are often used as default values when country-specific
 * data is not available.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IpccDataClient {

    private final RestTemplate restTemplate;

    @Value("${app.external.ipcc.enabled:false}")
    private boolean enabled;

    /**
     * Fetch electricity emission factors by country from IPCC.
     * These are default factors when eGRID or local data isn't available.
     */
    public List<EmissionFactor> fetchElectricityFactors() {
        if (!enabled) {
            log.info("IPCC data fetching is disabled");
            return Collections.emptyList();
        }

        log.info("Fetching electricity emission factors from IPCC");
        LocalDateTime now = LocalDateTime.now();

        // IPCC default electricity emission factors (kg CO2/kWh)
        // Based on IEA world averages and regional estimates
        return List.of(
                createElectricityFactor("TR", "Türkiye", 0.478, now),
                createElectricityFactor("DE", "Germany", 0.350, now),
                createElectricityFactor("FR", "France", 0.055, now),
                createElectricityFactor("GB", "United Kingdom", 0.207, now),
                createElectricityFactor("IT", "Italy", 0.331, now),
                createElectricityFactor("ES", "Spain", 0.210, now),
                createElectricityFactor("PL", "Poland", 0.694, now),
                createElectricityFactor("NL", "Netherlands", 0.354, now),
                createElectricityFactor("BE", "Belgium", 0.155, now),
                createElectricityFactor("AT", "Austria", 0.099, now),
                createElectricityFactor("CH", "Switzerland", 0.012, now),
                createElectricityFactor("SE", "Sweden", 0.013, now),
                createElectricityFactor("NO", "Norway", 0.008, now),
                createElectricityFactor("CN", "China", 0.557, now),
                createElectricityFactor("IN", "India", 0.708, now),
                createElectricityFactor("JP", "Japan", 0.457, now),
                createElectricityFactor("KR", "South Korea", 0.415, now),
                createElectricityFactor("AU", "Australia", 0.656, now),
                createElectricityFactor("BR", "Brazil", 0.074, now),
                createElectricityFactor("CA", "Canada", 0.120, now),
                createElectricityFactor("WORLD", "World Average", 0.436, now)
        );
    }

    /**
     * Fetch stationary combustion emission factors from IPCC.
     * These are Tier 1 default factors from IPCC 2006 Guidelines.
     */
    public List<EmissionFactor> fetchCombustionFactors() {
        if (!enabled) {
            return Collections.emptyList();
        }

        log.info("Fetching stationary combustion factors from IPCC");
        LocalDateTime now = LocalDateTime.now();

        // IPCC 2006 Guidelines - Tier 1 Default Emission Factors
        // Values in kg CO2 per TJ (converted to more usable units below)
        return List.of(
                // Natural Gas (kg CO2e/m3)
                createCombustionFactor("Natural Gas", "Gaseous Fuels", 2.02, "m3", now),
                
                // Liquid Fuels (kg CO2e/litre)
                createCombustionFactor("Crude Oil", "Liquid Fuels", 2.38, "litre", now),
                createCombustionFactor("Diesel Oil", "Liquid Fuels", 2.68, "litre", now),
                createCombustionFactor("Motor Gasoline", "Liquid Fuels", 2.31, "litre", now),
                createCombustionFactor("Residual Fuel Oil", "Liquid Fuels", 3.15, "litre", now),
                createCombustionFactor("LPG", "Liquid Fuels", 1.51, "litre", now),
                createCombustionFactor("Kerosene", "Liquid Fuels", 2.52, "litre", now),
                
                // Solid Fuels (kg CO2e/kg)
                createCombustionFactor("Anthracite Coal", "Solid Fuels", 2.76, "kg", now),
                createCombustionFactor("Bituminous Coal", "Solid Fuels", 2.42, "kg", now),
                createCombustionFactor("Lignite", "Solid Fuels", 1.01, "kg", now),
                createCombustionFactor("Peat", "Solid Fuels", 1.06, "kg", now),
                createCombustionFactor("Wood/Wood Waste", "Biomass", 1.74, "kg", now)
        );
    }

    /**
     * Fetch mobile combustion emission factors from IPCC.
     */
    public List<EmissionFactor> fetchMobileFactors() {
        if (!enabled) {
            return Collections.emptyList();
        }

        log.info("Fetching mobile combustion factors from IPCC");
        LocalDateTime now = LocalDateTime.now();

        // IPCC mobile combustion default factors
        return List.of(
                createMobileFactor("Road Vehicle - Gasoline", 2.31, "litre", now),
                createMobileFactor("Road Vehicle - Diesel", 2.68, "litre", now),
                createMobileFactor("Road Vehicle - LPG", 1.51, "litre", now),
                createMobileFactor("Road Vehicle - CNG", 0.55, "m3", now),
                createMobileFactor("Aircraft - Jet Kerosene", 2.52, "litre", now),
                createMobileFactor("Ship - Heavy Fuel Oil", 3.11, "litre", now),
                createMobileFactor("Ship - Marine Diesel", 2.68, "litre", now),
                createMobileFactor("Railway - Diesel", 2.68, "litre", now)
        );
    }

    /**
     * Fetch all IPCC factors.
     */
    public List<EmissionFactor> fetchAllFactors() {
        List<EmissionFactor> all = new ArrayList<>();
        all.addAll(fetchElectricityFactors());
        all.addAll(fetchCombustionFactors());
        all.addAll(fetchMobileFactors());
        return all;
    }

    private EmissionFactor createElectricityFactor(String countryCode, String countryName,
                                                    Double value, LocalDateTime now) {
        return EmissionFactor.builder()
                .id(UUID.randomUUID().toString())
                .factorName("Grid Electricity - " + countryName)
                .categoryCode("ELECTRICITY")
                .categoryName("Electricity")
                .subCategory("National Grid")
                .sector("Energy")
                .dataSource(DataSource.IPCC)
                .sourceId("IPCC-ELEC-" + countryCode)
                .sourceUrl("https://www.ipcc-nggip.iges.or.jp/EFDB/")
                .factorValue(value)
                .unitNumerator("kg_CO2e")
                .unitDenominator("kWh")
                .displayUnit("kgCO2e/kWh")
                .validFrom(LocalDate.of(2021, 1, 1))
                .validTo(LocalDate.of(2030, 12, 31))
                .region(countryCode)
                .countries(List.of(countryCode))
                .methodology("IPCC 2006 Guidelines / IEA Data")
                .ghgType("CO2e")
                .isActive(true)
                .isDeprecated(false)
                .createdAt(now)
                .updatedAt(now)
                .metadata(Map.of(
                        "source", "IPCC",
                        "tier", "1",
                        "countryName", countryName
                ))
                .build();
    }

    private EmissionFactor createCombustionFactor(String fuelName, String subCategory,
                                                   Double value, String unit, LocalDateTime now) {
        return EmissionFactor.builder()
                .id(UUID.randomUUID().toString())
                .factorName(fuelName + " - Stationary Combustion")
                .categoryCode("COMBUSTION_STATIONARY")
                .categoryName("Stationary Combustion")
                .subCategory(subCategory)
                .sector("Energy")
                .dataSource(DataSource.IPCC)
                .sourceId("IPCC-COMBUSTION-" + fuelName.toUpperCase().replace(" ", "_"))
                .sourceUrl("https://www.ipcc-nggip.iges.or.jp/EFDB/")
                .factorValue(value)
                .unitNumerator("kg_CO2e")
                .unitDenominator(unit)
                .displayUnit("kgCO2e/" + unit)
                .validFrom(LocalDate.of(2006, 1, 1))
                .validTo(LocalDate.of(2030, 12, 31))
                .region("GLOBAL")
                .countries(List.of("GLOBAL"))
                .methodology("IPCC 2006 Guidelines - Tier 1")
                .ghgType("CO2")
                .isActive(true)
                .isDeprecated(false)
                .createdAt(now)
                .updatedAt(now)
                .metadata(Map.of("source", "IPCC", "tier", "1", "version", "2006"))
                .build();
    }

    private EmissionFactor createMobileFactor(String name, Double value, String unit, LocalDateTime now) {
        return EmissionFactor.builder()
                .id(UUID.randomUUID().toString())
                .factorName(name)
                .categoryCode("COMBUSTION_MOBILE")
                .categoryName("Mobile Combustion")
                .subCategory("Transport")
                .sector("Transport")
                .dataSource(DataSource.IPCC)
                .sourceId("IPCC-MOBILE-" + name.toUpperCase().replace(" ", "_").replace("-", "_"))
                .sourceUrl("https://www.ipcc-nggip.iges.or.jp/EFDB/")
                .factorValue(value)
                .unitNumerator("kg_CO2e")
                .unitDenominator(unit)
                .displayUnit("kgCO2e/" + unit)
                .validFrom(LocalDate.of(2006, 1, 1))
                .validTo(LocalDate.of(2030, 12, 31))
                .region("GLOBAL")
                .countries(List.of("GLOBAL"))
                .methodology("IPCC 2006 Guidelines - Tier 1")
                .ghgType("CO2")
                .isActive(true)
                .isDeprecated(false)
                .createdAt(now)
                .updatedAt(now)
                .metadata(Map.of("source", "IPCC", "tier", "1"))
                .build();
    }
}
