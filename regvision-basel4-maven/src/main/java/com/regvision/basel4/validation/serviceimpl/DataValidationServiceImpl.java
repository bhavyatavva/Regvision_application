package com.regvision.basel4.validation.serviceimpl;

import com.regvision.basel4.audit.service.AuditService;
import com.regvision.basel4.audit.serviceimpl.AuditServiceImpl;
import com.regvision.basel4.common.config.TransactionManager;
import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.common.exception.BusinessRuleException;
import com.regvision.basel4.common.exception.ValidationException;
import com.regvision.basel4.common.util.CsvPayloadStore;
import com.regvision.basel4.common.util.JsonUtil;
import com.regvision.basel4.configmgmt.dao.SystemConfigurationDAO;
import com.regvision.basel4.configmgmt.daoimpl.SystemConfigurationDAOImpl;
import com.regvision.basel4.configmgmt.entity.SystemConfiguration;
import com.regvision.basel4.ingestion.dao.DataSubmissionDAO;
import com.regvision.basel4.ingestion.daoimpl.DataSubmissionDAOImpl;
import com.regvision.basel4.ingestion.entity.DataSubmission;
import com.regvision.basel4.useraccess.dao.UserDAO;
import com.regvision.basel4.useraccess.dao.UserNotificationDAO;
import com.regvision.basel4.useraccess.daoimpl.UserDAOImpl;
import com.regvision.basel4.useraccess.daoimpl.UserNotificationDAOImpl;
import com.regvision.basel4.useraccess.entity.User;
import com.regvision.basel4.useraccess.entity.UserNotification;
import com.regvision.basel4.validation.dao.DqFileDAO;
import com.regvision.basel4.validation.dao.DqReportingReadinessDAO;
import com.regvision.basel4.validation.dao.DqRevalidationDAO;
import com.regvision.basel4.validation.dao.DqValidationFailureDAO;
import com.regvision.basel4.validation.dao.DqValidationIssueDAO;
import com.regvision.basel4.validation.dao.DqValidationResultDAO;
import com.regvision.basel4.validation.dao.DqValidationRuleDAO;
import com.regvision.basel4.validation.dao.DqValidationRunDAO;
import com.regvision.basel4.validation.dao.ValidatedRiskInputDAO;
import com.regvision.basel4.validation.daoimpl.DqFileDAOImpl;
import com.regvision.basel4.validation.daoimpl.DqReportingReadinessDAOImpl;
import com.regvision.basel4.validation.daoimpl.DqRevalidationDAOImpl;
import com.regvision.basel4.validation.daoimpl.DqValidationFailureDAOImpl;
import com.regvision.basel4.validation.daoimpl.DqValidationIssueDAOImpl;
import com.regvision.basel4.validation.daoimpl.DqValidationResultDAOImpl;
import com.regvision.basel4.validation.daoimpl.DqValidationRuleDAOImpl;
import com.regvision.basel4.validation.daoimpl.DqValidationRunDAOImpl;
import com.regvision.basel4.validation.daoimpl.ValidatedRiskInputDAOImpl;
import com.regvision.basel4.validation.entity.DqFile;
import com.regvision.basel4.validation.entity.DqReportingReadiness;
import com.regvision.basel4.validation.entity.DqRevalidation;
import com.regvision.basel4.validation.entity.DqValidationFailure;
import com.regvision.basel4.validation.entity.DqValidationIssue;
import com.regvision.basel4.validation.entity.DqValidationResult;
import com.regvision.basel4.validation.entity.DqValidationRule;
import com.regvision.basel4.validation.entity.DqValidationRun;
import com.regvision.basel4.validation.entity.ValidatedRiskInput;
import com.regvision.basel4.validation.service.DataValidationService;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

public class DataValidationServiceImpl implements DataValidationService {
    private final DqFileDAO fileDAO;
    private final DqValidationRuleDAO ruleDAO;
    private final DqValidationRunDAO runDAO;
    private final DqValidationResultDAO resultDAO;
    private final DqValidationFailureDAO failureDAO;
    private final DqValidationIssueDAO issueDAO;
    private final DqRevalidationDAO revalidationDAO;
    private final DqReportingReadinessDAO readinessDAO;
    private final ValidatedRiskInputDAO validatedRiskInputDAO;
    private final DataSubmissionDAO submissionDAO;
    private final SystemConfigurationDAO systemConfigDAO;
    private final AuditService auditService;
    private final UserDAO userDAO;
    private final UserNotificationDAO notificationDAO;

    public DataValidationServiceImpl() {
        this(
            new DqFileDAOImpl(),
            new DqValidationRuleDAOImpl(),
            new DqValidationRunDAOImpl(),
            new DqValidationResultDAOImpl(),
            new DqValidationFailureDAOImpl(),
            new DqValidationIssueDAOImpl(),
            new DqRevalidationDAOImpl(),
            new DqReportingReadinessDAOImpl(),
            new ValidatedRiskInputDAOImpl(),
            new DataSubmissionDAOImpl(),
            new SystemConfigurationDAOImpl(),
            new AuditServiceImpl(),
            new UserDAOImpl(),
            new UserNotificationDAOImpl()
        );
    }

