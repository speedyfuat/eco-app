package com.ecochain.emissionfactor.service;

import com.ecochain.emissionfactor.document.EmissionFactor;
import com.ecochain.emissionfactor.repository.EmissionFactorRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@CacheConfig(cacheNames = "emissionFactors")
@RequiredArgsConstructor
public class EmissionFactorCacheService {

    private final EmissionFactorRepository emissionFactorRepository;

    @Cacheable(key = "#id", unless = "#result == null || !#result.isActive")
    public Optional<EmissionFactor> findById(String id) {
        log.debug("Cache miss for EmissionFactor with id: {}", id);
        return emissionFactorRepository.findById(id);
    }

    @Cacheable(key = "'source:' + #sourceId", unless = "#result.isEmpty()")
    public Optional<EmissionFactor> findBySourceId(String sourceId) {
        log.debug("Cache miss for EmissionFactor with sourceId: {}", sourceId);
        return emissionFactorRepository.findBySourceId(sourceId);
    }

    @Cacheable(key = "'category:' + #categoryCode + ':' + #date", unless = "#result.isEmpty()")
    public List<EmissionFactor> findByCategoryCodeAndDate(String categoryCode, LocalDate date) {
        log.debug("Cache miss for EmissionFactor category: {} on date: {}", categoryCode, date);
        return emissionFactorRepository.findByCategoryCodeAndDate(categoryCode, date);
    }

    @Cacheable(key = "'category:' + #categoryCode", unless = "#result.isEmpty()")
    public List<EmissionFactor> findByCategoryCode(String categoryCode) {
        log.debug("Cache miss for EmissionFactor category: {}", categoryCode);
        return emissionFactorRepository.findByCategoryCode(categoryCode);
    }

    @Cacheable(key = "'category:' + #categoryCode + ':' + #subCategory", unless = "#result.isEmpty()")
    public List<EmissionFactor> findByCategoryCodeAndSubCategory(String categoryCode, String subCategory) {
        log.debug("Cache miss for EmissionFactor category: {} and subcategory: {}", categoryCode, subCategory);
        return emissionFactorRepository.findByCategoryCodeAndSubCategory(categoryCode, subCategory);
    }

    @Cacheable(key = "'countries:' + #countries.hashCode()", unless = "#result.isEmpty()")
    public List<EmissionFactor> findByCountries(List<String> countries) {
        log.debug("Cache miss for EmissionFactor countries: {}", countries);
        return emissionFactorRepository.findByCountries(countries);
    }

    @Cacheable(key = "'category:' + #categoryCode + ':countries:' + #countries.hashCode()", unless = "#result.isEmpty()")
    public List<EmissionFactor> findByCategoryCodeAndCountries(String categoryCode, List<String> countries) {
        log.debug("Cache miss for EmissionFactor category: {} and countries: {}", categoryCode, countries);
        return emissionFactorRepository.findByCategoryCodeAndCountries(categoryCode, countries);
    }

    @Cacheable(key = "'search:' + #keyword + ':' + #pageable.pageNumber + ':' + #pageable.pageSize")
    public Page<EmissionFactor> fullTextSearch(String keyword, Pageable pageable) {
        log.debug("Cache miss for EmissionFactor search: {}", keyword);
        return emissionFactorRepository.fullTextSearch(keyword, pageable);
    }

    @Cacheable(key = "'search_name:' + #keyword", unless = "#result.isEmpty()")
    public List<EmissionFactor> searchByFactorName(String keyword) {
        log.debug("Cache miss for EmissionFactor name search: {}", keyword);
        return emissionFactorRepository.searchByFactorName(keyword);
    }

    @Cacheable(key = "'valid_date:' + #date", unless = "#result.isEmpty()")
    public List<EmissionFactor> findValidFactorsOnDate(LocalDate date) {
        log.debug("Cache miss for valid EmissionFactors on date: {}", date);
        return emissionFactorRepository.findValidFactorsOnDate(date);
    }

    @Cacheable(key = "'source:' + #dataSource + ':date:' + #date", unless = "#result.isEmpty()")
    public List<EmissionFactor> findByDataSourceAndDate(EmissionFactor.DataSource dataSource, LocalDate date) {
        log.debug("Cache miss for EmissionFactor source: {} on date: {}", dataSource, date);
        return emissionFactorRepository.findByDataSourceAndDate(dataSource, date);
    }

    @Cacheable(key = "'ghg_type:' + #ghgType", unless = "#result.isEmpty()")
    public List<EmissionFactor> findByGhgType(String ghgType) {
        log.debug("Cache miss for EmissionFactor GHG type: {}", ghgType);
        return emissionFactorRepository.findByGhgType(ghgType);
    }

    @Cacheable(key = "'sector:' + #sector", unless = "#result.isEmpty()")
    public List<EmissionFactor> findBySector(String sector) {
        log.debug("Cache miss for EmissionFactor sector: {}", sector);
        return emissionFactorRepository.findBySector(sector);
    }

    @CachePut(key = "#result.id")
    public EmissionFactor save(EmissionFactor emissionFactor) {
        log.info("Saving EmissionFactor with id: {}", emissionFactor.getId());
        return emissionFactorRepository.save(emissionFactor);
    }

    @CachePut(key = "#emissionFactor.id")
    public EmissionFactor update(EmissionFactor emissionFactor) {
        log.info("Updating EmissionFactor with id: {}", emissionFactor.getId());
        return emissionFactorRepository.save(emissionFactor);
    }

    @Caching(evict = {
        @CacheEvict(key = "#id"),
        @CacheEvict(key = "'source:' + #id"),
        @CacheEvict(key = "'valid_date:*'"),
        @CacheEvict(key = "'category:*'")
    })
    public void deleteById(String id) {
        log.info("Deleting EmissionFactor with id: {}", id);
        emissionFactorRepository.deleteById(id);
    }

    @CacheEvict(allEntries = true)
    public void clearAllCache() {
        log.info("Clearing all EmissionFactor cache entries");
    }

    @CacheEvict(key = "'category:' + #categoryCode + '*'")
    public void clearCategoryCache(String categoryCode) {
        log.info("Clearing cache for category: {}", categoryCode);
    }

    @CacheEvict(key = "'valid_date:*'")
    public void clearDateBasedCache() {
        log.info("Clearing date-based cache entries");
    }

    @CacheEvict(key = "'source:' + #dataSource + '*'")
    public void clearDataSourceCache(EmissionFactor.DataSource dataSource) {
        log.info("Clearing cache for data source: {}", dataSource);
    }

    public List<EmissionFactor> findAllWithoutCache(Pageable pageable) {
        log.debug("Finding all EmissionFactors without cache");
        return emissionFactorRepository.findAll(pageable).getContent();
    }

    public boolean existsBySourceIdWithoutCache(String sourceId) {
        return emissionFactorRepository.existsBySourceId(sourceId);
    }

    public long countAll() {
        return emissionFactorRepository.count();
    }

    public List<EmissionFactor> findByDataSourceWithoutCache(EmissionFactor.DataSource dataSource) {
        return emissionFactorRepository.findByDataSource(dataSource);
    }

    public Page<EmissionFactor> findByCategoryCodeAndIsActiveWithoutCache(String categoryCode, Pageable pageable) {
        return emissionFactorRepository.findByCategoryCodeAndIsActive(categoryCode, pageable);
    }
}