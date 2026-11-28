package com.regvision.basel4.calculations.dao;

import com.regvision.basel4.calculations.entity.RwaExposureDetail;
import com.regvision.basel4.calculations.entity.RwaResult;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface RwaResultDAO {
    RwaResult create(Connection conn, RwaResult result);
    void insertDetails(Connection conn, List<RwaExposureDetail> details);
    Optional<RwaResult> findByCalculationId(long calculationId);
    Optional<RwaResult> findLatest();
    List<RwaExposureDetail> findDetailsByRwaResultId(long rwaResultId);
}
