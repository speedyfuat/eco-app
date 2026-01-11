package com.ecochain.emissionfactor.service;

import com.ecochain.emissionfactor.document.EmissionFactor;
import com.ecochain.emissionfactor.dto.CreateEmissionFactorRequest;
import com.ecochain.emissionfactor.dto.EmissionFactorDTO;
import com.ecochain.emissionfactor.dto.UpdateEmissionFactorRequest;
import com.ecochain.emissionfactor.repository.EmissionFactorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EmissionFactorService {

    private final EmissionFactorRepository repository;
    private final MongoTemplate mongoTemplate;
    private final EmissionFactorVersionService versionService;

    public List<EmissionFactorDTO> searchFactors(String region, Integer year, String category, String source) {
        Query query = new Query();
        query.addCriteria(Criteria.where("isActive").is(true));

        if (region != null && !region.isEmpty()) {
            query.addCriteria(Criteria.where("region").is(region));
        }

        if (year != null) {
            LocalDate date = LocalDate.of(year, 1, 1);
            // Check if year is within validFrom and validTo
            query.addCriteria(Criteria.where("validFrom").lte(date).and("validTo").gte(date));
        }

        if (category != null && !category.isEmpty()) {
            query.addCriteria(Criteria.where("categoryCode").is(category.toUpperCase()));
        }

        if (source != null && !source.isEmpty()) {
            query.addCriteria(Criteria.where("dataSource").is(source.toUpperCase()));
        }

        List<EmissionFactor> factors = mongoTemplate.find(query, EmissionFactor.class);
        return factors.stream().map(this::mapToDTO).collect(Collectors.toList());
    }

    public EmissionFactorDTO getFactorById(String id) {
        EmissionFactor factor = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Emission Factor not found"));
        return mapToDTO(factor);
    }

    public EmissionFactorDTO createFactor(CreateEmissionFactorRequest request) {
        LocalDateTime now = LocalDateTime.now();
        
        EmissionFactor factor = EmissionFactor.builder()
                .factorName(request.getFactorName())
                .categoryCode(request.getCategoryCode())
                .dataSource(EmissionFactor.DataSource.valueOf(request.getDataSource()))
                .factorValue(request.getFactorValue())
                .unitNumerator(request.getUnitNumerator())
                .unitDenominator(request.getUnitDenominator())
                .region(request.getRegion())
                .validFrom(request.getValidFrom())
                .validTo(request.getValidTo())
                .metadata(request.getMetadata())
                .isActive(true)
                .isDeprecated(false)
                .createdAt(now)
                .updatedAt(now)
                .build();

        factor = repository.save(factor);
        
        // Record version history
        versionService.recordCreation(factor, "API");
        
        return mapToDTO(factor);
    }

    public EmissionFactorDTO updateFactor(String id, UpdateEmissionFactorRequest request, String userId) {
        EmissionFactor existing = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Emission Factor not found: " + id));
        
        LocalDateTime now = LocalDateTime.now();
        
        // Update fields if provided
        if (request.getFactorName() != null) {
            existing.setFactorName(request.getFactorName());
        }
        if (request.getCategoryCode() != null) {
            existing.setCategoryCode(request.getCategoryCode());
        }
        if (request.getCategoryName() != null) {
            existing.setCategoryName(request.getCategoryName());
        }
        if (request.getSubCategory() != null) {
            existing.setSubCategory(request.getSubCategory());
        }
        if (request.getSector() != null) {
            existing.setSector(request.getSector());
        }
        if (request.getDataSource() != null) {
            existing.setDataSource(EmissionFactor.DataSource.valueOf(request.getDataSource()));
        }
        if (request.getFactorValue() != null) {
            existing.setFactorValue(request.getFactorValue());
        }
        if (request.getUnitNumerator() != null) {
            existing.setUnitNumerator(request.getUnitNumerator());
        }
        if (request.getUnitDenominator() != null) {
            existing.setUnitDenominator(request.getUnitDenominator());
        }
        if (request.getDisplayUnit() != null) {
            existing.setDisplayUnit(request.getDisplayUnit());
        }
        if (request.getRegion() != null) {
            existing.setRegion(request.getRegion());
        }
        if (request.getValidFrom() != null) {
            existing.setValidFrom(request.getValidFrom());
        }
        if (request.getValidTo() != null) {
            existing.setValidTo(request.getValidTo());
        }
        if (request.getMethodology() != null) {
            existing.setMethodology(request.getMethodology());
        }
        if (request.getNotes() != null) {
            existing.setNotes(request.getNotes());
        }
        if (request.getMetadata() != null) {
            existing.setMetadata(request.getMetadata());
        }
        
        existing.setUpdatedAt(now);
        
        // Save and record version
        EmissionFactor updated = versionService.updateWithHistory(
                id, 
                existing, 
                userId != null ? userId : "API",
                request.getChangeReason() != null ? request.getChangeReason() : "Updated via API"
        );
        
        return mapToDTO(updated);
    }

    private EmissionFactorDTO mapToDTO(EmissionFactor factor) {
        return EmissionFactorDTO.builder()
                .id(factor.getId())
                .factorName(factor.getFactorName())
                .categoryCode(factor.getCategoryCode())
                .categoryName(factor.getCategoryName())
                .subCategory(factor.getSubCategory())
                .dataSource(factor.getDataSource() != null ? factor.getDataSource().name() : null)
                .sourceUrl(factor.getSourceUrl())
                .factorValue(factor.getFactorValue())
                .unitNumerator(factor.getUnitNumerator())
                .unitDenominator(factor.getUnitDenominator())
                .displayUnit(factor.getDisplayUnit())
                .metadata(factor.getMetadata())
                .validFrom(factor.getValidFrom())
                .validTo(factor.getValidTo())
                .region(factor.getRegion())
                .methodology(factor.getMethodology())
                .uncertainty(factor.getUncertainty() != null ? factor.getUncertainty().getStandardDeviation() : null)
                .build();
    }
}