    public DataValidationServiceImpl(
            DqFileDAO fileDAO, DqValidationRuleDAO ruleDAO, DqValidationRunDAO runDAO,
            DqValidationResultDAO resultDAO, DqValidationFailureDAO failureDAO,
            DqValidationIssueDAO issueDAO, DqRevalidationDAO revalidationDAO,
            DqReportingReadinessDAO readinessDAO, ValidatedRiskInputDAO validatedRiskInputDAO,
            DataSubmissionDAO submissionDAO, SystemConfigurationDAO systemConfigDAO,
            AuditService auditService, UserDAO userDAO, UserNotificationDAO notificationDAO) {
        this.fileDAO = fileDAO;
        this.ruleDAO = ruleDAO;
        this.runDAO = runDAO;
        this.resultDAO = resultDAO;
        this.failureDAO = failureDAO;
        this.issueDAO = issueDAO;
        this.revalidationDAO = revalidationDAO;
        this.readinessDAO = readinessDAO;
        this.validatedRiskInputDAO = validatedRiskInputDAO;
        this.submissionDAO = submissionDAO;
        this.systemConfigDAO = systemConfigDAO;
        this.auditService = auditService;
        this.userDAO = userDAO;
        this.notificationDAO = notificationDAO;
    }

    @Override
    public DqFile registerFileForValidation(DqFile dqFile) {
        return fileDAO.create(dqFile);
    }

    @Override
    public List<DqFile> listAllFiles() {
        return fileDAO.findAll();
    }

    @Override
    public List<DqFile> listFilesByStatus(String validationStatus) {
        return fileDAO.findByValidationStatus(validationStatus);
    }

    @Override
    public List<DqValidationRule> listActiveRules() {
        return ruleDAO.findActiveRulesAsOf(OffsetDateTime.now(ZoneOffset.UTC));
    }

    @Override
    public DqValidationRun startValidationRun(long fileId, long initiatedByUserId) {
        fileDAO.updateValidationStatus(fileId, "IN_PROGRESS");
        DqValidationRun run = new DqValidationRun();
        run.setFileId(fileId);
        run.setStartTime(OffsetDateTime.now(ZoneOffset.UTC));
        run.setRunStatus(DqValidationRun.RunStatus.RUNNING);
        run.setRecordsProcessed(0L);
        run.setRecordsPassed(0L);
        run.setRecordsFailed(0L);
        run.setInitiatedBy(initiatedByUserId);
        return runDAO.create(run);
    }

    @Override
    public DqValidationResult recordRuleResult(DqValidationResult result) {
        return resultDAO.create(result);
    }

    @Override
    public DqValidationFailure recordFailure(DqValidationFailure failure) {
        return failureDAO.recordFailureAndLinkResult(failure);
    }

    @Override
    public DqValidationIssue raiseIssue(DqValidationIssue issue) {
        return issueDAO.createIssueAndLinkResult(issue);
    }

    @Override
    public boolean applyCorrectionAndResolveIssue(
            long resultId, long issueId, String afterValue, long correctedBy, String correctionNotes) {
        boolean corrected = resultDAO.applyInlineCorrection(resultId, afterValue, correctedBy, correctionNotes);
        if (corrected) {
            issueDAO.updateStatus(issueId, DqValidationIssue.IssueStatus.IN_PROGRESS, null);
        }
        return corrected;
    }

    @Override
    public DqRevalidation submitRevalidationAttempt(
            long issueId, long validationRunId, long revalidatedBy, boolean passed, Long resultId) {
        int attemptNo = revalidationDAO.findNextAttemptNumber(issueId);
        DqRevalidation reval = new DqRevalidation();
        reval.setIssueId(issueId);
        reval.setValidationRunId(validationRunId);
        reval.setAttemptNo(attemptNo);
        reval.setRevalidationStatus(DqRevalidation.RevalidationStatus.COMPLETED);
        reval.setValidationResult(passed ? DqRevalidation.ValidationResult.PASSED : DqRevalidation.ValidationResult.FAILED);
        reval.setRevalidatedBy(revalidatedBy);
        DqValidationIssue.IssueStatus newIssueStatus = passed
            ? DqValidationIssue.IssueStatus.RESOLVED
            : DqValidationIssue.IssueStatus.OPEN;
        return revalidationDAO.recordRevalidationAndSyncLinks(reval, resultId, newIssueStatus);
    }

    @Override
    public boolean completeValidationRun(
            long validationRunId, long fileId, DqValidationRun.RunStatus runStatus,
            long recordsProcessed, long recordsPassed, long recordsFailed) {
        boolean updated = runDAO.completeRun(
            validationRunId, runStatus, OffsetDateTime.now(ZoneOffset.UTC),
            recordsProcessed, recordsPassed, recordsFailed
        );
        if (updated) {
            fileDAO.updateValidationStatus(fileId, runStatus.name());
        }
        return updated;
    }

