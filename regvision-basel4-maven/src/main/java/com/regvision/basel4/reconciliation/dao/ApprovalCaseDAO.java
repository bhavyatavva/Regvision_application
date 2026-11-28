package com.regvision.basel4.reconciliation.dao;

import com.regvision.basel4.reconciliation.entity.ApprovalCase;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface ApprovalCaseDAO {
    ApprovalCase create(Connection conn, ApprovalCase ac);
    List<ApprovalCase> findAll();
    Optional<ApprovalCase> findById(long approvalId);
    Optional<ApprovalCase> findByInvestigationId(long investigationId);
    boolean updateStageAndPendingState(Connection conn, long approvalId, String newStageName, String status,
                                      Long assignedApproverId, String decisionComments, int evidenceCount,
                                      String decisionHistoryJson);
    boolean updateTerminalDecision(Connection conn, long approvalId, String status, String decision,
                                   Long assignedApproverId, long decidedBy, String decisionComments,
                                   String decisionHistoryJson);
    boolean appendClosureHistory(Connection conn, long approvalId, String decisionHistoryJson);
}
