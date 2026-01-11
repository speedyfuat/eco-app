package com.ecochain.emissionfactor.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for deprecating an emission factor.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeprecateRequest {
    
    /**
     * Optional ID of the replacement emission factor.
     */
    private String replacementFactorId;
    
    /**
     * Reason for deprecation.
     */
    private String reason;
}