    @Override
    public DqReportingReadiness publishReadiness(
            long fileId, long validationRunId, BigDecimal dqScore,
            DqReportingReadiness.ReadinessStatus status, String blockedReason) {
        DqReportingReadiness readiness = new DqReportingReadiness();
        readiness.setFileId(fileId);
        readiness.setValidationRunId(validationRunId);
        readiness.setDqScore(dqScore);
        readiness.setReadinessStatus(status);
        readiness.setBlockedReason(blockedReason);
        return readinessDAO.createNewLatestVersion(readiness);
    }

    @Override
    public boolean approveOrOverrideReadiness(
            long readinessId, DqReportingReadiness.ReadinessStatus decision,
            long approvedBy, String decisionComments, String updatedDecisionHistoryJson) {
        return readinessDAO.recordDecision(
            readinessId, decision, approvedBy, decisionComments, updatedDecisionHistoryJson
        );
    }

    @Override
    public List<DqReportingReadiness> listReadyFiles() {
        return readinessDAO.findByReadinessStatus(DqReportingReadiness.ReadinessStatus.READY);
    }

    @Override
    public List<DqReportingReadiness> listBlockedFiles() {
        return readinessDAO.findByReadinessStatus(DqReportingReadiness.ReadinessStatus.BLOCKED);
    }

    @Override
    public List<DqReportingReadiness> listAllLatestReadiness() {
        return readinessDAO.findAllLatest();
    }

