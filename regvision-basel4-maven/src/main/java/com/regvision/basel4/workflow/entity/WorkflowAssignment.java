package com.regvision.basel4.workflow.entity;

import java.time.OffsetDateTime;

public class WorkflowAssignment {
    private long assignmentId;
    private long workflowInstanceId;
    private long assignedRoleId;
    private long assignedUserId;
    private String assignmentStatus = "ASSIGNED";
    private Long reassignedFromAssignmentId;
    private String reassignmentReason;
    private OffsetDateTime assignedAt;
    private OffsetDateTime completedAt;
    private long createdBy;
    private OffsetDateTime createdAt;
    private long updatedBy;
    private OffsetDateTime updatedAt;

    public long getAssignmentId() { return assignmentId; }
    public void setAssignmentId(long assignmentId) { this.assignmentId = assignmentId; }
    public long getWorkflowInstanceId() { return workflowInstanceId; }
    public void setWorkflowInstanceId(long workflowInstanceId) { this.workflowInstanceId = workflowInstanceId; }
    public long getAssignedRoleId() { return assignedRoleId; }
    public void setAssignedRoleId(long assignedRoleId) { this.assignedRoleId = assignedRoleId; }
    public long getAssignedUserId() { return assignedUserId; }
    public void setAssignedUserId(long assignedUserId) { this.assignedUserId = assignedUserId; }
    public String getAssignmentStatus() { return assignmentStatus; }
    public void setAssignmentStatus(String assignmentStatus) { this.assignmentStatus = assignmentStatus; }
    public Long getReassignedFromAssignmentId() { return reassignedFromAssignmentId; }
    public void setReassignedFromAssignmentId(Long reassignedFromAssignmentId) { this.reassignedFromAssignmentId = reassignedFromAssignmentId; }
    public String getReassignmentReason() { return reassignmentReason; }
    public void setReassignmentReason(String reassignmentReason) { this.reassignmentReason = reassignmentReason; }
    public OffsetDateTime getAssignedAt() { return assignedAt; }
    public void setAssignedAt(OffsetDateTime assignedAt) { this.assignedAt = assignedAt; }
    public OffsetDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(OffsetDateTime completedAt) { this.completedAt = completedAt; }
    public long getCreatedBy() { return createdBy; }
    public void setCreatedBy(long createdBy) { this.createdBy = createdBy; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(long updatedBy) { this.updatedBy = updatedBy; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
