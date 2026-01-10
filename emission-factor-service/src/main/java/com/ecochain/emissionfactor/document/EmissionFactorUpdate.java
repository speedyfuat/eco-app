package com.ecochain.emissionfactor.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "emission_factor_updates")
public class EmissionFactorUpdate {

    @Id
    private String id;

    private String emissionFactorId;

    private UpdateType updateType;

    private Double oldValue;

    private Double newValue;

    private String fieldName;

    private String updatedBy;

    private String changeReason;

    private LocalDateTime timestamp;

    private Map<String, Object> previousState;

    private Map<String, Object> newState;

    public enum UpdateType {
        FACTOR_VALUE_CHANGE,
        UNIT_UPDATE,
        METADATA_UPDATE,
        VALIDITY_UPDATE,
        DEPRECATION,
        REACTIVATION,
        SOURCE_UPDATE
    }
}