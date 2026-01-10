package com.ecochain.reporting.repository;

import com.ecochain.reporting.entity.CalculationLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CalculationLogRepository extends JpaRepository<CalculationLog, Long> {
    List<CalculationLog> findByProjectId(Long projectId);
}
