package com.regvision.basel4.workflow.entity;

import java.time.OffsetDateTime;

public class WorkflowApproval {
    private long approvalId;
    private long workflowInstanceId;
    private long reportRequestId;
    private long stageId;
    private int sequenceNo;
    private Long assignedTo;
    private String decision;
    private Long decidedBy;
    private OffsetDateTime decidedAt;
    private String comments;
    private String status = "PENDING";
    private long createdBy;
    private OffsetDateTime createdAt;
    private long updatedBy;
    private OffsetDateTime updatedAt;

    // Transient display fields
    private String stageName;
    private int stageOrder;
    private String roleCode;
    private String roleName;
    private String decidedByName;

    public long getApprovalId() { return approvalId; }
    public void setApprovalId(long approvalId) { this.approvalId = approvalId; }
    public long getWorkflowInstanceId() { return workflowInstanceId; }
    public void setWorkflowInstanceId(long workflowInstanceId) { this.workflowInstanceId = workflowInstanceId; }
    public long getReportRequestId() { return reportRequestId; }
    public void setReportRequestId(long reportRequestId) { this.reportRequestId = reportRequestId; }
    public long getStageId() { return stageId; }
    public void setStageId(long stageId) { this.stageId = stageId; }
    public int getSequenceNo() { return sequenceNo; }
    public void setSequenceNo(int sequenceNo) { this.sequenceNo = sequenceNo; }
    public Long getAssignedTo() { return assignedTo; }
    public void setAssignedTo(Long assignedTo) { this.assignedTo = assignedTo; }
    public String getDecision() { return decision; }
    public void setDecision(String decision) { this.decision = decision; }
    public Long getDecidedBy() { return decidedBy; }
    public void setDecidedBy(Long decidedBy) { this.decidedBy = decidedBy; }
    public OffsetDateTime getDecidedAt() { return decidedAt; }
    public void setDecidedAt(OffsetDateTime decidedAt) { this.decidedAt = decidedAt; }
    public String getComments() { return comments; }
    public void setComments(String comments) { this.comments = comments; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public long getCreatedBy() { return createdBy; }
    public void setCreatedBy(long createdBy) { this.createdBy = createdBy; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(long updatedBy) { this.updatedBy = updatedBy; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
    public String getStageName() { return stageName; }
    public void setStageName(String stageName) { this.stageName = stageName; }
    public int getStageOrder() { return stageOrder; }
    public void setStageOrder(int stageOrder) { this.stageOrder = stageOrder; }
    public String getRoleCode() { return roleCode; }
    public void setRoleCode(String roleCode) { this.roleCode = roleCode; }
    public String getRoleName() { return roleName; }
    public void setRoleName(String roleName) { this.roleName = roleName; }
    public String getDecidedByName() { return decidedByName; }
    public void setDecidedByName(String decidedByName) { this.decidedByName = decidedByName; }
}
