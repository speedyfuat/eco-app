package com.ecochain.emissionfactor.service;

import com.ecochain.emissionfactor.document.EmissionFactor;
import com.ecochain.emissionfactor.document.EmissionFactor.DataSource;
import com.ecochain.emissionfactor.dto.ImportResult;
import com.ecochain.emissionfactor.repository.EmissionFactorRepository;
import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvValidationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

/**
 * Service for importing emission factors from CSV files.
 * 
 * Expected CSV format (header row required):
 * factorName,categoryCode,categoryName,subCategory,sector,dataSource,factorValue,
 * unitNumerator,unitDenominator,region,validFrom,validTo,methodology,notes
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CsvImportService {

    private final EmissionFactorRepository emissionFactorRepository;
    
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    
    // Required columns (must be present)
    private static final Set<String> REQUIRED_COLUMNS = Set.of(
            "factorName", "categoryCode", "factorValue", "unitNumerator", "unitDenominator"
    );
    
    // All supported columns
    private static final List<String> SUPPORTED_COLUMNS = List.of(
            "factorName", "categoryCode", "categoryName", "subCategory", "sector",
            "dataSource", "sourceId", "sourceUrl", "factorValue", "unitNumerator",
            "unitDenominator", "displayUnit", "region", "countries", "validFrom",
            "validTo", "methodology", "notes", "ghgType"
    );

    /**
     * Import emission factors from a CSV file.
     */
    public ImportResult importFromCsv(MultipartFile file) {
        long startTime = System.currentTimeMillis();
        LocalDateTime now = LocalDateTime.now();
        
        ImportResult result = ImportResult.builder()
                .fileName(file.getOriginalFilename())
                .fileType("CSV")
                .importedAt(now)
                .build();
        
        List<EmissionFactor> factorsToSave = new ArrayList<>();
        
        try (CSVReader reader = new CSVReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            
            // Read header row
            String[] headers = reader.readNext();
            if (headers == null || headers.length == 0) {
                result.addError(0, "file", "CSV file is empty or has no header row");
                return result;
            }
            
            // Map column names to indices
            Map<String, Integer> columnIndex = new HashMap<>();
            for (int i = 0; i < headers.length; i++) {
                String header = headers[i].trim().toLowerCase();
                // Normalize common variations
                header = normalizeColumnName(header);
                columnIndex.put(header, i);
            }
            
            // Validate required columns
            List<String> missingColumns = new ArrayList<>();
            for (String required : REQUIRED_COLUMNS) {
                if (!columnIndex.containsKey(required.toLowerCase())) {
                    missingColumns.add(required);
                }
            }
            
            if (!missingColumns.isEmpty()) {
                result.addError(0, "header", "Missing required columns: " + String.join(", ", missingColumns));
                return result;
            }
            
            // Process data rows
            String[] row;
            int rowNumber = 1; // Header is row 0
            
            while ((row = reader.readNext()) != null) {
                rowNumber++;
                result.setTotalRows(result.getTotalRows() + 1);
                
                try {
                    EmissionFactor factor = parseRow(row, columnIndex, rowNumber, result, now);
                    if (factor != null) {
                        factorsToSave.add(factor);
                    }
                } catch (Exception e) {
                    result.addError(rowNumber, "row", "Failed to parse row: " + e.getMessage());
                    result.setFailedCount(result.getFailedCount() + 1);
                }
            }
            
            // Save all valid factors
            if (!factorsToSave.isEmpty()) {
                emissionFactorRepository.saveAll(factorsToSave);
                result.setSuccessCount(factorsToSave.size());
                log.info("Successfully imported {} emission factors from CSV", factorsToSave.size());
            }
            
        } catch (IOException | CsvValidationException e) {
            log.error("Failed to read CSV file: {}", e.getMessage());
            result.addError(0, "file", "Failed to read CSV file: " + e.getMessage());
        }
        
        result.setProcessingTimeMs(System.currentTimeMillis() - startTime);
        return result;
    }
    
    private EmissionFactor parseRow(String[] row, Map<String, Integer> columnIndex, 
                                    int rowNumber, ImportResult result, LocalDateTime now) {
        
        // Get required values
        String factorName = getColumnValue(row, columnIndex, "factorname");
        String categoryCode = getColumnValue(row, columnIndex, "categorycode");
        String factorValueStr = getColumnValue(row, columnIndex, "factorvalue");
        String unitNumerator = getColumnValue(row, columnIndex, "unitnumerator");
        String unitDenominator = getColumnValue(row, columnIndex, "unitdenominator");
        
        // Validate required fields
        if (isEmpty(factorName)) {
            result.addError(rowNumber, "factorName", "Factor name is required");
            result.setFailedCount(result.getFailedCount() + 1);
            return null;
        }
        
        if (isEmpty(factorValueStr)) {
            result.addError(rowNumber, "factorValue", "Factor value is required");
            result.setFailedCount(result.getFailedCount() + 1);
            return null;
        }
        
        Double factorValue;
        try {
            factorValue = Double.parseDouble(factorValueStr.replace(",", "."));
        } catch (NumberFormatException e) {
            result.addError(rowNumber, "factorValue", "Invalid number format: " + factorValueStr);
            result.setFailedCount(result.getFailedCount() + 1);
            return null;
        }
        
        // Parse optional fields
        String dataSourceStr = getColumnValue(row, columnIndex, "datasource");
        DataSource dataSource = parseDataSource(dataSourceStr);
        
        String validFromStr = getColumnValue(row, columnIndex, "validfrom");
        String validToStr = getColumnValue(row, columnIndex, "validto");
        
        LocalDate validFrom = parseDate(validFromStr);
        LocalDate validTo = parseDate(validToStr);
        
        String countriesStr = getColumnValue(row, columnIndex, "countries");
        List<String> countries = parseCountries(countriesStr);
        
        // Build the emission factor
        return EmissionFactor.builder()
                .id(UUID.randomUUID().toString())
                .factorName(factorName)
                .categoryCode(categoryCode != null ? categoryCode.toUpperCase() : "CUSTOM")
                .categoryName(getColumnValue(row, columnIndex, "categoryname"))
                .subCategory(getColumnValue(row, columnIndex, "subcategory"))
                .sector(getColumnValue(row, columnIndex, "sector"))
                .dataSource(dataSource)
                .sourceId(getColumnValue(row, columnIndex, "sourceid"))
                .sourceUrl(getColumnValue(row, columnIndex, "sourceurl"))
                .factorValue(factorValue)
                .unitNumerator(unitNumerator != null ? unitNumerator : "kg_CO2e")
                .unitDenominator(unitDenominator != null ? unitDenominator : "unit")
                .displayUnit(getColumnValue(row, columnIndex, "displayunit"))
                .region(getColumnValue(row, columnIndex, "region"))
                .countries(countries)
                .validFrom(validFrom)
                .validTo(validTo)
                .methodology(getColumnValue(row, columnIndex, "methodology"))
                .notes(getColumnValue(row, columnIndex, "notes"))
                .ghgType(getColumnValue(row, columnIndex, "ghgtype"))
                .isActive(true)
                .isDeprecated(false)
                .createdAt(now)
                .updatedAt(now)
                .metadata(Map.of("importedFrom", "CSV", "importedAt", now.toString()))
                .build();
    }
    
    private String getColumnValue(String[] row, Map<String, Integer> columnIndex, String columnName) {
        Integer idx = columnIndex.get(columnName.toLowerCase());
        if (idx == null || idx >= row.length) {
            return null;
        }
        String value = row[idx].trim();
        return value.isEmpty() ? null : value;
    }
    
    private String normalizeColumnName(String name) {
        // Remove spaces, underscores, convert to lowercase
        return name.replaceAll("[\\s_-]", "").toLowerCase();
    }
    
    private boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }
    
    private DataSource parseDataSource(String value) {
        if (isEmpty(value)) {
            return DataSource.CUSTOM;
        }
        try {
            return DataSource.valueOf(value.toUpperCase().trim());
        } catch (IllegalArgumentException e) {
            return DataSource.CUSTOM;
        }
    }
    
    private LocalDate parseDate(String value) {
        if (isEmpty(value)) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim(), DATE_FORMAT);
        } catch (DateTimeParseException e) {
            // Try ISO format
            try {
                return LocalDate.parse(value.trim());
            } catch (DateTimeParseException e2) {
                return null;
            }
        }
    }
    
    private List<String> parseCountries(String value) {
        if (isEmpty(value)) {
            return new ArrayList<>();
        }
        // Countries can be comma or semicolon separated
        String[] parts = value.split("[,;]");
        List<String> countries = new ArrayList<>();
        for (String part : parts) {
            String country = part.trim().toUpperCase();
            if (!country.isEmpty()) {
                countries.add(country);
            }
        }
        return countries;
    }
}
