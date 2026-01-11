package com.ecochain.calculation.modules.energy.service;

import com.ecochain.calculation.common.client.EmissionFactorClient;
import com.ecochain.calculation.common.dto.CalculationResponse;
import com.ecochain.calculation.modules.energy.dto.EnergyCalculationRequest;
import com.ecochain.calculation.model.EmissionFactor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class EnergyServiceTest {

    @Mock
    private EmissionFactorClient emissionFactorClient;

    @InjectMocks
    private EnergyService energyService;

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
        CalculationResponse response = energyService.calculateEnergy(request).get();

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
}
