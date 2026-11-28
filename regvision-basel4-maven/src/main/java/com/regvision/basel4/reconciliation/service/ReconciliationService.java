package com.regvision.basel4.reconciliation.service;

import com.regvision.basel4.common.dto.SessionUser;

import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public interface ReconciliationService {
    List<Map<String, Object>> listLatestReconciliations(String riskCategory, String reportingPeriod);
    List<Map<String, Object>> runRiskReconciliation(SessionUser actor, String reportingPeriod, String riskCategory,
                                                    BigDecimal tolerancePct, String ip);
    void resetReconciliations(SessionUser actor, String ip);

    List<Map<String, Object>> listVariances(String riskType);
    List<Map<String, Object>> runVarianceAnalysis(SessionUser actor, String reportingPeriod, String riskType,
                                                  BigDecimal thresholdPct, String ip);

    List<Map<String, Object>> listExceptions();
    Map<String, Object> importExceptionsFromVariance(SessionUser actor, String ip);
    Map<String, Object> assignException(SessionUser actor, long exceptionId, String ownerValue, String ip);
    void deleteException(SessionUser actor, long exceptionId, String ip);

    List<Map<String, Object>> listRootCauses();
    List<Map<String, Object>> listInvestigations();
    Map<String, Object> importInvestigationsFromAssigned(SessionUser actor, String ip);
    Map<String, Object> saveRootCause(SessionUser actor, long investigationId, Long rootCauseId, String rootCauseType,
                                      String rootCauseDescription, String correctiveAction, String ip);
    Map<String, Object> submitInvestigationForVerification(SessionUser actor, long investigationId, String ip);

    List<Map<String, Object>> listEvidence(String status, String search);
    Map<String, Object> uploadEvidence(SessionUser actor, long investigationId, String documentName,
                                       String documentType, String description, String mimeType,
                                       long fileSize, InputStream fileStream, String ip);
    Map<String, Object> verifyEvidence(SessionUser actor, long evidenceId, String ip);
    Map<String, Object> rejectEvidence(SessionUser actor, long evidenceId, String reason, String ip);
    void deleteEvidence(SessionUser actor, long evidenceId, String ip);
    EvidenceDownload getEvidenceDownload(long evidenceId);

    List<Map<String, Object>> listApprovalCases();
    Map<String, Object> refreshApprovalCases(SessionUser actor, String ip);
    Map<String, Object> recordApprovalDecision(SessionUser actor, long approvalId, String stageName,
                                               String decision, String approverValue, String comments, String ip);
    Map<String, Object> confirmExceptionClosure(SessionUser actor, long approvalId, boolean controlsVerified,
                                                String comments, String ip);

    List<Map<String, Object>> listAssignableUsers();
    List<Map<String, Object>> listAuditLogs(String moduleFilter, String typeFilter, String search);

    final class EvidenceDownload {
        private final Path filePath;
        private final String fileName;
        private final String mimeType;

        public EvidenceDownload(Path filePath, String fileName, String mimeType) {
            this.filePath = filePath;
            this.fileName = fileName;
            this.mimeType = mimeType;
        }

        public Path getFilePath() { return filePath; }
        public String getFileName() { return fileName; }
        public String getMimeType() { return mimeType; }
    }
}
