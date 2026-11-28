package com.regvision.basel4.calculations.dao;

import com.regvision.basel4.calculations.entity.CapitalResult;

import java.sql.Connection;
import java.util.Optional;

public interface CapitalResultDAO {
    CapitalResult create(Connection conn, CapitalResult result);
    Optional<CapitalResult> findByCalculationId(long calculationId);
    Optional<CapitalResult> findLatest();
}
