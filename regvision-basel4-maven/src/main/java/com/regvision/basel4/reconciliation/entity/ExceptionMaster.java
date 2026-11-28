package com.regvision.basel4.reconciliation.entity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class ExceptionMaster {
    private long exceptionId;
    private long ownerUserId;
    private Long assignedTo;
    private Long varianceDetailId;
    private Long reconciliationId;
    private Long submissionId;
    private boolean allowMultipleSources = true;
    private long riskId;
    private String exceptionType;
    private String metricName;
    private String riskCategory;
    private BigDecimal variancePercentage;
    private String severity;
    private String status;
    private String investigationNotes;
    private String rootCause;
    private String remediationPlan;
    private String closureSummary;
    private OffsetDateTime dueAt;
    private OffsetDateTime resolvedAt;
    private OffsetDateTime createdAt;
    private Long closureId;
    private Long closureApprovalId;
    private String controlsVerified;
    private String closureComments;
    private Long closedBy;
    private OffsetDateTime closedAt;

    // Transient display helpers
    private String riskCode;
    private String ownerName;
    private String assignedToName;
    private BigDecimal currentValue;
    private BigDecimal previousValue;

    public ExceptionMaster() {
    }

    public long getExceptionId() { return exceptionId; }
    public void setExceptionId(long exceptionId) { this.exceptionId = exceptionId; }

    public long getOwnerUserId() { return ownerUserId; }
    public void setOwnerUserId(long ownerUserId) { this.ownerUserId = ownerUserId; }

    public Long getAssignedTo() { return assignedTo; }
    public void setAssignedTo(Long assignedTo) { this.assignedTo = assignedTo; }

    public Long getVarianceDetailId() { return varianceDetailId; }
    public void setVarianceDetailId(Long varianceDetailId) { this.varianceDetailId = varianceDetailId; }

    public Long getReconciliationId() { return reconciliationId; }
    public void setReconciliationId(Long reconciliationId) { this.reconciliationId = reconciliationId; }

    public Long getSubmissionId() { return submissionId; }
    public void setSubmissionId(Long submissionId) { this.submissionId = submissionId; }

    public boolean isAllowMultipleSources() { return allowMultipleSources; }
    public void setAllowMultipleSources(boolean allowMultipleSources) { this.allowMultipleSources = allowMultipleSources; }

    public long getRiskId() { return riskId; }
    public void setRiskId(long riskId) { this.riskId = riskId; }

    public String getExceptionType() { return exceptionType; }
    public void setExceptionType(String exceptionType) { this.exceptionType = exceptionType; }

    public String getMetricName() { return metricName; }
    public void setMetricName(String metricName) { this.metricName = metricName; }

    public String getRiskCategory() { return riskCategory; }
    public void setRiskCategory(String riskCategory) { this.riskCategory = riskCategory; }

    public BigDecimal getVariancePercentage() { return variancePercentage; }
    public void setVariancePercentage(BigDecimal variancePercentage) { this.variancePercentage = variancePercentage; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getInvestigationNotes() { return investigationNotes; }
    public void setInvestigationNotes(String investigationNotes) { this.investigationNotes = investigationNotes; }

    public String getRootCause() { return rootCause; }
    public void setRootCause(String rootCause) { this.rootCause = rootCause; }

    public String getRemediationPlan() { return remediationPlan; }
    public void setRemediationPlan(String remediationPlan) { this.remediationPlan = remediationPlan; }

    public String getClosureSummary() { return closureSummary; }
    public void setClosureSummary(String closureSummary) { this.closureSummary = closureSummary; }

    public OffsetDateTime getDueAt() { return dueAt; }
    public void setDueAt(OffsetDateTime dueAt) { this.dueAt = dueAt; }

    public OffsetDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(OffsetDateTime resolvedAt) { this.resolvedAt = resolvedAt; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    public Long getClosureId() { return closureId; }
    public void setClosureId(Long closureId) { this.closureId = closureId; }

    public Long getClosureApprovalId() { return closureApprovalId; }
    public void setClosureApprovalId(Long closureApprovalId) { this.closureApprovalId = closureApprovalId; }

    public String getControlsVerified() { return controlsVerified; }
    public void setControlsVerified(String controlsVerified) { this.controlsVerified = controlsVerified; }

    public String getClosureComments() { return closureComments; }
    public void setClosureComments(String closureComments) { this.closureComments = closureComments; }

    public Long getClosedBy() { return closedBy; }
    public void setClosedBy(Long closedBy) { this.closedBy = closedBy; }

    public OffsetDateTime getClosedAt() { return closedAt; }
    public void setClosedAt(OffsetDateTime closedAt) { this.closedAt = closedAt; }

    public String getRiskCode() { return riskCode; }
    public void setRiskCode(String riskCode) { this.riskCode = riskCode; }

    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }

    public String getAssignedToName() { return assignedToName; }
    public void setAssignedToName(String assignedToName) { this.assignedToName = assignedToName; }

    public BigDecimal getCurrentValue() { return currentValue; }
    public void setCurrentValue(BigDecimal currentValue) { this.currentValue = currentValue; }

    public BigDecimal getPreviousValue() { return previousValue; }
    public void setPreviousValue(BigDecimal previousValue) { this.previousValue = previousValue; }
}
