package com.regvision.basel4.validation.service;

import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.validation.entity.DqFile;
import com.regvision.basel4.validation.entity.DqReportingReadiness;
import com.regvision.basel4.validation.entity.DqRevalidation;
import com.regvision.basel4.validation.entity.DqValidationFailure;
import com.regvision.basel4.validation.entity.DqValidationIssue;
import com.regvision.basel4.validation.entity.DqValidationResult;
import com.regvision.basel4.validation.entity.DqValidationRule;
import com.regvision.basel4.validation.entity.DqValidationRun;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface DataValidationService {
    DqFile registerFileForValidation(DqFile dqFile);
    List<DqFile> listAllFiles();
    List<DqFile> listFilesByStatus(String validationStatus);
    List<DqValidationRule> listActiveRules();
    DqValidationRun startValidationRun(long fileId, long initiatedByUserId);
    DqValidationResult recordRuleResult(DqValidationResult result);
    DqValidationFailure recordFailure(DqValidationFailure failure);
    DqValidationIssue raiseIssue(DqValidationIssue issue);
    boolean applyCorrectionAndResolveIssue(
        long resultId,
        long issueId,
        String afterValue,
        long correctedBy,
        String correctionNotes
    );
    DqRevalidation submitRevalidationAttempt(
        long issueId,
        long validationRunId,
        long revalidatedBy,
        boolean passed,
        Long resultId
    );
    boolean completeValidationRun(
        long validationRunId,
        long fileId,
        DqValidationRun.RunStatus runStatus,
        long recordsProcessed,
        long recordsPassed,
        long recordsFailed
    );
    DqReportingReadiness publishReadiness(
        long fileId,
        long validationRunId,
        BigDecimal dqScore,
        DqReportingReadiness.ReadinessStatus status,
        String blockedReason
    );
    boolean approveOrOverrideReadiness(
        long readinessId,
        DqReportingReadiness.ReadinessStatus decision,
        long approvedBy,
        String decisionComments,
        String updatedDecisionHistoryJson
    );
    List<DqReportingReadiness> listReadyFiles();
    List<DqReportingReadiness> listBlockedFiles();
    List<DqReportingReadiness> listAllLatestReadiness();
    Map<String, Object> getOperationsCenterSummary();

    // Integrated platform operations (FR-02 / FR-09 / FR-12)
    Map<String, Object> executeAutomatedValidation(SessionUser actor, long fileId, String ip);
    List<DqValidationRun> listRecentRuns(int limit);
    List<DqValidationResult> listRunResults(long validationRunId);
    List<DqValidationFailure> listRunFailures(long validationRunId);
    List<DqValidationIssue> listAllIssues();
    List<DqRevalidation> listRevalidations(int limit);
    DqRevalidation processRevalidation(SessionUser actor, long issueId, boolean passed, String correctionNotes, String ip);
    DqReportingReadiness decideReadiness(SessionUser actor, long readinessId, String decision, String comments, String ip);
    Map<String, Object> handoffReadinessToReconciliation(SessionUser actor, long readinessId, String ip);
}
