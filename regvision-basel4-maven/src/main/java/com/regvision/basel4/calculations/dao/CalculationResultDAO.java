package com.regvision.basel4.calculations.dao;

import com.regvision.basel4.calculations.entity.CalculationResult;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface CalculationResultDAO {
    CalculationResult create(Connection conn, CalculationResult calc);
    Optional<CalculationResult> findById(long calculationId);
    Optional<CalculationResult> findLatestByReadinessAndType(long readinessId, CalculationResult.CalculationType type);
    Optional<CalculationResult> findLatestSuccessfulByType(CalculationResult.CalculationType type);
    int findMaxRunSeq(Connection conn, long readinessId, CalculationResult.CalculationType type);
    List<CalculationResult> findAll(String bankName, String type, String period, String status, String search);
    boolean updateRwaResultId(Connection conn, long calculationId, long rwaResultId);
    boolean deleteById(Connection conn, long calculationId);
}
