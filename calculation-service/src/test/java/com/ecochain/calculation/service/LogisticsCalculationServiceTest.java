package com.ecochain.calculation.service;

import com.ecochain.calculation.client.EmissionFactorClient;
import com.ecochain.calculation.dto.CalculationResponse;
import com.ecochain.calculation.dto.EnergyCalculationRequest;
import com.ecochain.calculation.dto.LogisticsCalculationRequest;
import com.ecochain.calculation.dto.ProcurementCalculationRequest;
import com.ecochain.calculation.model.EmissionFactor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class LogisticsCalculationServiceTest {

    @Mock
    private EmissionFactorClient emissionFactorClient;

    @InjectMocks
    private LogisticsCalculationService logisticsCalculationService;

    private LogisticsCalculationRequest roadRequest;
    private EmissionFactor roadFactor;

    @BeforeEach
    void setUp() {
        roadRequest = new LogisticsCalculationRequest(
            new BigDecimal("10000"),
            new BigDecimal("500"),
            "ROAD",
            "HEAVY_DUTY_TRUCK"
        );

        roadFactor = new EmissionFactor(
            "GLEC-ROAD-HDT-2024",
            new BigDecimal("0.000062"),
            "kg CO2e / ton-km",
            "EPA 2024",
            15.0,
            "GLEC Framework v3",
            2024,
            "US"
        );
    }

    @Test
    void calculateLogistics_RoadTransport_VerifiesCalculation() throws Exception {
        when(emissionFactorClient.fetchLogisticsFactor("ROAD", "HEAVY_DUTY_TRUCK"))
            .thenReturn(roadFactor);

        CalculationResponse response = logisticsCalculationService.calculateLogistics(roadRequest).get();

        assertNotNull(response);
        
        BigDecimal expectedActivityData = new BigDecimal("10000").multiply(new BigDecimal("500"));
        BigDecimal expectedEmissions = expectedActivityData.multiply(new BigDecimal("0.000062"));
        
        assertEquals(0, response.getTotal_co2e_kg().compareTo(expectedEmissions));
        assertEquals("GLEC Framework v3", response.getCalculation_method());
        assertEquals("EPA 2024", response.getFactor_source());
        assertEquals(15.0, response.getUncertainty_percentage());
        assertEquals("GLEC-ROAD-HDT-2024", response.getFactor_reference_id());
        assertEquals("Emissions = Weight × Distance × Emission_Factor", response.getFormula_used());
        
        Map<String, Object> auditTrail = response.getAudit_trail();
        assertNotNull(auditTrail);
        assertEquals(new BigDecimal("10000"), auditTrail.get("weight_kg"));
        assertEquals(new BigDecimal("500"), auditTrail.get("distance_km"));
        assertEquals(expectedActivityData, auditTrail.get("activity_data"));
        assertEquals(new BigDecimal("0.000062"), auditTrail.get("factor_coefficient"));
        assertEquals("kg CO2e / ton-km", auditTrail.get("factor_unit"));
        assertEquals("HEAVY_DUTY_TRUCK", auditTrail.get("vehicle_type"));
    }

    @Test
    void calculateLogistics_InvalidTransportMode_ThrowsException() {
        LogisticsCalculationRequest invalidRequest = new LogisticsCalculationRequest(
            new BigDecimal("1000"),
            new BigDecimal("100"),
            "INVALID",
            "TRUCK"
        );

        assertThrows(IllegalArgumentException.class, () -> {
            logisticsCalculationService.calculateLogistics(invalidRequest);
        });
    }

    @Test
    void calculateEnergy_Success() throws Exception {
        // Arrange
        EnergyCalculationRequest request = new EnergyCalculationRequest(
            new BigDecimal("1500"),
            "GRID_US_EAST",
            "US"
        );

        EmissionFactor energyFactor = new EmissionFactor(
            "GRID-US-2024",
            new BigDecimal("0.385"),
            "kgCO2e/kWh",
            "EPA eGRID 2024",
            10.0,
            "EPA Methodology",
            2024,
            "US"
        );

        when(emissionFactorClient.fetchEnergyFactor("GRID_US_EAST", "US"))
            .thenReturn(energyFactor);

        // Act
        CalculationResponse response = logisticsCalculationService.calculateEnergy(request).get();

        // Assert
        assertNotNull(response);
        // 1500 * 0.385 = 577.5000
        BigDecimal expectedEmissions = new BigDecimal("577.5000");
        assertEquals(expectedEmissions, response.getTotal_co2e_kg());
        assertEquals("EPA Methodology", response.getCalculation_method());
        
        Map<String, Object> auditTrail = response.getAudit_trail();
        assertEquals(new BigDecimal("1500"), auditTrail.get("consumption_kwh"));
        assertEquals("GRID_US_EAST", auditTrail.get("energy_source"));
        assertEquals(new BigDecimal("0.385"), auditTrail.get("factor_coefficient"));
    }

    @Test
    void calculateProcurement_Success() throws Exception {
        // Arrange
        ProcurementCalculationRequest request = new ProcurementCalculationRequest(
            new BigDecimal("5000"),
            "USD",
            "IT_EQUIPMENT"
        );

        EmissionFactor procurementFactor = new EmissionFactor(
            "CEDA-IT-2024",
            new BigDecimal("0.450"),
            "kgCO2e/USD",
            "CEDA 5.0",
            25.0,
            "Input-Output Analysis",
            2024,
            "GLOBAL"
        );

        when(emissionFactorClient.fetchProcurementFactor("IT_EQUIPMENT", "USD"))
            .thenReturn(procurementFactor);

        // Act
        CalculationResponse response = logisticsCalculationService.calculateProcurement(request).get();

        // Assert
        assertNotNull(response);
        // 5000 * 0.450 = 2250.0000
        BigDecimal expectedEmissions = new BigDecimal("2250.0000");
        assertEquals(expectedEmissions, response.getTotal_co2e_kg());
        assertEquals("Input-Output Analysis", response.getCalculation_method());

        Map<String, Object> auditTrail = response.getAudit_trail();
        assertEquals(new BigDecimal("5000"), auditTrail.get("spend_amount"));
        assertEquals("IT_EQUIPMENT", auditTrail.get("category"));
        assertEquals(new BigDecimal("0.450"), auditTrail.get("factor_coefficient"));
    }
}
