package com.ecochain.emissionfactor.repository;

import com.ecochain.emissionfactor.document.EmissionFactorUpdate;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface EmissionFactorUpdateRepository extends MongoRepository<EmissionFactorUpdate, String> {

    List<EmissionFactorUpdate> findByEmissionFactorIdOrderByTimestampDesc(String emissionFactorId);

    List<EmissionFactorUpdate> findByEmissionFactorIdAndTimestampBetween(
        String emissionFactorId, LocalDateTime start, LocalDateTime end);

    List<EmissionFactorUpdate> findByUpdatedByOrderByTimestampDesc(String updatedBy);

    List<EmissionFactorUpdate> findByTimestampBetween(LocalDateTime start, LocalDateTime end);
}