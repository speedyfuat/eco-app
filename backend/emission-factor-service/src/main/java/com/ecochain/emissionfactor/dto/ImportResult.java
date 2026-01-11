package com.ecochain.emissionfactor.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Result of an import operation (CSV or Excel).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImportResult {

    private String fileName;
    private String fileType;
    private LocalDateTime importedAt;
    
    private int totalRows;
    private int successCount;
    private int failedCount;
    private int skippedCount;
    
    @Builder.Default
    private List<ImportError> errors = new ArrayList<>();
    
    @Builder.Default
    private List<String> warnings = new ArrayList<>();
    
    private long processingTimeMs;
    
    public void addError(int rowNumber, String field, String message) {
        if (errors == null) {
            errors = new ArrayList<>();
        }
        errors.add(new ImportError(rowNumber, field, message));
    }
    
    public void addWarning(String warning) {
        if (warnings == null) {
            warnings = new ArrayList<>();
        }
        warnings.add(warning);
    }
    
    public boolean hasErrors() {
        return errors != null && !errors.isEmpty();
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ImportError {
        private int rowNumber;
        private String field;
        private String message;
    }
}
