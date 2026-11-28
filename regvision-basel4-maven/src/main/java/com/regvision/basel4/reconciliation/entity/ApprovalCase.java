package com.regvision.basel4.reconciliation.entity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class ApprovalCase {
    private long approvalId;
    private long exceptionId;
    private long investigationId;
    private Long stageId;
    private String stageName;
    private Long assignedApproverId;
    private String decision;
    private Long decidedBy;
    private OffsetDateTime decidedAt;
    private String decisionComments;
    private String status;
    private long ownerUserId;
    private int evidenceCount;
    private String decisionHistory = "[]";
    private OffsetDateTime createdAt;

    // Transient display fields joined from EXCEPTION_MASTER / USERS
    private String riskCode;
    private String riskCategory;
    private String metricName;
    private BigDecimal variancePercentage;
    private String ownerName;
    private String assignedApproverName;
    private String exceptionStatus;
    private String investigationStatus;

    public ApprovalCase() {
    }

    public long getApprovalId() { return approvalId; }
    public void setApprovalId(long approvalId) { this.approvalId = approvalId; }

    public long getExceptionId() { return exceptionId; }
    public void setExceptionId(long exceptionId) { this.exceptionId = exceptionId; }

    public long getInvestigationId() { return investigationId; }
    public void setInvestigationId(long investigationId) { this.investigationId = investigationId; }

    public Long getStageId() { return stageId; }
    public void setStageId(Long stageId) { this.stageId = stageId; }

    public String getStageName() { return stageName; }
    public void setStageName(String stageName) { this.stageName = stageName; }

    public Long getAssignedApproverId() { return assignedApproverId; }
    public void setAssignedApproverId(Long assignedApproverId) { this.assignedApproverId = assignedApproverId; }

    public String getDecision() { return decision; }
    public void setDecision(String decision) { this.decision = decision; }

    public Long getDecidedBy() { return decidedBy; }
    public void setDecidedBy(Long decidedBy) { this.decidedBy = decidedBy; }

    public OffsetDateTime getDecidedAt() { return decidedAt; }
    public void setDecidedAt(OffsetDateTime decidedAt) { this.decidedAt = decidedAt; }

    public String getDecisionComments() { return decisionComments; }
    public void setDecisionComments(String decisionComments) { this.decisionComments = decisionComments; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public long getOwnerUserId() { return ownerUserId; }
    public void setOwnerUserId(long ownerUserId) { this.ownerUserId = ownerUserId; }

    public int getEvidenceCount() { return evidenceCount; }
    public void setEvidenceCount(int evidenceCount) { this.evidenceCount = evidenceCount; }

    public String getDecisionHistory() { return decisionHistory; }
    public void setDecisionHistory(String decisionHistory) { this.decisionHistory = decisionHistory; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    public String getRiskCode() { return riskCode; }
    public void setRiskCode(String riskCode) { this.riskCode = riskCode; }

    public String getRiskCategory() { return riskCategory; }
    public void setRiskCategory(String riskCategory) { this.riskCategory = riskCategory; }

    public String getMetricName() { return metricName; }
    public void setMetricName(String metricName) { this.metricName = metricName; }

    public BigDecimal getVariancePercentage() { return variancePercentage; }
    public void setVariancePercentage(BigDecimal variancePercentage) { this.variancePercentage = variancePercentage; }

    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }

    public String getAssignedApproverName() { return assignedApproverName; }
    public void setAssignedApproverName(String assignedApproverName) { this.assignedApproverName = assignedApproverName; }

    public String getExceptionStatus() { return exceptionStatus; }
    public void setExceptionStatus(String exceptionStatus) { this.exceptionStatus = exceptionStatus; }

    public String getInvestigationStatus() { return investigationStatus; }
    public void setInvestigationStatus(String investigationStatus) { this.investigationStatus = investigationStatus; }
}
