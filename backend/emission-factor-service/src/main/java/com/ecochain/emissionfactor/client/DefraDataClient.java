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
 * Client for fetching emission factors from UK DEFRA 
 * (Department for Environment, Food & Rural Affairs).
 * 
 * DEFRA publishes annual GHG Conversion Factors in Excel format:
 * https://www.gov.uk/government/publications/greenhouse-gas-reporting-conversion-factors-2024
 * 
 * This client provides predefined factors based on DEFRA's published data.
 * In production, you would download and parse their Excel file.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DefraDataClient {

    private final RestTemplate restTemplate;

    @Value("${app.external.defra.enabled:false}")
    private boolean enabled;

    @Value("${app.external.defra.year:2024}")
    private int currentYear;

    /**
     * Fetch transport emission factors from DEFRA.
     */
    public List<EmissionFactor> fetchTransportFactors() {
        if (!enabled) {
            log.info("DEFRA data fetching is disabled");
            return Collections.emptyList();
        }

        log.info("Fetching transport emission factors from DEFRA {}", currentYear);
        LocalDateTime now = LocalDateTime.now();

        // DEFRA 2024 GHG Conversion Factors - Transport
        return List.of(
                // Road Freight
                createTransportFactor("HGV (Articulated >33t)", "Road Freight", 0.096, "tkm", now),
                createTransportFactor("HGV (Rigid 7.5-17t)", "Road Freight", 0.200, "tkm", now),
                createTransportFactor("HGV (Average)", "Road Freight", 0.107, "tkm", now),
                createTransportFactor("Van (Average)", "Road Freight", 0.248, "km", now),
                
                // Air Freight
                createTransportFactor("Air Freight (Short Haul)", "Air Freight", 1.942, "tkm", now),
                createTransportFactor("Air Freight (Long Haul)", "Air Freight", 0.602, "tkm", now),
                createTransportFactor("Air Freight (International)", "Air Freight", 0.441, "tkm", now),
                
                // Sea Freight
                createTransportFactor("Container Ship (Average)", "Sea Freight", 0.016, "tkm", now),
                createTransportFactor("Bulk Carrier", "Sea Freight", 0.003, "tkm", now),
                createTransportFactor("Ro-Ro Ferry", "Sea Freight", 0.288, "tkm", now),
                
                // Rail Freight
                createTransportFactor("Rail Freight (UK)", "Rail Freight", 0.028, "tkm", now),
                createTransportFactor("Eurostar", "Rail Freight", 0.005, "pkm", now),
                
                // Passenger Vehicles
                createTransportFactor("Car (Petrol Average)", "Passenger", 0.174, "km", now),
                createTransportFactor("Car (Diesel Average)", "Passenger", 0.168, "km", now),
                createTransportFactor("Car (Hybrid)", "Passenger", 0.120, "km", now),
                createTransportFactor("Car (Electric - UK Grid)", "Passenger", 0.053, "km", now),
                createTransportFactor("Motorcycle (Average)", "Passenger", 0.114, "km", now),
                createTransportFactor("Bus (Local)", "Passenger", 0.089, "pkm", now),
                createTransportFactor("Taxi (Black Cab)", "Passenger", 0.202, "km", now)
        );
    }

    /**
     * Fetch fuel emission factors from DEFRA.
     */
    public List<EmissionFactor> fetchFuelFactors() {
        if (!enabled) {
            return Collections.emptyList();
        }

        log.info("Fetching fuel emission factors from DEFRA {}", currentYear);
        LocalDateTime now = LocalDateTime.now();

        // DEFRA 2024 - Fuels (kg CO2e per unit)
        return List.of(
                createFuelFactor("Diesel (100%)", 2.5121, "litre", now),
                createFuelFactor("Petrol (100%)", 2.1669, "litre", now),
                createFuelFactor("Natural Gas", 2.0219, "m3", now),
                createFuelFactor("LPG", 1.5542, "litre", now),
                createFuelFactor("Burning Oil (Kerosene)", 2.5403, "litre", now),
                createFuelFactor("Gas Oil (Red Diesel)", 2.7584, "litre", now),
                createFuelFactor("Aviation Fuel", 2.5167, "litre", now),
                createFuelFactor("Bioethanol", 0.0183, "litre", now),
                createFuelFactor("Biodiesel ME", 0.1626, "litre", now),
                createFuelFactor("CNG", 0.4439, "kg", now)
        );
    }

    /**
     * Fetch energy emission factors from DEFRA.
     */
    public List<EmissionFactor> fetchEnergyFactors() {
        if (!enabled) {
            return Collections.emptyList();
        }

        log.info("Fetching energy emission factors from DEFRA {}", currentYear);
        LocalDateTime now = LocalDateTime.now();

        // DEFRA 2024 - UK Electricity and Heat
        return List.of(
                createEnergyFactor("UK Grid Electricity", 0.20707, "kWh", now),
                createEnergyFactor("UK Grid Electricity (T&D Losses)", 0.01811, "kWh", now),
                createEnergyFactor("Natural Gas (Heating)", 0.18293, "kWh", now),
                createEnergyFactor("District Heating", 0.0323, "kWh", now)
        );
    }

    /**
     * Fetch all DEFRA factors.
     */
    public List<EmissionFactor> fetchAllFactors() {
        List<EmissionFactor> all = new ArrayList<>();
        all.addAll(fetchTransportFactors());
        all.addAll(fetchFuelFactors());
        all.addAll(fetchEnergyFactors());
        return all;
    }

    private EmissionFactor createTransportFactor(String name, String subCategory, 
                                                  Double value, String unit, LocalDateTime now) {
        return EmissionFactor.builder()
                .id(UUID.randomUUID().toString())
                .factorName(name)
                .categoryCode("TRANSPORT")
                .categoryName("Transport")
                .subCategory(subCategory)
                .sector("Logistics")
                .dataSource(DataSource.DEFRA)
                .sourceId("DEFRA-TRANSPORT-" + currentYear + "-" + name.toUpperCase().replace(" ", "_"))
                .sourceUrl("https://www.gov.uk/government/publications/greenhouse-gas-reporting-conversion-factors-" + currentYear)
                .factorValue(value)
                .unitNumerator("kg_CO2e")
                .unitDenominator(unit)
                .displayUnit("kgCO2e/" + unit)
                .validFrom(LocalDate.of(currentYear, 1, 1))
                .validTo(LocalDate.of(currentYear, 12, 31))
                .region("UK")
                .countries(List.of("GB"))
                .methodology("DEFRA GHG Conversion Factors " + currentYear)
                .isActive(true)
                .isDeprecated(false)
                .createdAt(now)
                .updatedAt(now)
                .metadata(Map.of("source", "DEFRA", "year", String.valueOf(currentYear)))
                .build();
    }

    private EmissionFactor createFuelFactor(String name, Double value, String unit, LocalDateTime now) {
        return EmissionFactor.builder()
                .id(UUID.randomUUID().toString())
                .factorName(name)
                .categoryCode("FUEL")
                .categoryName("Fuel")
                .subCategory(name.split(" ")[0])
                .sector("Energy")
                .dataSource(DataSource.DEFRA)
                .sourceId("DEFRA-FUEL-" + currentYear + "-" + name.toUpperCase().replace(" ", "_"))
                .sourceUrl("https://www.gov.uk/government/publications/greenhouse-gas-reporting-conversion-factors-" + currentYear)
                .factorValue(value)
                .unitNumerator("kg_CO2e")
                .unitDenominator(unit)
                .displayUnit("kgCO2e/" + unit)
                .validFrom(LocalDate.of(currentYear, 1, 1))
                .validTo(LocalDate.of(currentYear, 12, 31))
                .region("UK")
                .countries(List.of("GB"))
                .methodology("DEFRA GHG Conversion Factors " + currentYear)
                .isActive(true)
                .isDeprecated(false)
                .createdAt(now)
                .updatedAt(now)
                .metadata(Map.of("source", "DEFRA", "year", String.valueOf(currentYear)))
                .build();
    }

    private EmissionFactor createEnergyFactor(String name, Double value, String unit, LocalDateTime now) {
        return EmissionFactor.builder()
                .id(UUID.randomUUID().toString())
                .factorName(name)
                .categoryCode("ENERGY")
                .categoryName("Energy")
                .subCategory("Electricity & Heat")
                .sector("Energy")
                .dataSource(DataSource.DEFRA)
                .sourceId("DEFRA-ENERGY-" + currentYear + "-" + name.toUpperCase().replace(" ", "_"))
                .sourceUrl("https://www.gov.uk/government/publications/greenhouse-gas-reporting-conversion-factors-" + currentYear)
                .factorValue(value)
                .unitNumerator("kg_CO2e")
                .unitDenominator(unit)
                .displayUnit("kgCO2e/" + unit)
                .validFrom(LocalDate.of(currentYear, 1, 1))
                .validTo(LocalDate.of(currentYear, 12, 31))
                .region("UK")
                .countries(List.of("GB"))
                .methodology("DEFRA GHG Conversion Factors " + currentYear)
                .isActive(true)
                .isDeprecated(false)
                .createdAt(now)
                .updatedAt(now)
                .metadata(Map.of("source", "DEFRA", "year", String.valueOf(currentYear)))
                .build();
    }
}
