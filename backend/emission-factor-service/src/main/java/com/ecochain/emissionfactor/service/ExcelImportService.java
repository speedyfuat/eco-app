package com.ecochain.emissionfactor.service;

import com.ecochain.emissionfactor.document.EmissionFactor;
import com.ecochain.emissionfactor.document.EmissionFactor.DataSource;
import com.ecochain.emissionfactor.dto.ImportResult;
import com.ecochain.emissionfactor.repository.EmissionFactorRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

/**
 * Service for importing emission factors from Excel files (.xlsx).
 * 
 * Expected Excel format:
 * - First row must be header row
 * - Supports multiple sheets (each sheet is imported separately)
 * - Column names should match: factorName, categoryCode, factorValue, etc.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExcelImportService {

    private final EmissionFactorRepository emissionFactorRepository;

    private static final Set<String> REQUIRED_COLUMNS = Set.of(
            "factorname", "categorycode", "factorvalue", "unitnumerator", "unitdenominator"
    );

    /**
     * Import emission factors from an Excel file.
     * Processes all sheets in the workbook.
     */
    public ImportResult importFromExcel(MultipartFile file) {
        return importFromExcel(file, null);
    }

    /**
     * Import emission factors from a specific sheet in an Excel file.
     * 
     * @param file The Excel file
     * @param sheetName Optional sheet name. If null, all sheets are processed.
     */
    public ImportResult importFromExcel(MultipartFile file, String sheetName) {
        long startTime = System.currentTimeMillis();
        LocalDateTime now = LocalDateTime.now();

        ImportResult result = ImportResult.builder()
                .fileName(file.getOriginalFilename())
                .fileType("EXCEL")
                .importedAt(now)
                .totalRows(0)
                .successCount(0)
                .failedCount(0)
                .skippedCount(0)
                .build();

        List<EmissionFactor> factorsToSave = new ArrayList<>();

        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
            
            int sheetCount = workbook.getNumberOfSheets();
            log.info("Excel file has {} sheet(s)", sheetCount);

            for (int i = 0; i < sheetCount; i++) {
                Sheet sheet = workbook.getSheetAt(i);
                String currentSheetName = sheet.getSheetName();

                // Skip if specific sheet requested and this isn't it
                if (sheetName != null && !sheetName.equalsIgnoreCase(currentSheetName)) {
                    continue;
                }

                // Skip sheets with names suggesting they're not data (metadata, instructions, etc.)
                if (shouldSkipSheet(currentSheetName)) {
                    result.addWarning("Skipped sheet: " + currentSheetName);
                    continue;
                }

                log.info("Processing sheet: {}", currentSheetName);
                processSheet(sheet, factorsToSave, result, now);
            }

            // Save all valid factors
            if (!factorsToSave.isEmpty()) {
                emissionFactorRepository.saveAll(factorsToSave);
                result.setSuccessCount(factorsToSave.size());
                log.info("Successfully imported {} emission factors from Excel", factorsToSave.size());
            }

        } catch (IOException e) {
            log.error("Failed to read Excel file: {}", e.getMessage());
            result.addError(0, "file", "Failed to read Excel file: " + e.getMessage());
        }

        result.setProcessingTimeMs(System.currentTimeMillis() - startTime);
        return result;
    }

    private boolean shouldSkipSheet(String sheetName) {
        String lower = sheetName.toLowerCase();
        return lower.contains("readme") ||
               lower.contains("instructions") ||
               lower.contains("info") ||
               lower.contains("metadata") ||
               lower.contains("cover") ||
               lower.contains("index");
    }

    private void processSheet(Sheet sheet, List<EmissionFactor> factorsToSave,
                              ImportResult result, LocalDateTime now) {
        
        // Get header row
        Row headerRow = sheet.getRow(0);
        if (headerRow == null) {
            result.addWarning("Sheet '" + sheet.getSheetName() + "' has no header row");
            return;
        }

        // Map column names to indices
        Map<String, Integer> columnIndex = new HashMap<>();
        for (int i = 0; i < headerRow.getLastCellNum(); i++) {
            Cell cell = headerRow.getCell(i);
            if (cell != null) {
                String header = getCellStringValue(cell);
                if (header != null && !header.isEmpty()) {
                    header = normalizeColumnName(header);
                    columnIndex.put(header, i);
                }
            }
        }

        // Validate required columns
        List<String> missingColumns = new ArrayList<>();
        for (String required : REQUIRED_COLUMNS) {
            if (!columnIndex.containsKey(required)) {
                missingColumns.add(required);
            }
        }

        if (!missingColumns.isEmpty()) {
            result.addWarning("Sheet '" + sheet.getSheetName() + 
                    "' missing required columns: " + String.join(", ", missingColumns));
            return;
        }

        // Process data rows
        for (int rowNum = 1; rowNum <= sheet.getLastRowNum(); rowNum++) {
            Row row = sheet.getRow(rowNum);
            if (row == null || isEmptyRow(row)) {
                result.setSkippedCount(result.getSkippedCount() + 1);
                continue;
            }

            result.setTotalRows(result.getTotalRows() + 1);

            try {
                EmissionFactor factor = parseRow(row, columnIndex, rowNum, result, now, sheet.getSheetName());
                if (factor != null) {
                    factorsToSave.add(factor);
                }
            } catch (Exception e) {
                result.addError(rowNum, "row", "Failed to parse row: " + e.getMessage());
                result.setFailedCount(result.getFailedCount() + 1);
            }
        }
    }

    private boolean isEmptyRow(Row row) {
        for (int i = 0; i < row.getLastCellNum(); i++) {
            Cell cell = row.getCell(i);
            if (cell != null && cell.getCellType() != CellType.BLANK) {
                String value = getCellStringValue(cell);
                if (value != null && !value.trim().isEmpty()) {
                    return false;
                }
            }
        }
        return true;
    }

    private EmissionFactor parseRow(Row row, Map<String, Integer> columnIndex,
                                    int rowNumber, ImportResult result, 
                                    LocalDateTime now, String sheetName) {

        // Get required values
        String factorName = getCellValue(row, columnIndex, "factorname");
        String categoryCode = getCellValue(row, columnIndex, "categorycode");
        Double factorValue = getCellNumericValue(row, columnIndex, "factorvalue");
        String unitNumerator = getCellValue(row, columnIndex, "unitnumerator");
        String unitDenominator = getCellValue(row, columnIndex, "unitdenominator");

        // Validate required fields
        if (isEmpty(factorName)) {
            result.addError(rowNumber, "factorName", "Factor name is required");
            result.setFailedCount(result.getFailedCount() + 1);
            return null;
        }

        if (factorValue == null) {
            result.addError(rowNumber, "factorValue", "Factor value is required and must be numeric");
            result.setFailedCount(result.getFailedCount() + 1);
            return null;
        }

        // Parse optional fields
        String dataSourceStr = getCellValue(row, columnIndex, "datasource");
        DataSource dataSource = parseDataSource(dataSourceStr);

        LocalDate validFrom = getCellDateValue(row, columnIndex, "validfrom");
        LocalDate validTo = getCellDateValue(row, columnIndex, "validto");

        String countriesStr = getCellValue(row, columnIndex, "countries");
        List<String> countries = parseCountries(countriesStr);

        // Build the emission factor
        return EmissionFactor.builder()
                .id(UUID.randomUUID().toString())
                .factorName(factorName)
                .categoryCode(categoryCode != null ? categoryCode.toUpperCase() : "CUSTOM")
                .categoryName(getCellValue(row, columnIndex, "categoryname"))
                .subCategory(getCellValue(row, columnIndex, "subcategory"))
                .sector(getCellValue(row, columnIndex, "sector"))
                .dataSource(dataSource)
                .sourceId(getCellValue(row, columnIndex, "sourceid"))
                .sourceUrl(getCellValue(row, columnIndex, "sourceurl"))
                .factorValue(factorValue)
                .unitNumerator(unitNumerator != null ? unitNumerator : "kg_CO2e")
                .unitDenominator(unitDenominator != null ? unitDenominator : "unit")
                .displayUnit(getCellValue(row, columnIndex, "displayunit"))
                .region(getCellValue(row, columnIndex, "region"))
                .countries(countries)
                .validFrom(validFrom)
                .validTo(validTo)
                .methodology(getCellValue(row, columnIndex, "methodology"))
                .notes(getCellValue(row, columnIndex, "notes"))
                .ghgType(getCellValue(row, columnIndex, "ghgtype"))
                .isActive(true)
                .isDeprecated(false)
                .createdAt(now)
                .updatedAt(now)
                .metadata(Map.of(
                        "importedFrom", "EXCEL",
                        "sheetName", sheetName,
                        "importedAt", now.toString()
                ))
                .build();
    }

    private String getCellValue(Row row, Map<String, Integer> columnIndex, String columnName) {
        Integer idx = columnIndex.get(columnName.toLowerCase());
        if (idx == null) {
            return null;
        }
        Cell cell = row.getCell(idx);
        return getCellStringValue(cell);
    }

    private Double getCellNumericValue(Row row, Map<String, Integer> columnIndex, String columnName) {
        Integer idx = columnIndex.get(columnName.toLowerCase());
        if (idx == null) {
            return null;
        }
        Cell cell = row.getCell(idx);
        if (cell == null) {
            return null;
        }

        switch (cell.getCellType()) {
            case NUMERIC:
                return cell.getNumericCellValue();
            case STRING:
                try {
                    String value = cell.getStringCellValue().replace(",", ".").trim();
                    return Double.parseDouble(value);
                } catch (NumberFormatException e) {
                    return null;
                }
            default:
                return null;
        }
    }

    private LocalDate getCellDateValue(Row row, Map<String, Integer> columnIndex, String columnName) {
        Integer idx = columnIndex.get(columnName.toLowerCase());
        if (idx == null) {
            return null;
        }
        Cell cell = row.getCell(idx);
        if (cell == null) {
            return null;
        }

        try {
            if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
                Date date = cell.getDateCellValue();
                return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            } else if (cell.getCellType() == CellType.STRING) {
                String value = cell.getStringCellValue().trim();
                if (!value.isEmpty()) {
                    return LocalDate.parse(value);
                }
            }
        } catch (Exception e) {
            // Ignore parse errors
        }
        return null;
    }

    private String getCellStringValue(Cell cell) {
        if (cell == null) {
            return null;
        }

        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue().trim();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getDateCellValue().toString();
                }
                // Remove trailing .0 for whole numbers
                double num = cell.getNumericCellValue();
                if (num == Math.floor(num)) {
                    return String.valueOf((long) num);
                }
                return String.valueOf(num);
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            case FORMULA:
                try {
                    return String.valueOf(cell.getNumericCellValue());
                } catch (Exception e) {
                    return cell.getStringCellValue();
                }
            default:
                return null;
        }
    }

    private String normalizeColumnName(String name) {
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

    private List<String> parseCountries(String value) {
        if (isEmpty(value)) {
            return new ArrayList<>();
        }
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
