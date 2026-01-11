package com.ecochain.calculation.modules.logistics.service;

import com.ecochain.calculation.common.client.EmissionFactorClient;
import com.ecochain.calculation.common.dto.CalculationResponse;
import com.ecochain.calculation.modules.logistics.dto.LogisticsCalculationRequest;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class LogisticsServiceTest {

    @Mock
    private EmissionFactorClient emissionFactorClient;

    @InjectMocks
    private LogisticsService logisticsService;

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

        CalculationResponse response = logisticsService.calculateLogistics(roadRequest).get();

        assertNotNull(response);
        
        BigDecimal expectedActivityData = new BigDecimal("10000").multiply(new BigDecimal("500"));
        BigDecimal expectedEmissions = expectedActivityData.multiply(new BigDecimal("0.000062"));
        
        assertEquals(0, response.getTotal_co2e_kg().compareTo(expectedEmissions));
        assertEquals("GLEC Framework v3", response.getCalculation_method());
        assertEquals("EPA 2024", response.getFactor_source());
        assertEquals(15.0, response.getUncertainty_percentage());
        assertEquals("GLEC-ROAD-HDT-2024", response.getFactor_reference_id());
        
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
            logisticsService.calculateLogistics(invalidRequest);
        });
    }
}
