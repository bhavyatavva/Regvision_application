package com.regvision.basel4.validation.entity;

import java.time.OffsetDateTime;
import java.util.Objects;

public class DqFile {

    private Long fileId;
    private Long submissionId;
    private String feedName;
    private String sourceSystem;
    private String fileName;
    private Long recordCount;
    private OffsetDateTime receivedTimestamp;
    private String validationStatus;
    private String createdBy;
    private OffsetDateTime createdAt;

    public DqFile() {
    }

    public DqFile(
            Long fileId,
            Long submissionId,
            String feedName,
            String sourceSystem,
            String fileName,
            Long recordCount,
            OffsetDateTime receivedTimestamp,
            String validationStatus,
            String createdBy,
            OffsetDateTime createdAt) {
        this.fileId = fileId;
        this.submissionId = submissionId;
        this.feedName = feedName;
        this.sourceSystem = sourceSystem;
        this.fileName = fileName;
        this.recordCount = recordCount;
        this.receivedTimestamp = receivedTimestamp;
        this.validationStatus = validationStatus;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
    }

    public Long getFileId() {
        return fileId;
    }

    public void setFileId(Long fileId) {
        this.fileId = fileId;
    }

    public Long getSubmissionId() {
        return submissionId;
    }

    public void setSubmissionId(Long submissionId) {
        this.submissionId = submissionId;
    }

    public String getFeedName() {
        return feedName;
    }

    public void setFeedName(String feedName) {
        this.feedName = feedName;
    }

    public String getSourceSystem() {
        return sourceSystem;
    }

    public void setSourceSystem(String sourceSystem) {
        this.sourceSystem = sourceSystem;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public Long getRecordCount() {
        return recordCount;
    }

    public void setRecordCount(Long recordCount) {
        this.recordCount = recordCount;
    }

    public OffsetDateTime getReceivedTimestamp() {
        return receivedTimestamp;
    }

    public void setReceivedTimestamp(OffsetDateTime receivedTimestamp) {
        this.receivedTimestamp = receivedTimestamp;
    }

    public String getValidationStatus() {
        return validationStatus;
    }

    public void setValidationStatus(String validationStatus) {
        this.validationStatus = validationStatus;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DqFile)) {
            return false;
        }
        DqFile dqFile = (DqFile) o;
        if (fileId != null && dqFile.fileId != null) {
            return Objects.equals(fileId, dqFile.fileId);
        }
        return Objects.equals(submissionId, dqFile.submissionId);
    }

    @Override
    public int hashCode() {
        return fileId != null ? Objects.hash(fileId) : Objects.hash(submissionId);
    }

    @Override
    public String toString() {
        return "DqFile{"
            + "fileId=" + fileId
            + ", submissionId=" + submissionId
            + ", feedName='" + feedName + '''
            + ", sourceSystem='" + sourceSystem + '''
            + ", fileName='" + fileName + '''
            + ", recordCount=" + recordCount
            + ", receivedTimestamp=" + receivedTimestamp
            + ", validationStatus='" + validationStatus + '''
            + ", createdBy='" + createdBy + '''
            + ", createdAt=" + createdAt
            + '}';
    }
}
