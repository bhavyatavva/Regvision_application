package com.regvision.basel4.calculations.dao;

import com.regvision.basel4.calculations.entity.LeverageResult;

import java.sql.Connection;
import java.util.Optional;

public interface LeverageResultDAO {
    LeverageResult create(Connection conn, LeverageResult result);
    Optional<LeverageResult> findByCalculationId(long calculationId);
    Optional<LeverageResult> findLatest();
}
