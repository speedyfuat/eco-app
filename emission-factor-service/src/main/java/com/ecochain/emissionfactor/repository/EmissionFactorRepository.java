package com.ecochain.emissionfactor.repository;

import com.ecochain.emissionfactor.document.EmissionFactor;
import com.ecochain.emissionfactor.document.EmissionFactor.DataSource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface EmissionFactorRepository extends MongoRepository<EmissionFactor, String> {

    Optional<EmissionFactor> findBySourceId(String sourceId);

    List<EmissionFactor> findByDataSource(DataSource dataSource);

    List<EmissionFactor> findByCategoryCode(String categoryCode);

    List<EmissionFactor> findByCategoryCodeAndSubCategory(String categoryCode, String subCategory);

    @Query("{ 'categoryCode': ?0, 'validFrom': { $lte: ?1 }, 'validTo': { $gte: ?1 }, 'isActive': true }")
    List<EmissionFactor> findByCategoryCodeAndDate(String categoryCode, LocalDate date);

    @Query("{ 'countries': { $in: ?0 }, 'isActive': true }")
    List<EmissionFactor> findByCountries(List<String> countries);

    @Query("{ 'categoryCode': ?0, 'isActive': true }")
    Page<EmissionFactor> findByCategoryCodeAndIsActive(String categoryCode, Pageable pageable);

    @Query("{ 'categoryCode': ?0, 'countries': { $in: ?1 }, 'isActive': true }")
    List<EmissionFactor> findByCategoryCodeAndCountries(String categoryCode, List<String> countries);

    @Query("{ 'factorName': { $regex: ?0, $options: 'i' }, 'isActive': true }")
    List<EmissionFactor> searchByFactorName(String keyword);

    @Query("{ '$or': [ { 'factorName': { $regex: ?0, $options: 'i' } }, " +
           "{ 'categoryName': { $regex: ?0, $options: 'i' } }, " +
           "{ 'subCategory': { $regex: ?0, $options: 'i' } } ], 'isActive': true }")
    Page<EmissionFactor> fullTextSearch(String keyword, Pageable pageable);

    @Query("{ 'validFrom': { $lte: ?0 }, 'validTo': { $gte: ?0 }, 'isActive': true }")
    List<EmissionFactor> findValidFactorsOnDate(LocalDate date);

    @Query("{ 'isActive': false, 'isDeprecated': true }")
    List<EmissionFactor> findDeprecatedFactors();

    @Query(value = "{ 'validFrom': { $lte: ?0 } }", sort = "{ 'validFrom': -1 }")
    List<EmissionFactor> findLatestFactorsBeforeDate(LocalDate date);

    @Query("{ 'dataSource': ?0, 'validFrom': { $lte: ?1 }, 'validTo': { $gte: ?1 }, 'isActive': true }")
    List<EmissionFactor> findByDataSourceAndDate(DataSource dataSource, LocalDate date);

    @Query("{ 'ghgType': ?0, 'isActive': true }")
    List<EmissionFactor> findByGhgType(String ghgType);

    @Query("{ 'sector': ?0, 'isActive': true }")
    List<EmissionFactor> findBySector(String sector);

    boolean existsBySourceId(String sourceId);
}