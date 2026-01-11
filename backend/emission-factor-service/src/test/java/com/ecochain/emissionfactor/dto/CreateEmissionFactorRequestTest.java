package com.ecochain.emissionfactor.dto;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CreateEmissionFactorRequestTest {

    @Test
    void testGettersAndSetters() {
        CreateEmissionFactorRequest request = new CreateEmissionFactorRequest();

        request.setFactorName("Test Factor");
        assertEquals("Test Factor", request.getFactorName());

        request.setCategoryCode("transport");
        assertEquals("transport", request.getCategoryCode());

        request.setDataSource("CUSTOM");
        assertEquals("CUSTOM", request.getDataSource());

        request.setFactorValue(1.23);
        assertEquals(1.23, request.getFactorValue());

        request.setUnitNumerator("kg");
        assertEquals("kg", request.getUnitNumerator());

        request.setUnitDenominator("km");
        assertEquals("km", request.getUnitDenominator());

        request.setRegion("EU");
        assertEquals("EU", request.getRegion());

        LocalDate from = LocalDate.of(2023, 1, 1);
        request.setValidFrom(from);
        assertEquals(from, request.getValidFrom());

        LocalDate to = LocalDate.of(2023, 12, 31);
        request.setValidTo(to);
        assertEquals(to, request.getValidTo());

        Map<String, Object> meta = new HashMap<>();
        meta.put("key", "value");
        request.setMetadata(meta);
        assertEquals(meta, request.getMetadata());
    }

    @Test
    void testBuilder() {
        LocalDate from = LocalDate.of(2024, 1, 1);
        Map<String, Object> meta = new HashMap<>();
        meta.put("source", "manual");

        CreateEmissionFactorRequest request = CreateEmissionFactorRequest.builder()
                .factorName("Builder Factor")
                .categoryCode("energy")
                .dataSource("EPA")
                .factorValue(0.5)
                .unitNumerator("gCO2")
                .unitDenominator("kWh")
                .region("US")
                .validFrom(from)
                .metadata(meta)
                .build();

        assertEquals("Builder Factor", request.getFactorName());
        assertEquals("energy", request.getCategoryCode());
        assertEquals("EPA", request.getDataSource());
        assertEquals(0.5, request.getFactorValue());
        assertEquals("gCO2", request.getUnitNumerator());
        assertEquals("kWh", request.getUnitDenominator());
        assertEquals("US", request.getRegion());
        assertEquals(from, request.getValidFrom());
        assertEquals(meta, request.getMetadata());
    }

    @Test
    void testEqualsAndHashCode() {
        CreateEmissionFactorRequest req1 = CreateEmissionFactorRequest.builder()
                .factorName("Same")
                .factorValue(10.0)
                .build();

        CreateEmissionFactorRequest req2 = CreateEmissionFactorRequest.builder()
                .factorName("Same")
                .factorValue(10.0)
                .build();

        CreateEmissionFactorRequest req3 = CreateEmissionFactorRequest.builder()
                .factorName("Different")
                .factorValue(10.0)
                .build();

        assertEquals(req1, req2);
        assertEquals(req1.hashCode(), req2.hashCode());
        assertNotEquals(req1, req3);
    }
}
