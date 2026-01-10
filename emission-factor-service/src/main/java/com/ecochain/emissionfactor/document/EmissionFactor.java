package com.ecochain.emissionfactor.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DBRef;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "emission_factors")
@CompoundIndex(def = "{'data_source': 1, 'category_code': 1}", name = "idx_source_category")
@CompoundIndex(def = "{'category_code': 1, 'sub_category': 1}", name = "idx_category_subcategory")
public class EmissionFactor {

    @Id
    private String id;

    @Indexed
    private String factorName;

    @Indexed
    private String categoryCode;

    private String categoryName;

    private String subCategory;

    private String sector;

    @Indexed
    private DataSource dataSource;

    private String sourceId;

    private String sourceUrl;

    @Indexed
    private Double factorValue;

    private String unitNumerator;

    private String unitDenominator;

    private String displayUnit;

    private Uncertainty uncertainty;

    private Map<String, Object> metadata;

    private List<LocalDate> validityPeriod;

    @Indexed
    private LocalDate validFrom;

    @Indexed
    private LocalDate validTo;

    private String region;

    private List<String> countries;

    private String methodology;

    private String ghgType;

    private List<String> ghgComponents;

    private Double confidenceLevel;

    private String qualityFlag;

    @DBRef(lazy = true)
    private List<EmissionFactorUpdate> updateHistory;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @Indexed
    private Boolean isActive;

    private Boolean isDeprecated;

    private String replacedByFactorId;

    private String notes;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Uncertainty {
        private Double minValue;
        private Double maxValue;
        private Double standardDeviation;
        private String distributionType;
        private String confidenceInterval;
        private Integer sampleSize;
    }

    public enum DataSource {
        EPA,
        ADEME,
        DEFRA,
        IPCC,
        CUSTOM,
        OPEN_EMISSION_FACTORS
    }
}