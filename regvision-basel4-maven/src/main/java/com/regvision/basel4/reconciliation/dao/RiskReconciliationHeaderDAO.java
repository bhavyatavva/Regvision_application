package com.regvision.basel4.reconciliation.dao;

import com.regvision.basel4.reconciliation.entity.RiskReconciliationHeader;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface RiskReconciliationHeaderDAO {
    RiskReconciliationHeader createLatest(Connection conn, RiskReconciliationHeader header);
    List<RiskReconciliationHeader> findLatestAll(String riskCategory, String reportingPeriod);
    Optional<RiskReconciliationHeader> findById(long reconciliationId);
    int resetLatestForAll(Connection conn);
}
