# EcoChain Calculation Service - Implementation Summary

## Overview
This document outlines the implementation of the core carbon quantification logic for the EcoChain project, implementing GLEC Framework v3 and GHG Protocol standards.

## Architecture

### 1. Domain Models (DTOs)

#### Request DTOs
- **LogisticsCalculationRequest**: Handles transport emissions
  - weight (BigDecimal)
  - distance (BigDecimal)
  - transport_mode (String): ROAD, AIR, SEA, RAIL
  - vehicle_type (String): e.g., HEAVY_DUTY_TRUCK, AIR_FREIGHT

- **EnergyCalculationRequest**: Handles energy consumption emissions
  - consumption_kwh (BigDecimal)
  - energy_source (String)
  - region (String)

- **ProcurementCalculationRequest**: Handles spend-based emissions
  - spend_amount (BigDecimal)
  - currency (String)
  - category (String)

#### Response DTO
- **CalculationResponse**: Transparent audit trail
  - total_co2e_kg (BigDecimal)
  - calculation_method (String)
  - factor_source (String)
  - uncertainty_percentage (Double)
  - factor_reference_id (String)
  - formula_used (String)
  - calculated_at (LocalDateTime)
  - audit_trail (Map<String, Object>)

### 2. Strategy Pattern Implementation

#### Interface
- **TransportCalculationStrategy**: Defines contract for transport mode calculations
  - calculate(LogisticsCalculationRequest, EmissionFactor): CalculationResponse
  - getTransportMode(): String
  - applyMethodologyAdjustments(BigDecimal, EmissionFactor): BigDecimal

#### Concrete Strategies
1. **RoadTransportStrategy**: Standard GLEC v3 calculation
   - No methodology adjustments required
   
2. **AirTransportStrategy**: Includes Radiative Forcing (RF) factor
   - RF Factor: 1.901 (IPCC AR6)
   - Adjustment applied to base emissions
   
3. **SeaTransportStrategy**: Standard GLEC v3 calculation
   - No methodology adjustments required
   
4. **RailTransportStrategy**: Standard GLEC v3 calculation
   - No methodology adjustments required

### 3. Service Layer

#### LogisticsCalculationService
Main business logic component:
- Maintains Map of transport strategies (Strategy Pattern)
- Delegates to appropriate strategy based on transport_mode
- Handles energy and procurement calculations directly
- Integrates with EmissionFactorClient via OpenFeign

### 4. Integration Layer

#### EmissionFactorClient (OpenFeign)
Feign client interface for emission-factor-service:
- fetchLogisticsFactor(transport_mode, vehicle_type)
- fetchEnergyFactor(energy_source, region)
- fetchProcurementFactor(category, currency)

### 5. REST API

#### CalculationController
Exposes calculation endpoints:
- POST /api/v1/calculate/logistics
- POST /api/v1/calculate/energy
- POST /api/v1/calculate/procurement

## Calculation Formula

### Core Formula
```
Emissions (CO2e) = Activity Data × Emission Factor
```

### Transport-Specific Adjustments
- **Road**: No adjustment
- **Air**: Emissions × RF Factor (1.901)
- **Sea**: No adjustment
- **Rail**: No adjustment

### Example Calculations

#### Road Transport
Input:
- Weight: 10,000 kg
- Distance: 500 km
- Factor: 0.000062 kg CO2e / ton-km

Calculation:
- Activity Data = 10,000 kg × 500 km = 5,000,000 ton-km
- Emissions = 5,000,000 × 0.000062 = 31.0000 kg CO2e

#### Air Transport
Input:
- Weight: 10,000 kg
- Distance: 500 km
- Factor: 0.000150 kg CO2e / ton-km

Calculation:
- Activity Data = 10,000 kg × 500 km = 5,000,000 ton-km
- Base Emissions = 5,000,000 × 0.000150 = 75.0000 kg CO2e
- RF Adjusted = 75.0000 × 1.901 = 142.5750 kg CO2e

## JSON Response Structure

```json
{
  "total_co2e_kg": 31.0000,
  "calculation_method": "GLEC Framework v3",
  "factor_source": "EPA 2024",
  "uncertainty_percentage": 15.0,
  "factor_reference_id": "GLEC-ROAD-HDT-2024",
  "formula_used": "Emissions = Weight × Distance × Emission_Factor",
  "calculated_at": "2026-01-09T14:30:00",
  "audit_trail": {
    "weight_kg": 10000,
    "distance_km": 500,
    "activity_data": 5000000,
    "factor_coefficient": 0.000062,
    "factor_unit": "kg CO2e / ton-km",
    "vehicle_type": "HEAVY_DUTY_TRUCK",
    "adjustment_factor": 1.0
  }
}
```

## Testing

### Unit Test: LogisticsCalculationServiceTest
- Test: calculateLogistics_RoadTransport_VerifiesCalculation
- Validates:
  - Correct emission calculation
  - Formula accuracy
  - Audit trail completeness
  - Factor reference ID inclusion
  - Uncertainty percentage

## Key Features

1. **Transparency**: Every calculation includes full audit trail
2. **Accuracy**: Mathematically precise calculations using BigDecimal
3. **Flexibility**: Strategy pattern allows easy addition of new transport modes
4. **Standards Compliance**: Implements GLEC v3 and GHG Protocol
5. **Decoupling**: Emission factors fetched from separate service
6. **Methodology Awareness**: Adjusts for Air transport radiative forcing

## Dependencies

- Spring Boot 3.2.0
- OpenFeign 4.1.0
- JUnit 5
- Mockito
- Java 17+

## Next Steps

1. Implement caching for emission factors
2. Add integration tests for Feign client
3. Implement batch calculation support
4. Add calculation versioning for audit purposes
