package com.regvision.basel4.queries.entity;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public class RegulatoryQuery {
    private long queryId;
    private String queryCode;
    private long reportRequestId;
    private long reportId;
    private long raisedByUserId;
    private long assignedToUserId;
    private String priority = "MEDIUM";
    private String queryDescription;
    private String status = "OPEN";
    private LocalDate raisedDate;
    private OffsetDateTime dueAt;
    private OffsetDateTime closedAt;
    private String resolutionSummary;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    private String createdBy;
    private Long updatedBy;

    // Transient display fields
    private String reportCode;
    private String reportName;
    private String raisedByName;
    private String assignedToName;
    private String assignedToRole;

    public long getQueryId() { return queryId; }
    public void setQueryId(long queryId) { this.queryId = queryId; }
    public String getQueryCode() { return queryCode; }
    public void setQueryCode(String queryCode) { this.queryCode = queryCode; }
    public long getReportRequestId() { return reportRequestId; }
    public void setReportRequestId(long reportRequestId) { this.reportRequestId = reportRequestId; }
    public long getReportId() { return reportId; }
    public void setReportId(long reportId) { this.reportId = reportId; }
    public long getRaisedByUserId() { return raisedByUserId; }
    public void setRaisedByUserId(long raisedByUserId) { this.raisedByUserId = raisedByUserId; }
    public long getAssignedToUserId() { return assignedToUserId; }
    public void setAssignedToUserId(long assignedToUserId) { this.assignedToUserId = assignedToUserId; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public String getQueryDescription() { return queryDescription; }
    public void setQueryDescription(String queryDescription) { this.queryDescription = queryDescription; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDate getRaisedDate() { return raisedDate; }
    public void setRaisedDate(LocalDate raisedDate) { this.raisedDate = raisedDate; }
    public OffsetDateTime getDueAt() { return dueAt; }
    public void setDueAt(OffsetDateTime dueAt) { this.dueAt = dueAt; }
    public OffsetDateTime getClosedAt() { return closedAt; }
    public void setClosedAt(OffsetDateTime closedAt) { this.closedAt = closedAt; }
    public String getResolutionSummary() { return resolutionSummary; }
    public void setResolutionSummary(String resolutionSummary) { this.resolutionSummary = resolutionSummary; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }
    public String getReportCode() { return reportCode; }
    public void setReportCode(String reportCode) { this.reportCode = reportCode; }
    public String getReportName() { return reportName; }
    public void setReportName(String reportName) { this.reportName = reportName; }
    public String getRaisedByName() { return raisedByName; }
    public void setRaisedByName(String raisedByName) { this.raisedByName = raisedByName; }
    public String getAssignedToName() { return assignedToName; }
    public void setAssignedToName(String assignedToName) { this.assignedToName = assignedToName; }
    public String getAssignedToRole() { return assignedToRole; }
    public void setAssignedToRole(String assignedToRole) { this.assignedToRole = assignedToRole; }
}
