package com.regvision.basel4.reporting.entity;

import java.time.OffsetDateTime;

public class ReportExport {
    private long exportId;
    private long reportId;
    private String exportType;
    private String exportFormat;
    private String fileChecksum;
    private String storageKey;
    private Long fileSizeBytes;
    private long exportedBy;
    private OffsetDateTime exportedAt;
    private String exportStatus;
    private String fileName;
    private String createdBy;
    private OffsetDateTime createdAt;

    // Transient
    private String exportedByName;

    public long getExportId() { return exportId; }
    public void setExportId(long exportId) { this.exportId = exportId; }
    public long getReportId() { return reportId; }
    public void setReportId(long reportId) { this.reportId = reportId; }
    public String getExportType() { return exportType; }
    public void setExportType(String exportType) { this.exportType = exportType; }
    public String getExportFormat() { return exportFormat; }
    public void setExportFormat(String exportFormat) { this.exportFormat = exportFormat; }
    public String getFileChecksum() { return fileChecksum; }
    public void setFileChecksum(String fileChecksum) { this.fileChecksum = fileChecksum; }
    public String getStorageKey() { return storageKey; }
    public void setStorageKey(String storageKey) { this.storageKey = storageKey; }
    public Long getFileSizeBytes() { return fileSizeBytes; }
    public void setFileSizeBytes(Long fileSizeBytes) { this.fileSizeBytes = fileSizeBytes; }
    public long getExportedBy() { return exportedBy; }
    public void setExportedBy(long exportedBy) { this.exportedBy = exportedBy; }
    public OffsetDateTime getExportedAt() { return exportedAt; }
    public void setExportedAt(OffsetDateTime exportedAt) { this.exportedAt = exportedAt; }
    public String getExportStatus() { return exportStatus; }
    public void setExportStatus(String exportStatus) { this.exportStatus = exportStatus; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public String getExportedByName() { return exportedByName; }
    public void setExportedByName(String exportedByName) { this.exportedByName = exportedByName; }
}
