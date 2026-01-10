# EcoChain Hybrid Data Layer - ETL Strategy Documentation

## Overview

This document outlines the ETL (Extract, Transform, Load) strategy for normalizing chaotic external emission factor data from multiple sources (EPA, ADEME, DEFRA, IPCC) into a standardized, queryable format in MongoDB.

---

## 1. Data Sources

### 1.1 US EPA Greenhouse Gas Inventory
- **Source:** https://www.epa.gov/ghgemissions/inventory-us-greenhouse-gas
- **Format:** CSV
- **Update Frequency:** Annually
- **Coverage:** US-specific emission factors
- **Key Fields:** Category, Subcategory, Factor Value, Unit, GHG Type, Year

### 1.2 ADEME Base Carbone (France)
- **Source:** https://bilans-ges.ademe.fr
- **Format:** CSV (French language)
- **Update Frequency:** Annually
- **Coverage:** France-specific emission factors
- **Key Fields:** Nom, Catégorie, Sous-catégorie, Facteur, Unité, Année

### 1.3 DEFRA (UK)
- **Source:** UK Government DEFRA emission factors
- **Format:** Excel/CSV
- **Update Frequency:** Annually
- **Coverage:** UK-specific emission factors

### 1.4 IPCC Guidelines
- **Source:** IPCC 2006/2019 Guidelines
- **Format:** PDF/Excel
- **Update Frequency:** Every 5-10 years
- **Coverage:** Global default emission factors

---

## 2. Normalization Strategy

### 2.1 Standard Structure

All incoming emission factors are normalized to the following structure:

```json
{
  "id": "UUID",
  "factorName": "Electricity Grid Mix - France",
  "categoryCode": "ELECTRICITY_GRID",
  "categoryName": "Electricity",
  "subCategory": "Grid Mix",
  "sector": "Energy",
  "dataSource": "ADEME",
  "sourceId": "FR_ELEC_GRID_2023",
  "sourceUrl": "https://bilans-ges.ademe.fr",
  "factorValue": 0.052,
  "unitNumerator": "kg_CO2e",
  "unitDenominator": "kWh",
  "displayUnit": "kg_CO2e/kWh",
  "uncertainty": {
    "minValue": 0.048,
    "maxValue": 0.056,
    "standardDeviation": 0.003,
    "distributionType": "NORMAL",
    "confidenceInterval": "95%",
    "sampleSize": 120
  },
  "metadata": {
    "source_file": "ademe_base_carbone.csv",
    "ingestion_timestamp": "2026-01-09T10:30:00Z",
    "original_name": "Électricité - Mix moyen",
    "quality_score": 0.95
  },
  "validFrom": "2023-01-01",
  "validTo": "2023-12-31",
  "validityPeriod": ["2023-01-01", "2023-12-31"],
  "region": "FR",
  "countries": ["FR"],
  "methodology": "ADEME Base Carbone Methodology v23.0",
  "ghgType": "CO2e",
  "ghgComponents": ["CO2", "CH4", "N2O"],
  "confidenceLevel": 0.95,
  "qualityFlag": "A",
  "createdAt": "2026-01-09T10:30:00Z",
  "updatedAt": "2026-01-09T10:30:00Z",
  "isActive": true,
  "isDeprecated": false,
  "notes": "Valid for mainland France only"
}
```

### 2.2 Normalization Rules

#### Rule 1: Factor Value Standardization
- **Input:** Can be in various formats (0.052, "0.052", "5.2E-2")
- **Output:** Always stored as `Double` in base SI units
- **Validation:** 
  - Min: 0.0
  - Max: 1,000,000.0
  - Throws exception if invalid

```java
private Double parseFactorValue(String value) {
    if (value == null || value.isEmpty()) {
        throw new IllegalArgumentException("Factor value cannot be null or empty");
    }
    try {
        return Double.parseDouble(value.replaceAll("[^0-9.-]", ""));
    } catch (NumberFormatException e) {
        throw new IllegalArgumentException("Invalid factor value format: " + value);
    }
}
```

#### Rule 2: Unit Denominator Standardization
- **Input:** Can be in various formats (kWh, kWh, kilowatt-hour, kilowatthour)
- **Output:** One of standardized denominators
  - `km` (kilometers)
  - `kWh` (kilowatt-hours)
  - `kg` (kilograms)
  - `tonne` (metric tons)
  - `USD` (US Dollars)
  - `m3` (cubic meters)
  - `L` (liters)
  - `unit` (generic unit)

