package com.regvision.basel4.reconciliation.entity;

import java.time.OffsetDateTime;

public class EvidenceDocument {
    private long evidenceId;
    private String documentPurpose = "EVIDENCE";
    private Long investigationId;
    private Long exceptionId;
    private Long reportId;
    private Long queryId;
    private Long reportRequestId;
    private String documentName;
    private String documentType;
    private int versionNo = 1;
    private String checksum;
    private String mimeType;
    private Long fileSize;
    private String accessClassification = "RESTRICTED_INTERNAL";
    private String storageBucket;
    private String filePath;
    private String storageKey;
    private String lifecycleStatus = "ACTIVE";
    private long uploadedBy;
    private OffsetDateTime uploadedAt;
    private String verificationStatus = "PENDING";
    private Long verifiedBy;
    private OffsetDateTime verifiedAt;
    private String createdBy;
    private OffsetDateTime createdAt;

    // Transient UI helpers joined from INVESTIGATION_CASE / USERS
    private Long relatedExceptionId;
    private String uploadedByName;
    private String verifiedByName;

    public EvidenceDocument() {
    }

    public long getEvidenceId() { return evidenceId; }
    public void setEvidenceId(long evidenceId) { this.evidenceId = evidenceId; }

    public String getDocumentPurpose() { return documentPurpose; }
    public void setDocumentPurpose(String documentPurpose) { this.documentPurpose = documentPurpose; }

    public Long getInvestigationId() { return investigationId; }
    public void setInvestigationId(Long investigationId) { this.investigationId = investigationId; }

    public Long getExceptionId() { return exceptionId; }
    public void setExceptionId(Long exceptionId) { this.exceptionId = exceptionId; }

    public Long getReportId() { return reportId; }
    public void setReportId(Long reportId) { this.reportId = reportId; }

    public Long getQueryId() { return queryId; }
    public void setQueryId(Long queryId) { this.queryId = queryId; }

    public Long getReportRequestId() { return reportRequestId; }
    public void setReportRequestId(Long reportRequestId) { this.reportRequestId = reportRequestId; }

    public String getDocumentName() { return documentName; }
    public void setDocumentName(String documentName) { this.documentName = documentName; }

    public String getDocumentType() { return documentType; }
    public void setDocumentType(String documentType) { this.documentType = documentType; }

    public int getVersionNo() { return versionNo; }
    public void setVersionNo(int versionNo) { this.versionNo = versionNo; }

    public String getChecksum() { return checksum; }
    public void setChecksum(String checksum) { this.checksum = checksum; }

    public String getMimeType() { return mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType; }

    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }

    public String getAccessClassification() { return accessClassification; }
    public void setAccessClassification(String accessClassification) { this.accessClassification = accessClassification; }

    public String getStorageBucket() { return storageBucket; }
    public void setStorageBucket(String storageBucket) { this.storageBucket = storageBucket; }

    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }

    public String getStorageKey() { return storageKey; }
    public void setStorageKey(String storageKey) { this.storageKey = storageKey; }

    public String getLifecycleStatus() { return lifecycleStatus; }
    public void setLifecycleStatus(String lifecycleStatus) { this.lifecycleStatus = lifecycleStatus; }

    public long getUploadedBy() { return uploadedBy; }
    public void setUploadedBy(long uploadedBy) { this.uploadedBy = uploadedBy; }

    public OffsetDateTime getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(OffsetDateTime uploadedAt) { this.uploadedAt = uploadedAt; }

    public String getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(String verificationStatus) { this.verificationStatus = verificationStatus; }

    public Long getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(Long verifiedBy) { this.verifiedBy = verifiedBy; }

    public OffsetDateTime getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(OffsetDateTime verifiedAt) { this.verifiedAt = verifiedAt; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    public Long getRelatedExceptionId() { return relatedExceptionId; }
    public void setRelatedExceptionId(Long relatedExceptionId) { this.relatedExceptionId = relatedExceptionId; }

    public String getUploadedByName() { return uploadedByName; }
    public void setUploadedByName(String uploadedByName) { this.uploadedByName = uploadedByName; }

    public String getVerifiedByName() { return verifiedByName; }
    public void setVerifiedByName(String verifiedByName) { this.verifiedByName = verifiedByName; }
}
