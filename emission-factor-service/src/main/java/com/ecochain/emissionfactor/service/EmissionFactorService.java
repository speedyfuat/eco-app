package com.ecochain.emissionfactor.service;

import com.ecochain.emissionfactor.document.EmissionFactor;
import com.ecochain.emissionfactor.dto.CreateEmissionFactorRequest;
import com.ecochain.emissionfactor.dto.EmissionFactorDTO;
import com.ecochain.emissionfactor.repository.EmissionFactorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EmissionFactorService {

    private final EmissionFactorRepository repository;
    private final MongoTemplate mongoTemplate;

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
            query.addCriteria(Criteria.where("categoryCode").is(category));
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
                .build();

        factor = repository.save(factor);
        return mapToDTO(factor);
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
