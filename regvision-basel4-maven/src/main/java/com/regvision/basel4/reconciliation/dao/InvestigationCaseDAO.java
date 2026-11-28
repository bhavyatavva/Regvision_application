package com.regvision.basel4.reconciliation.dao;

import com.regvision.basel4.reconciliation.entity.InvestigationCase;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface InvestigationCaseDAO {
    InvestigationCase create(Connection conn, InvestigationCase ic);
    List<InvestigationCase> findAll();
    Optional<InvestigationCase> findById(long investigationId);
    Optional<InvestigationCase> findByExceptionId(long exceptionId);
    boolean updateRootCause(Connection conn, long investigationId, Long rootCauseId, String rootCauseType,
                            String rootCauseDescription, String remediationPlan, long identifiedBy);
    boolean updateStatuses(Connection conn, long investigationId, String investigationStatus, String verificationStatus);
    List<InvestigationCase> findPendingVerificationCases();
}
