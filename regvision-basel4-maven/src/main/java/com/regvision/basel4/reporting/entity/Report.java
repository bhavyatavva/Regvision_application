package com.regvision.basel4.reporting.entity;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public class Report {
    private long reportId;
    private long reportRequestId;
    private long bankId;
    private String reportCode;
    private int reportVersion = 1;
    private Long parentReportId;
    private boolean latestVersion = true;
    private String regenerationReason;
    private String reportName;
    private String reportType;
    private String bankName;
    private String templateCode;
    private String templateVersion;
    private String reportingPeriod;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private LocalDate businessDate;
    private String currencyCode;
    private String reportStatus = "DRAFT";
    private int totalRecords;
    private String failureMessage;
    private long generatedBy;
    private OffsetDateTime generatedAt;
    private OffsetDateTime archivedAt;
    private String createdBy;
    private OffsetDateTime createdAt;
    private Long updatedBy;
    private OffsetDateTime updatedAt;

    // Transient UI/display fields
    private String generatedByName;
    private String reportRequestCode;
    private String workflowStatus;
    private String currentStageName;
    private String currentOwnerRole;

    public long getReportId() { return reportId; }
    public void setReportId(long reportId) { this.reportId = reportId; }
    public long getReportRequestId() { return reportRequestId; }
    public void setReportRequestId(long reportRequestId) { this.reportRequestId = reportRequestId; }
    public long getBankId() { return bankId; }
    public void setBankId(long bankId) { this.bankId = bankId; }
    public String getReportCode() { return reportCode; }
    public void setReportCode(String reportCode) { this.reportCode = reportCode; }
    public int getReportVersion() { return reportVersion; }
    public void setReportVersion(int reportVersion) { this.reportVersion = reportVersion; }
    public Long getParentReportId() { return parentReportId; }
    public void setParentReportId(Long parentReportId) { this.parentReportId = parentReportId; }
    public boolean isLatestVersion() { return latestVersion; }
    public void setLatestVersion(boolean latestVersion) { this.latestVersion = latestVersion; }
    public String getRegenerationReason() { return regenerationReason; }
    public void setRegenerationReason(String regenerationReason) { this.regenerationReason = regenerationReason; }
    public String getReportName() { return reportName; }
    public void setReportName(String reportName) { this.reportName = reportName; }
    public String getReportType() { return reportType; }
    public void setReportType(String reportType) { this.reportType = reportType; }
    public String getBankName() { return bankName; }
    public void setBankName(String bankName) { this.bankName = bankName; }
    public String getTemplateCode() { return templateCode; }
    public void setTemplateCode(String templateCode) { this.templateCode = templateCode; }
    public String getTemplateVersion() { return templateVersion; }
    public void setTemplateVersion(String templateVersion) { this.templateVersion = templateVersion; }
    public String getReportingPeriod() { return reportingPeriod; }
    public void setReportingPeriod(String reportingPeriod) { this.reportingPeriod = reportingPeriod; }
    public LocalDate getPeriodStart() { return periodStart; }
    public void setPeriodStart(LocalDate periodStart) { this.periodStart = periodStart; }
    public LocalDate getPeriodEnd() { return periodEnd; }
    public void setPeriodEnd(LocalDate periodEnd) { this.periodEnd = periodEnd; }
    public LocalDate getBusinessDate() { return businessDate; }
    public void setBusinessDate(LocalDate businessDate) { this.businessDate = businessDate; }
    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }
    public String getReportStatus() { return reportStatus; }
    public void setReportStatus(String reportStatus) { this.reportStatus = reportStatus; }
    public int getTotalRecords() { return totalRecords; }
    public void setTotalRecords(int totalRecords) { this.totalRecords = totalRecords; }
    public String getFailureMessage() { return failureMessage; }
    public void setFailureMessage(String failureMessage) { this.failureMessage = failureMessage; }
    public long getGeneratedBy() { return generatedBy; }
    public void setGeneratedBy(long generatedBy) { this.generatedBy = generatedBy; }
    public OffsetDateTime getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(OffsetDateTime generatedAt) { this.generatedAt = generatedAt; }
    public OffsetDateTime getArchivedAt() { return archivedAt; }
    public void setArchivedAt(OffsetDateTime archivedAt) { this.archivedAt = archivedAt; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
    public String getGeneratedByName() { return generatedByName; }
    public void setGeneratedByName(String generatedByName) { this.generatedByName = generatedByName; }
    public String getReportRequestCode() { return reportRequestCode; }
    public void setReportRequestCode(String reportRequestCode) { this.reportRequestCode = reportRequestCode; }
    public String getWorkflowStatus() { return workflowStatus; }
    public void setWorkflowStatus(String workflowStatus) { this.workflowStatus = workflowStatus; }
    public String getCurrentStageName() { return currentStageName; }
    public void setCurrentStageName(String currentStageName) { this.currentStageName = currentStageName; }
    public String getCurrentOwnerRole() { return currentOwnerRole; }
    public void setCurrentOwnerRole(String currentOwnerRole) { this.currentOwnerRole = currentOwnerRole; }
}