```java
private String parseDenominatorUnit(String unit) {
    if (unit == null) return "unit";
    
    String normalized = unit.toLowerCase()
        .replaceAll("[^a-z0-9/]", "")
        .trim();
    
    if (normalized.contains("km")) return "km";
    if (normalized.contains("kwh")) return "kWh";
    if (normalized.contains("kg")) return "kg";
    if (normalized.contains("ton") || normalized.contains("t")) return "tonne";
    if (normalized.contains("$") || normalized.contains("usd") || normalized.contains("eur")) return "USD";
    if (normalized.contains("m3") || normalized.contains("m³")) return "m3";
    if (normalized.contains("l") || normalized.contains("liter")) return "L";
    
    return "unit";
}
```

#### Rule 3: Category Code Generation
- **Input:** "Electricity Grid Mix"
- **Output:** "ELECTRICITY_GRID_MIX"
- **Logic:** Uppercase, replace spaces/sp chars with underscores

```java
private String normalizeCategoryCode(String category) {
    return category.toUpperCase()
        .replaceAll("[^A-Z0-9]", "_")
        .replaceAll("_{2,}", "_");
}
```

#### Rule 4: Data Source Enumeration
- **Enum Values:** EPA, ADEME, DEFRA, IPCC, CUSTOM, OPEN_EMISSION_FACTORS
- **Purpose:** Enables filtering by source
- **Validation:** Must be one of enum values

#### Rule 5: Validity Period Management
- **Input:** Year (2023)
- **Output:** 
  - `validFrom`: 2023-01-01
  - `validTo`: 2023-12-31
- **Logic:** Create date range based on source year

---

## 3. ETL Pipeline Architecture

### 3.1 Pipeline Stages

```
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│  EXTRACT        │ -> │  TRANSFORM      │ -> │  VALIDATE       │ -> │  LOAD           │
│  (Read Files)   │    │  (Normalize)    │    │  (Quality)      │    │  (MongoDB)      │
└─────────────────┘    └─────────────────┘    └─────────────────┘    └─────────────────┘
```

### 3.2 Stage Details

#### Stage 1: Extract
- **Technology:** Spring Batch `FlatFileItemReader`
- **Input:** CSV files from various sources
- **Error Handling:** Skip malformed rows (max 100 skips per job)
- **Batch Size:** 1000 records per chunk

#### Stage 2: Transform
- **Technology:** Spring Batch `ItemProcessor`
- **Operations:**
  1. Parse raw values to appropriate types
  2. Normalize units to standard format
  3. Generate category codes
  4. Create validity periods
  5. Extract metadata
  6. Set source attribution
- **Error Handling:** Log and skip invalid records

#### Stage 3: Validate
- **Validations:**
  - Factor value range check (0.0 - 1,000,000.0)
  - Required fields presence check
  - Unit validity check
  - Date range validation
  - Duplicate detection (by sourceId)
- **Quality Flags:**
  - A: High quality (official source)
  - B: Medium quality (validated estimate)
  - C: Low quality (unverified)

#### Stage 4: Load
- **Technology:** Spring Batch `ItemWriter`
- **Target:** MongoDB (EmissionFactor collection)
- **Operations:**
  - Upsert based on `sourceId`
  - Maintain update history
  - Set proper indexes
  - Cache population (post-load)

---

## 4. Job Configuration

### 4.1 EPA Ingestion Step

```java
@Bean
public Step epaIngestionStep() {
    return stepBuilderFactory.get("epaIngestionStep")
        .<EpaRawFactor, EmissionFactor>chunk(1000)
        .reader(epaItemReader())
        .processor(epaProcessor())
        .writer(emissionFactorWriter())
        .faultTolerant()
        .skip(Exception.class)
        .skipLimit(100)
        .listener(stepExecutionListener())
        .build();
}
```

### 4.2 ADEME Ingestion Step

```java
@Bean
public Step ademeIngestionStep() {
    return stepBuilderFactory.get("ademeIngestionStep")
        .<AdemeRawFactor, EmissionFactor>chunk(1000)
        .reader(ademeItemReader())
        .processor(ademeProcessor())
        .writer(emissionFactorWriter())
        .faultTolerant()
        .skip(Exception.class)
        .skipLimit(100)
        .listener(stepExecutionListener())
        .build();
}
```

### 4.3 Complete ETL Job

