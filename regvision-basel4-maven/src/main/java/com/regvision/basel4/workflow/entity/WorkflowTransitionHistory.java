package com.regvision.basel4.workflow.entity;

import java.time.OffsetDateTime;

public class WorkflowTransitionHistory {
    private long transitionId;
    private long workflowInstanceId;
    private long reportRequestId;
    private Long fromStageId;
    private Long toStageId;
    private String fromStatus;
    private String toStatus;
    private String transitionType;
    private String decision;
    private long actionBy;
    private String remarks;
    private OffsetDateTime transitionedAt;

    // Transient display fields
    private String fromStageName;
    private String toStageName;
    private String actionByName;

    public long getTransitionId() { return transitionId; }
    public void setTransitionId(long transitionId) { this.transitionId = transitionId; }
    public long getWorkflowInstanceId() { return workflowInstanceId; }
    public void setWorkflowInstanceId(long workflowInstanceId) { this.workflowInstanceId = workflowInstanceId; }
    public long getReportRequestId() { return reportRequestId; }
    public void setReportRequestId(long reportRequestId) { this.reportRequestId = reportRequestId; }
    public Long getFromStageId() { return fromStageId; }
    public void setFromStageId(Long fromStageId) { this.fromStageId = fromStageId; }
    public Long getToStageId() { return toStageId; }
    public void setToStageId(Long toStageId) { this.toStageId = toStageId; }
    public String getFromStatus() { return fromStatus; }
    public void setFromStatus(String fromStatus) { this.fromStatus = fromStatus; }
    public String getToStatus() { return toStatus; }
    public void setToStatus(String toStatus) { this.toStatus = toStatus; }
    public String getTransitionType() { return transitionType; }
    public void setTransitionType(String transitionType) { this.transitionType = transitionType; }
    public String getDecision() { return decision; }
    public void setDecision(String decision) { this.decision = decision; }
    public long getActionBy() { return actionBy; }
    public void setActionBy(long actionBy) { this.actionBy = actionBy; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
    public OffsetDateTime getTransitionedAt() { return transitionedAt; }
    public void setTransitionedAt(OffsetDateTime transitionedAt) { this.transitionedAt = transitionedAt; }
    public String getFromStageName() { return fromStageName; }
    public void setFromStageName(String fromStageName) { this.fromStageName = fromStageName; }
    public String getToStageName() { return toStageName; }
    public void setToStageName(String toStageName) { this.toStageName = toStageName; }
    public String getActionByName() { return actionByName; }
    public void setActionByName(String actionByName) { this.actionByName = actionByName; }
}
