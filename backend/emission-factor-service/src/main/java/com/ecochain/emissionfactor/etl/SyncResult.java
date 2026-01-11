package com.ecochain.emissionfactor.etl;

import lombok.Data;

/**
 * Result of a sync operation from external sources.
 */
@Data
public class SyncResult {
    public int epaCount;
    public int defraCount;
    public int ipccCount;
    
    public String epaError;
    public String defraError;
    public String ipccError;
    
    public int getTotalSyncCount() {
        return epaCount + defraCount + ipccCount;
    }
    
    public boolean hasErrors() {
        return epaError != null || defraError != null || ipccError != null;
    }
}