```java
@Bean
public Job emissionFactorIngestionJob() {
    return jobBuilderFactory.get("emissionFactorIngestionJob")
        .incrementer(new RunIdIncrementer())
        .start(epaIngestionStep())
        .next(ademeIngestionStep())
        .listener(jobExecutionListener())
        .build();
}
```

---

## 5. Scheduling & Execution

### 5.1 Schedule
- **Frequency:** Daily at 2:00 AM
- **Cron Expression:** `0 0 2 * * ?`
- **Configuration:** `app.emission-factor.etl.cron`

### 5.2 Manual Trigger
- REST endpoint: `POST /api/emission-factors/admin/etl/trigger`
- Requires: `ADMIN` role
- Returns: Job ID for tracking

### 5.3 Monitoring
- **Metrics:**
  - Records read
  - Records processed
  - Records written
  - Skip count
  - Processing time
- **Logs:** 
  - Job start/end
  - Step progress
  - Error details

---

## 6. Data Quality & Integrity

### 6.1 Quality Checks

1. **Duplicate Detection**
   - Check by `sourceId`
   - If exists: Update instead of insert
   - Maintain history in `EmissionFactorUpdate` collection

2. **Range Validation**
   - Factor value: 0.0 - 1,000,000.0
   - Validity period: Within source year
   - Geographic coverage: Valid country codes

3. **Completeness Check**
   - Required fields: `factorName`, `factorValue`, `unitNumerator`, `unitDenominator`, `dataSource`
   - Optional fields: `uncertainty`, `metadata`, `notes`

### 6.2 Error Handling

- **Warning:** Log and continue (e.g., missing optional field)
- **Error:** Skip record and log (e.g., invalid factor value)
- **Critical:** Fail job and alert (e.g., file corruption)

---

## 7. Cache Management

### 7.1 Cache Strategy
- **Type:** Redis
- **TTL:** 24 hours for most entries
- **Eviction:** Manual + TTL-based
- **Invalidation:**
  - After ETL job completion
  - On factor update
  - On factor deprecation

### 7.2 Cache Keys
- `emission-factor:{id}`: Single factor
- `emission-factor:category:{code}`: Category-based
- `emission-factor:valid_date:{date}`: Date-based
- `emission-factor:source:{dataSource}`: Source-based

---

## 8. Rollback & Recovery

### 8.1 Rollback Strategy
- **Atomic Operations:** Use MongoDB transactions (if available)
- **Job Restart:** Spring Batch restart capability
- **Backup:** Pre-ETL snapshot of affected collection

### 8.2 Recovery Procedures
1. Identify failed job
2. Review error logs
3. Fix data issue or configuration
4. Restart job (Spring Batch handles skip tracking)
5. Verify data integrity
6. Clear affected cache entries

---

## 9. Performance Considerations

### 9.1 Optimization
- **Batch Size:** 1000 records (configurable)
- **Parallel Processing:** Multiple steps run sequentially (can be parallelized)
- **Index Strategy:**
  - Compound index on `(dataSource, categoryCode)`
  - Compound index on `(categoryCode, subCategory)`
  - Index on `validFrom`, `validTo`, `isActive`

### 9.2 Monitoring Metrics
- Job execution time
- Records per second
- Cache hit/miss ratio
- MongoDB query performance
- Memory usage

---

## 10. Future Enhancements

1. **Incremental Updates:** Only process changed records
2. **Real-time Ingestion:** Stream-based ETL for high-frequency sources
3. **Data Lineage:** Track full transformation history
4. **Machine Learning:** Auto-detect unit patterns
5. **Multi-language Support:** Auto-translate metadata
6. **API-based Sources:** Direct API integration instead of file downloads

---

## 11. Configuration

### application.yml

```yaml
app:
  emission-factor:
    etl:
      enabled: true
      cron: "0 0 2 * * ?"  # Daily at 2 AM
      batch-size: 1000
    data-sources:
      epa:
        enabled: true
        url: "https://www.epa.gov/ghgemissions/inventory-us-greenhouse-gas"
      ademe:
        enabled: true
        url: "https://bilans-ges.ademe.fr"
    validation:
      min-factor-value: 0.0
      max-factor-value: 1000000.0
      required-fields: [factorName, factorValue, unitNumerator, unitDenominator, dataSource]
```

---

## Conclusion

This ETL strategy ensures consistent, high-quality emission factor data across all sources while maintaining flexibility for future data source additions. The batch-based approach with comprehensive validation and caching ensures performance and reliability for the EcoChain platform.