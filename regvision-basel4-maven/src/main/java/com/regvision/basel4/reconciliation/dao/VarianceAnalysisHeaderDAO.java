package com.regvision.basel4.reconciliation.dao;

import com.regvision.basel4.reconciliation.entity.VarianceAnalysisHeader;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface VarianceAnalysisHeaderDAO {
    VarianceAnalysisHeader create(Connection conn, VarianceAnalysisHeader variance);
    List<VarianceAnalysisHeader> findLatestByRunOrAll(String riskType);
    Optional<VarianceAnalysisHeader> findById(long varianceRunId);
}