    @Override
    public Map<String, Object> getOperationsCenterSummary() {
        Map<String, Long> runCounts = runDAO.countByRunStatus();
        Map<String, Long> issueCounts = issueDAO.countByStatus();
        Map<String, Long> readinessCounts = readinessDAO.countLatestByStatus();
        List<DqValidationRun> recentRuns = runDAO.findRecentRuns(10);
        List<DqFile> files = fileDAO.findAll();

        long inProgress = runCounts.getOrDefault("RUNNING", 0L) + runCounts.getOrDefault("PENDING", 0L);
        long awaitingReview = files.stream().filter(f -> "PENDING".equalsIgnoreCase(f.getValidationStatus())).count();
        long openIssues = issueCounts.getOrDefault("OPEN", 0L) + issueCounts.getOrDefault("IN_PROGRESS", 0L);
        long readyForNextStep = readinessCounts.getOrDefault("READY", 0L)
            + readinessCounts.getOrDefault("APPROVED", 0L)
            + readinessCounts.getOrDefault("OVERRIDDEN", 0L);
        long blockedFiles = readinessCounts.getOrDefault("BLOCKED", 0L) + readinessCounts.getOrDefault("NOT_READY", 0L);

        List<DqReportingReadiness> allLatest = readinessDAO.findAllLatest();
        BigDecimal avgScore = BigDecimal.valueOf(100);
        if (!allLatest.isEmpty()) {
            BigDecimal sum = BigDecimal.ZERO;
            for (DqReportingReadiness r : allLatest) {
                sum = sum.add(r.getDqScore() != null ? r.getDqScore() : BigDecimal.ZERO);
            }
            avgScore = sum.divide(BigDecimal.valueOf(allLatest.size()), 0, RoundingMode.HALF_UP);
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("validationInProgress", inProgress);
        summary.put("awaitingReview", awaitingReview);
        summary.put("openIssues", openIssues);
        summary.put("revalidationQueue", openIssues);
        summary.put("readyForNextStep", readyForNextStep);
        summary.put("blockedFiles", blockedFiles);
        summary.put("dqScore", avgScore.intValue());
        summary.put("runStatusDistribution", runCounts);
        summary.put("readinessDistribution", readinessCounts);
        summary.put("recentRuns", recentRuns);
        return summary;
    }

    @Override
    public Map<String, Object> executeAutomatedValidation(SessionUser actor, long fileId, String ip) {
        DqFile dqFile = fileDAO.findById(fileId)
            .orElseThrow(() -> new BusinessRuleException("DQ file not found: " + fileId));

        List<Map<String, String>> csvRows;
        try {
            csvRows = CsvPayloadStore.loadSubmissionCsvRows(dqFile.getSubmissionId());
        } catch (IOException e) {
            throw new BusinessRuleException("Failed to read staged CSV rows: " + e.getMessage());
        }

        List<DqValidationRule> rules = listActiveRules();
        DqValidationRun run = startValidationRun(fileId, actor.getUserId());
        submissionDAO.updateStatus(dqFile.getSubmissionId(), DataSubmission.Status.VALIDATING);

        Set<Integer> failedRowIndices = new HashSet<>();
        boolean criticalFailure = false;
        int failedRulesCount = 0;

        for (DqValidationRule rule : rules) {
            RuleEvaluation eval = evaluateRule(rule, csvRows);
            DqValidationResult result = new DqValidationResult();
            result.setValidationRunId(run.getValidationRunId());
            result.setRuleId(rule.getRuleId());
            result.setFileId(fileId);
            result.setSubmissionId(dqFile.getSubmissionId());
            result.setAffectedRecords((long) eval.failedRows.size());
            result.setResultStatus(eval.failedRows.isEmpty()
                ? DqValidationResult.ResultStatus.PASSED
                : DqValidationResult.ResultStatus.FAILED);
            result.setErrorMessage(eval.failedRows.isEmpty() ? null : eval.sampleMessage);
            result.setFieldName(eval.sampleField);
            result.setRecordKey(eval.sampleRecordKey);
            result.setBeforeValue(eval.sampleBeforeValue);
            result = recordRuleResult(result);

            if (!eval.failedRows.isEmpty()) {
                failedRulesCount++;
                failedRowIndices.addAll(eval.failedRows);
                if (rule.getSeverity() == DqValidationRule.Severity.CRITICAL) {
                    criticalFailure = true;
                }

                DqValidationFailure failure = new DqValidationFailure();
                failure.setResultId(result.getResultId());
                failure.setValidationRunId(run.getValidationRunId());
                failure.setRuleId(rule.getRuleId());
                failure.setFileId(fileId);
                failure.setSubmissionId(dqFile.getSubmissionId());
                failure.setFailureScope(eval.sampleField != null
                    ? DqValidationFailure.FailureScope.FIELD
                    : DqValidationFailure.FailureScope.RECORD);
                failure.setFieldName(eval.sampleField);
                failure.setRecordKey(eval.sampleRecordKey != null ? eval.sampleRecordKey : "ROW-1");
                failure.setErrorCode(rule.getRuleCode());
                failure.setErrorMessage(eval.sampleMessage);
                failure = recordFailure(failure);

                DqValidationIssue issue = new DqValidationIssue();
                issue.setResultId(result.getResultId());
                issue.setFailureId(failure.getFailureId());
                issue.setFileId(fileId);
                issue.setSubmissionId(dqFile.getSubmissionId());
                issue.setIssueCategory(rule.getRuleCategory().name());
                issue.setIssueDescription("[" + rule.getRuleCode() + "] " + eval.sampleMessage);
                issue.setIssueStatus(DqValidationIssue.IssueStatus.OPEN);
                issue.setIssuePriority(DqValidationIssue.IssuePriority.valueOf(rule.getSeverity().name()));
                raiseIssue(issue);
            }
        }

        long totalProcessed = csvRows.isEmpty() ? dqFile.getRecordCount() : csvRows.size();
        long recordsFailed = csvRows.isEmpty() ? (failedRulesCount > 0 ? Math.max(1L, totalProcessed) : 0L) : failedRowIndices.size();
        long recordsPassed = Math.max(0L, totalProcessed - recordsFailed);

        BigDecimal dqScore;
        if (totalProcessed <= 0) {
            dqScore = failedRulesCount == 0 ? new BigDecimal("100.00") : BigDecimal.ZERO;
        } else {
            dqScore = BigDecimal.valueOf(recordsPassed)
                .multiply(new BigDecimal("100"))
                .divide(BigDecimal.valueOf(totalProcessed), 2, RoundingMode.HALF_UP);
        }

        DqValidationRun.RunStatus finalRunStatus = recordsFailed == 0
            ? DqValidationRun.RunStatus.PASSED
            : DqValidationRun.RunStatus.COMPLETED;
        completeValidationRun(run.getValidationRunId(), fileId, finalRunStatus, totalProcessed, recordsPassed, recordsFailed);

        BigDecimal minScore = getConfigDecimal("DATA_QUALITY", "readiness.min.dq_score", new BigDecimal("95.00"));
        boolean blockOnCritical = getConfigBoolean("DATA_QUALITY", "readiness.block_on_critical", true);

        boolean blocked = (blockOnCritical && criticalFailure) || dqScore.compareTo(minScore) < 0 || recordsFailed > 0;
        String blockedReason = null;
        if (blocked) {
            blockedReason = criticalFailure
                ? "Critical DQ validation rule failures detected (" + failedRulesCount + " rule(s))"
                : "DQ Score " + dqScore + "% below threshold " + minScore + "% or unresolved validation failures";
        }

        DqReportingReadiness readiness = publishReadiness(
            fileId,
            run.getValidationRunId(),
            dqScore,
            blocked ? DqReportingReadiness.ReadinessStatus.BLOCKED : DqReportingReadiness.ReadinessStatus.READY,
            blockedReason
        );

        submissionDAO.updateStatus(
            dqFile.getSubmissionId(),
            blocked ? DataSubmission.Status.VALIDATION_FAILED : DataSubmission.Status.READY
        );

        if (!blocked && !csvRows.isEmpty()) {
            persistValidatedRiskInputs(dqFile.getSubmissionId(), readiness, csvRows);
        } else if (blocked) {
            notifyDqBlocked(dqFile, blockedReason);
        }

        auditService.log(
            actor, "DATA_QUALITY", "VALIDATE", "DQ_VALIDATION_RUN",
            String.valueOf(run.getValidationRunId()), "RUNNING", finalRunStatus.name(),
            "SUCCESS", "Validated " + dqFile.getFileName() + " (score=" + dqScore + "%, readiness=" + readiness.getReadinessStatus() + ")", ip
        );

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("runId", run.getValidationRunId());
        response.put("fileId", fileId);
        response.put("runStatus", finalRunStatus.name());
        response.put("recordsProcessed", totalProcessed);
        response.put("recordsPassed", recordsPassed);
        response.put("recordsFailed", recordsFailed);
        response.put("dqScore", dqScore);
        response.put("readiness", readiness);
        return response;
    }

    @Override
    public List<DqValidationRun> listRecentRuns(int limit) {
        return runDAO.findRecentRuns(limit);
    }

    @Override
    public List<DqValidationResult> listRunResults(long validationRunId) {
        return resultDAO.findByValidationRunId(validationRunId);
    }

    @Override
    public List<DqValidationFailure> listRunFailures(long validationRunId) {
        return failureDAO.findByValidationRunId(validationRunId);
    }

    @Override
    public List<DqValidationIssue> listAllIssues() {
        return issueDAO.findByFilters(null, null);
    }

    @Override
    public List<DqRevalidation> listRevalidations(int limit) {
        return revalidationDAO.findAll(limit);
    }

    @Override
    public DqRevalidation processRevalidation(SessionUser actor, long issueId, boolean passed, String correctionNotes, String ip) {
        DqValidationIssue issue = issueDAO.findById(issueId)
            .orElseThrow(() -> new BusinessRuleException("DQ issue not found: " + issueId));
        DqValidationResult result = resultDAO.findById(issue.getResultId())
            .orElseThrow(() -> new BusinessRuleException("DQ validation result not found: " + issue.getResultId()));

        if (correctionNotes != null && !correctionNotes.trim().isEmpty()) {
            resultDAO.applyInlineCorrection(result.getResultId(), "REVALIDATED_OK", actor.getUserId(), correctionNotes.trim());
        }

        DqRevalidation reval = submitRevalidationAttempt(
            issueId, result.getValidationRunId(), actor.getUserId(), passed, result.getResultId()
        );

        if (passed) {
            List<DqValidationIssue> fileIssues = issueDAO.findByFileId(issue.getFileId());
            boolean anyRemainingOpen = fileIssues.stream().anyMatch(i ->
                i.getIssueStatus() == DqValidationIssue.IssueStatus.OPEN ||
                i.getIssueStatus() == DqValidationIssue.IssueStatus.IN_PROGRESS
            );
            if (!anyRemainingOpen) {
                Optional<DqReportingReadiness> latestOpt = readinessDAO.findLatestByFileId(issue.getFileId());
                if (latestOpt.isPresent() && latestOpt.get().getReadinessStatus() == DqReportingReadiness.ReadinessStatus.BLOCKED) {
                    DqReportingReadiness prev = latestOpt.get();
                    DqReportingReadiness nextReady = publishReadiness(
                        issue.getFileId(),
                        prev.getValidationRunId(),
                        new BigDecimal("100.00"),
                        DqReportingReadiness.ReadinessStatus.READY,
                        null
                    );
                    fileDAO.updateValidationStatus(issue.getFileId(), "PASSED");
                    submissionDAO.updateStatus(issue.getSubmissionId(), DataSubmission.Status.READY);
                    try {
                        List<Map<String, String>> rows = CsvPayloadStore.loadSubmissionCsvRows(issue.getSubmissionId());
                        if (!rows.isEmpty()) {
                            persistValidatedRiskInputs(issue.getSubmissionId(), nextReady, rows);
                        }
                    } catch (IOException ignored) {
                    }
                }
            }
        }

        auditService.log(
            actor, "DATA_QUALITY", "REVALIDATE", "DQ_ISSUE",
            String.valueOf(issueId), issue.getIssueStatus().name(), passed ? "RESOLVED" : "OPEN",
            "SUCCESS", "Revalidation attempt #" + reval.getAttemptNo() + " (" + reval.getValidationResult() + ")", ip
        );
        return reval;
    }

    @Override
    public DqReportingReadiness decideReadiness(SessionUser actor, long readinessId, String decision, String comments, String ip) {
        DqReportingReadiness existing = readinessDAO.findById(readinessId)
            .orElseThrow(() -> new BusinessRuleException("Readiness record not found: " + readinessId));

        DqReportingReadiness.ReadinessStatus targetStatus = DqReportingReadiness.ReadinessStatus.fromValue(decision);
        if (!targetStatus.requiresDecisionTracking()) {
            throw new ValidationException("Decision must be APPROVED, OVERRIDDEN, or REJECTED.");
        }

        List<Map<String, Object>> history = new ArrayList<>();
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("status", targetStatus.name());
        entry.put("decidedBy", actor.getUsername());
        entry.put("comments", comments == null ? "" : comments.trim());
        entry.put("decidedAt", OffsetDateTime.now(ZoneOffset.UTC).toString());
        history.add(entry);

        String oldStatus = existing.getReadinessStatus().name();
        approveOrOverrideReadiness(readinessId, targetStatus, actor.getUserId(), comments, JsonUtil.toJson(history));
        DqReportingReadiness updated = readinessDAO.findById(readinessId).orElse(existing);

        Optional<DqFile> dqFileOpt = fileDAO.findById(existing.getFileId());
        if (dqFileOpt.isPresent()) {
            DqFile dqFile = dqFileOpt.get();
            if (targetStatus == DqReportingReadiness.ReadinessStatus.APPROVED ||
                targetStatus == DqReportingReadiness.ReadinessStatus.OVERRIDDEN) {
                submissionDAO.updateStatus(dqFile.getSubmissionId(), DataSubmission.Status.READY);
                try {
                    List<Map<String, String>> rows = CsvPayloadStore.loadSubmissionCsvRows(dqFile.getSubmissionId());
                    if (!rows.isEmpty()) {
                        persistValidatedRiskInputs(dqFile.getSubmissionId(), updated, rows);
                    }
                } catch (IOException ignored) {
                }
            } else {
                submissionDAO.updateStatus(dqFile.getSubmissionId(), DataSubmission.Status.REJECTED);
            }
        }

        auditService.log(
            actor, "DATA_QUALITY", "DECIDE_READINESS", "DQ_REPORTING_READINESS",
            String.valueOf(readinessId), oldStatus, targetStatus.name(),
            "SUCCESS", comments != null ? comments : "Readiness decision recorded", ip
        );
        return updated;
    }

    @Override
    public Map<String, Object> handoffReadinessToReconciliation(SessionUser actor, long readinessId, String ip) {
        DqReportingReadiness readiness = readinessDAO.findById(readinessId)
            .orElseThrow(() -> new BusinessRuleException("Readiness record not found: " + readinessId));
        DqReportingReadiness.ReadinessStatus st = readiness.getReadinessStatus();
        if (st != DqReportingReadiness.ReadinessStatus.READY &&
            st != DqReportingReadiness.ReadinessStatus.APPROVED &&
            st != DqReportingReadiness.ReadinessStatus.OVERRIDDEN) {
            throw new BusinessRuleException("Blocked or unapproved file cannot be sent to Reconciliation/Calculations.");
        }

        Optional<DqFile> dqFileOpt = fileDAO.findById(readiness.getFileId());
        if (dqFileOpt.isPresent()) {
            submissionDAO.updateStatus(dqFileOpt.get().getSubmissionId(), DataSubmission.Status.PROCESSED);
        }

        auditService.log(
            actor, "DATA_QUALITY", "HANDOFF", "DQ_REPORTING_READINESS",
            String.valueOf(readinessId), st.name(), "HANDED_OFF",
            "SUCCESS", "Sent validated inputs to Reconciliation & Calculation Engine", ip
        );

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("readinessId", readinessId);
        res.put("fileId", readiness.getFileId());
        res.put("destination", "Reconciliation & Calculation Engine");
        res.put("status", "Sent");
        return res;
    }

    private void persistValidatedRiskInputs(long submissionId, DqReportingReadiness readiness, List<Map<String, String>> rows) {
        TransactionManager.executeInTransaction(conn -> {
            long seq = 0L;
            for (Map<String, String> row : rows) {
                seq++;
                String domainRaw = getCol(row, "risk_domain");
                if (domainRaw == null || domainRaw.isEmpty()) continue;

                ValidatedRiskInput input = new ValidatedRiskInput();
                ValidatedRiskInput.RiskDomain domain = ValidatedRiskInput.RiskDomain.valueOf(domainRaw.trim().toUpperCase(Locale.ROOT));
                input.setRiskDomain(domain);
                input.setReadinessId(readiness.getReadinessId());
                input.setIngestionId(submissionId * 10000L + seq);
                input.setReadinessStatus(readiness.getReadinessStatus().name());
                input.setValidationRunId(readiness.getValidationRunId());
                input.setCurrencyCode(defaultIfBlank(getCol(row, "currency_code"), "USD").toUpperCase(Locale.ROOT));
                String bDateStr = getCol(row, "business_date");
                input.setBusinessDate(bDateStr != null && !bDateStr.isEmpty() ? LocalDate.parse(bDateStr.trim()) : LocalDate.now());

                if (domain == ValidatedRiskInput.RiskDomain.RWA) {
                    input.setExposureId(parseLongOrDefault(getCol(row, "exposure_id"), submissionId * 1000L + seq));
                    input.setRiskCategory(defaultIfBlank(getCol(row, "risk_category"), "CREDIT"));
                    input.setExposureType(defaultIfBlank(getCol(row, "exposure_type"), "CORPORATE"));
                    input.setExposureClass(getCol(row, "exposure_class"));
                    input.setExposureAmount(parseDec(getCol(row, "exposure_amount"), BigDecimal.ZERO));
                    input.setCreditRating(getCol(row, "credit_rating"));
                    input.setCounterpartyType(getCol(row, "counterparty_type"));
                    input.setCollateralAmount(parseDec(getCol(row, "collateral_amount"), BigDecimal.ZERO));
                    input.setRiskWeight(parseDec(getCol(row, "risk_weight"), new BigDecimal("1.0000")));
                } else if (domain == ValidatedRiskInput.RiskDomain.LIQUIDITY) {
                    input.setHqla(parseDec(getCol(row, "hqla"), BigDecimal.ZERO));
                    input.setTotalCashOutflows(parseDec(getCol(row, "total_cash_outflows"), BigDecimal.ZERO));
                    input.setTotalCashInflows(parseDec(getCol(row, "total_cash_inflows"), BigDecimal.ZERO));
                    input.setAvailableStableFunding(parseDec(getCol(row, "available_stable_funding"), BigDecimal.ZERO));
                    input.setRequiredStableFunding(parseDec(getCol(row, "required_stable_funding"), BigDecimal.ZERO));
                } else if (domain == ValidatedRiskInput.RiskDomain.CAPITAL) {
                    input.setCet1Capital(parseDec(getCol(row, "cet1_capital"), BigDecimal.ZERO));
                    input.setAdditionalTier1Capital(parseDec(getCol(row, "additional_tier1_capital"), BigDecimal.ZERO));
                    input.setTier2Capital(parseDec(getCol(row, "tier2_capital"), BigDecimal.ZERO));
                } else if (domain == ValidatedRiskInput.RiskDomain.LEVERAGE) {
                    input.setOnBalanceSheetExposure(parseDec(getCol(row, "on_balance_sheet_exposure"), BigDecimal.ZERO));
                    input.setOffBalanceSheetExposure(parseDec(getCol(row, "off_balance_sheet_exposure"), BigDecimal.ZERO));
                    input.setDerivativeExposure(parseDec(getCol(row, "derivative_exposure"), BigDecimal.ZERO));
                    input.setSftExposure(parseDec(getCol(row, "sft_exposure"), BigDecimal.ZERO));
                }
                validatedRiskInputDAO.upsert(conn, input);
            }
            return null;
        });
    }

    private RuleEvaluation evaluateRule(DqValidationRule rule, List<Map<String, String>> rows) {
        RuleEvaluation eval = new RuleEvaluation();
        if (rows.isEmpty()) {
            return eval;
        }
        String logic = rule.getValidationLogic() == null ? "" : rule.getValidationLogic().trim();
        if (logic.startsWith("required:")) {
            String[] cols = logic.substring("required:".length()).split(",");
            checkRequiredColumns(rows, cols, eval);
        } else if ("domain_required_fields".equals(logic)) {
            checkDomainRequiredFields(rows, eval);
        } else if (logic.startsWith("regex:")) {
            String[] parts = logic.substring("regex:".length()).split(":", 2);
            if (parts.length == 2) {
                Pattern pat = Pattern.compile(parts[1]);
                for (int i = 0; i < rows.size(); i++) {
                    String val = getCol(rows.get(i), parts[0]);
                    if (val != null && !val.isEmpty() && !pat.matcher(val).matches()) {
                        eval.record(i, "ROW-" + (i + 1), parts[0], val,
                            "Invalid format for " + parts[0] + "='" + val + "' at row " + (i + 1));
                    }
                }
            }
        } else if (logic.startsWith("non_negative:")) {
            String[] cols = logic.substring("non_negative:".length()).split(",");
            for (int i = 0; i < rows.size(); i++) {
                Map<String, String> row = rows.get(i);
                for (String col : cols) {
                    String val = getCol(row, col.trim());
                    if (val != null && !val.isEmpty()) {
                        try {
                            if (new BigDecimal(val).compareTo(BigDecimal.ZERO) < 0) {
                                eval.record(i, "ROW-" + (i + 1), col.trim(), val,
                                    "Negative value not allowed for " + col.trim() + " at row " + (i + 1));
                            }
                        } catch (NumberFormatException e) {
                            eval.record(i, "ROW-" + (i + 1), col.trim(), val,
                                "Non-numeric value for " + col.trim() + " at row " + (i + 1));
                        }
                    }
                }
            }
        } else if (logic.startsWith("range:")) {
            String[] parts = logic.substring("range:".length()).split(":");
            if (parts.length == 3) {
                BigDecimal min = new BigDecimal(parts[1]);
                BigDecimal max = new BigDecimal(parts[2]);
                for (int i = 0; i < rows.size(); i++) {
                    String val = getCol(rows.get(i), parts[0]);
                    if (val != null && !val.isEmpty()) {
                        try {
                            BigDecimal num = new BigDecimal(val);
                            if (num.compareTo(min) < 0 || num.compareTo(max) > 0) {
                                eval.record(i, "ROW-" + (i + 1), parts[0], val,
                                    parts[0] + " out of range [" + min + "," + max + "] at row " + (i + 1));
                            }
                        } catch (NumberFormatException e) {
                            eval.record(i, "ROW-" + (i + 1), parts[0], val,
                                "Non-numeric " + parts[0] + " at row " + (i + 1));
                        }
                    }
                }
            }
        } else if (logic.startsWith("unique_within_file:")) {
            String col = logic.substring("unique_within_file:".length()).trim();
            Set<String> seen = new HashSet<>();
            for (int i = 0; i < rows.size(); i++) {
                String val = getCol(rows.get(i), col);
                if (val != null && !val.isEmpty() && !seen.add(val)) {
                    eval.record(i, "ROW-" + (i + 1), col, val,
                        "Duplicate " + col + "='" + val + "' at row " + (i + 1));
                }
            }
        } else if (logic.startsWith("iso_date:")) {
            String col = logic.substring("iso_date:".length()).trim();
            for (int i = 0; i < rows.size(); i++) {
                String val = getCol(rows.get(i), col);
                if (val != null && !val.isEmpty()) {
                    try {
                        LocalDate.parse(val);
                    } catch (Exception e) {
                        eval.record(i, "ROW-" + (i + 1), col, val,
                            "Invalid ISO date for " + col + "='" + val + "' at row " + (i + 1));
                    }
                }
            }
        }
        return eval;
    }

    private void checkRequiredColumns(List<Map<String, String>> rows, String[] cols, RuleEvaluation eval) {
        for (int i = 0; i < rows.size(); i++) {
            Map<String, String> row = rows.get(i);
            for (String col : cols) {
                String val = getCol(row, col.trim());
                if (val == null || val.isEmpty()) {
                    eval.record(i, "ROW-" + (i + 1), col.trim(), "",
                        "Missing mandatory field '" + col.trim() + "' at row " + (i + 1));
                }
            }
        }
    }

    private void checkDomainRequiredFields(List<Map<String, String>> rows, RuleEvaluation eval) {
        for (int i = 0; i < rows.size(); i++) {
            Map<String, String> row = rows.get(i);
            String domain = getCol(row, "risk_domain");
            if (domain == null || domain.isEmpty()) continue;
            String d = domain.toUpperCase(Locale.ROOT);
            String[] req;
            if ("RWA".equals(d)) {
                req = new String[]{"exposure_id", "risk_category", "exposure_type", "exposure_amount"};
            } else if ("LIQUIDITY".equals(d)) {
                req = new String[]{"hqla", "total_cash_outflows", "total_cash_inflows", "available_stable_funding", "required_stable_funding"};
            } else if ("CAPITAL".equals(d)) {
                req = new String[]{"cet1_capital", "additional_tier1_capital", "tier2_capital"};
            } else if ("LEVERAGE".equals(d)) {
                req = new String[]{"on_balance_sheet_exposure", "off_balance_sheet_exposure", "derivative_exposure", "sft_exposure"};
            } else {
                eval.record(i, "ROW-" + (i + 1), "risk_domain", domain,
                    "Unsupported risk_domain '" + domain + "' at row " + (i + 1));
                continue;
            }
            for (String c : req) {
                String v = getCol(row, c);
                if (v == null || v.isEmpty()) {
                    eval.record(i, "ROW-" + (i + 1), c, "",
                        "Missing " + d + " mandatory field '" + c + "' at row " + (i + 1));
                }
            }
        }
    }

    private String getCol(Map<String, String> row, String key) {
        String v = row.get(key);
        if (v != null) return v.trim();
        for (Map.Entry<String, String> entry : row.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue() == null ? null : entry.getValue().trim();
            }
        }
        return null;
    }

