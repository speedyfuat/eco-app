package com.ecochain.calculation.modules.procurement.service;

import com.ecochain.calculation.common.client.EmissionFactorClient;
import com.ecochain.calculation.common.dto.CalculationResponse;
import com.ecochain.calculation.modules.procurement.dto.ProcurementCalculationRequest;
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
public class ProcurementServiceTest {

    @Mock
    private EmissionFactorClient emissionFactorClient;

    @InjectMocks
    private ProcurementService procurementService;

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
        CalculationResponse response = procurementService.calculateProcurement(request).get();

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
