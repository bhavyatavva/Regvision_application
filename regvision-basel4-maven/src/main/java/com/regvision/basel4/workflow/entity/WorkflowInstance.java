package com.regvision.basel4.workflow.entity;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public class WorkflowInstance {
    private long workflowInstanceId;
    private long reportRequestId;
    private String workflowDefinitionCode = "BASEL_DAILY_REPORT";
    private int workflowVersion = 1;
    private String workflowStatus = "INITIATED";
    private long currentStageId;
    private long assignedRoleId;
    private Long assignedUserId;
    private LocalDate dueDate;
    private String remarks;
    private long createdBy;
    private OffsetDateTime createdAt;
    private long updatedBy;
    private OffsetDateTime updatedAt;

    // Transient display fields
    private String reportRequestCode;
    private String reportName;
    private Long latestReportId;
    private String latestReportCode;
    private String latestReportStatus;
    private String currentStageName;
    private int currentStageOrder;
    private String assignedRoleCode;
    private String assignedRoleName;
    private String assignedUserName;

    public long getWorkflowInstanceId() { return workflowInstanceId; }
    public void setWorkflowInstanceId(long workflowInstanceId) { this.workflowInstanceId = workflowInstanceId; }
    public long getReportRequestId() { return reportRequestId; }
    public void setReportRequestId(long reportRequestId) { this.reportRequestId = reportRequestId; }
    public String getWorkflowDefinitionCode() { return workflowDefinitionCode; }
    public void setWorkflowDefinitionCode(String workflowDefinitionCode) { this.workflowDefinitionCode = workflowDefinitionCode; }
    public int getWorkflowVersion() { return workflowVersion; }
    public void setWorkflowVersion(int workflowVersion) { this.workflowVersion = workflowVersion; }
    public String getWorkflowStatus() { return workflowStatus; }
    public void setWorkflowStatus(String workflowStatus) { this.workflowStatus = workflowStatus; }
    public long getCurrentStageId() { return currentStageId; }
    public void setCurrentStageId(long currentStageId) { this.currentStageId = currentStageId; }
    public long getAssignedRoleId() { return assignedRoleId; }
    public void setAssignedRoleId(long assignedRoleId) { this.assignedRoleId = assignedRoleId; }
    public Long getAssignedUserId() { return assignedUserId; }
    public void setAssignedUserId(Long assignedUserId) { this.assignedUserId = assignedUserId; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
    public long getCreatedBy() { return createdBy; }
    public void setCreatedBy(long createdBy) { this.createdBy = createdBy; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(long updatedBy) { this.updatedBy = updatedBy; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
    public String getReportRequestCode() { return reportRequestCode; }
    public void setReportRequestCode(String reportRequestCode) { this.reportRequestCode = reportRequestCode; }
    public String getReportName() { return reportName; }
    public void setReportName(String reportName) { this.reportName = reportName; }
    public Long getLatestReportId() { return latestReportId; }
    public void setLatestReportId(Long latestReportId) { this.latestReportId = latestReportId; }
    public String getLatestReportCode() { return latestReportCode; }
    public void setLatestReportCode(String latestReportCode) { this.latestReportCode = latestReportCode; }
    public String getLatestReportStatus() { return latestReportStatus; }
    public void setLatestReportStatus(String latestReportStatus) { this.latestReportStatus = latestReportStatus; }
    public String getCurrentStageName() { return currentStageName; }
    public void setCurrentStageName(String currentStageName) { this.currentStageName = currentStageName; }
    public int getCurrentStageOrder() { return currentStageOrder; }
    public void setCurrentStageOrder(int currentStageOrder) { this.currentStageOrder = currentStageOrder; }
    public String getAssignedRoleCode() { return assignedRoleCode; }
    public void setAssignedRoleCode(String assignedRoleCode) { this.assignedRoleCode = assignedRoleCode; }
    public String getAssignedRoleName() { return assignedRoleName; }
    public void setAssignedRoleName(String assignedRoleName) { this.assignedRoleName = assignedRoleName; }
    public String getAssignedUserName() { return assignedUserName; }
    public void setAssignedUserName(String assignedUserName) { this.assignedUserName = assignedUserName; }
}