    private String defaultIfBlank(String v, String fallback) {
        return (v == null || v.trim().isEmpty()) ? fallback : v.trim();
    }

    private BigDecimal parseDec(String raw, BigDecimal fallback) {
        if (raw == null || raw.trim().isEmpty()) return fallback;
        return new BigDecimal(raw.trim());
    }

    private long parseLongOrDefault(String raw, long fallback) {
        if (raw == null || raw.trim().isEmpty()) return fallback;
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private BigDecimal getConfigDecimal(String moduleCode, String key, BigDecimal fallback) {
        Optional<SystemConfiguration> cfg = systemConfigDAO.findActiveByKey(moduleCode, key);
        if (cfg.isPresent()) {
            try {
                return new BigDecimal(cfg.get().getConfigValue().trim());
            } catch (NumberFormatException ignored) {
            }
        }
        return fallback;
    }

    private boolean getConfigBoolean(String moduleCode, String key, boolean fallback) {
        Optional<SystemConfiguration> cfg = systemConfigDAO.findActiveByKey(moduleCode, key);
        return cfg.map(c -> Boolean.parseBoolean(c.getConfigValue().trim())).orElse(fallback);
    }

    private void notifyDqBlocked(DqFile file, String reason) {
        for (User u : userDAO.findAll()) {
            if (!"ACTIVE".equalsIgnoreCase(u.getStatus())) continue;
            if ("dqa".equalsIgnoreCase(u.getRoleCode()) || "risk".equalsIgnoreCase(u.getRoleCode())) {
                UserNotification n = new UserNotification();
                n.setUserId(u.getUserId());
                n.setNotificationType("DQ_ALERT");
                n.setNotificationTitle("DQ Readiness Blocked: " + file.getFileName());
                n.setNotificationMessage(reason != null ? reason : "File blocked due to validation failures.");
                n.setPriority("HIGH");
                n.setRelatedEntityType("DQ_FILE");
                n.setRelatedEntityId(file.getFileId());
                notificationDAO.create(n);
            }
        }
    }

    private static final class RuleEvaluation {
        final Set<Integer> failedRows = new HashSet<>();
        String sampleRecordKey;
        String sampleField;
        String sampleBeforeValue;
        String sampleMessage;

        void record(int rowIndex, String recKey, String field, String beforeVal, String message) {
            failedRows.add(rowIndex);
            if (sampleMessage == null) {
                sampleRecordKey = recKey;
                sampleField = field;
                sampleBeforeValue = beforeVal;
                sampleMessage = message;
            }
        }
    }
}
