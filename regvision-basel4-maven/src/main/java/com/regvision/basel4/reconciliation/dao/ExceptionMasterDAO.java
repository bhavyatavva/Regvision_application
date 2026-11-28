package com.regvision.basel4.reconciliation.dao;

import com.regvision.basel4.reconciliation.entity.ExceptionMaster;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface ExceptionMasterDAO {
    ExceptionMaster create(Connection conn, ExceptionMaster ex);
    List<ExceptionMaster> findAll();
    Optional<ExceptionMaster> findById(long exceptionId);
    boolean existsByRiskAndMetricOpenOrActive(Connection conn, long riskId, String metricName);
    boolean assignOwner(Connection conn, long exceptionId, long assignedToUserId);
    boolean updateStatus(Connection conn, long exceptionId, String status);
    boolean closeException(Connection conn, long exceptionId, long closureApprovalId, String controlsVerified,
                           String closureSummary, String closureComments, long closedBy);
    boolean deleteById(Connection conn, long exceptionId);
}
