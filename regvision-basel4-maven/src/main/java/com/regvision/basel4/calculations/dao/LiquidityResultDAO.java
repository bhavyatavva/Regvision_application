package com.regvision.basel4.calculations.dao;

import com.regvision.basel4.calculations.entity.LiquidityResult;

import java.sql.Connection;
import java.util.Optional;

public interface LiquidityResultDAO {
    LiquidityResult create(Connection conn, LiquidityResult result);
    Optional<LiquidityResult> findByCalculationId(long calculationId);
    Optional<LiquidityResult> findLatest();
}
