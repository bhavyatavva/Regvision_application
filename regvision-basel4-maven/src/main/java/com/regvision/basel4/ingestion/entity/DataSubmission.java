package com.regvision.basel4.ingestion.entity;

import java.time.OffsetDateTime;
import java.util.Objects;

public class DataSubmission {

    public enum SubmissionType {
        INITIAL,
        INCREMENTAL,
        FULL_REFRESH,
        RESUBMISSION,
        CORRECTION,
        DELTA;

        public static SubmissionType fromValue(String value) {
            if (value == null) {
                return null;
            }
            return SubmissionType.valueOf(value.trim().toUpperCase());
        }
    }

    public enum Status {
        RECEIVED,
        VALIDATING,
        VALIDATED,
        VALIDATION_FAILED,
        READY,
        PROCESSED,
        REJECTED,
        ARCHIVED;

        public static Status fromValue(String value) {
            if (value == null) {
                return null;
            }
            return Status.valueOf(value.trim().toUpperCase());
        }
    }

    private Long submissionId;
    private Long feedId;
    private String idempotencyKey;
    private String fileChecksum;
    private SubmissionType submissionType;
    private String fileName;
    private String sourceFileName;
    private Long sourceRecordCount;
    private String reportingPeriod;
    private OffsetDateTime submissionTime;
    private Status status;
    private String createdBy;

    public DataSubmission() {
    }

    public DataSubmission(
            Long submissionId,
            Long feedId,
            String idempotencyKey,
            String fileChecksum,
            SubmissionType submissionType,
            String fileName,
            String sourceFileName,
            Long sourceRecordCount,
            String reportingPeriod,
            OffsetDateTime submissionTime,
            Status status,
            String createdBy) {
        this.submissionId = submissionId;
        this.feedId = feedId;
        this.idempotencyKey = idempotencyKey;
        this.fileChecksum = fileChecksum;
        this.submissionType = submissionType;
        this.fileName = fileName;
        this.sourceFileName = sourceFileName;
        this.sourceRecordCount = sourceRecordCount;
        this.reportingPeriod = reportingPeriod;
        this.submissionTime = submissionTime;
        this.status = status;
        this.createdBy = createdBy;
    }

    public Long getSubmissionId() {
        return submissionId;
    }

    public void setSubmissionId(Long submissionId) {
        this.submissionId = submissionId;
    }

    public Long getFeedId() {
        return feedId;
    }

    public void setFeedId(Long feedId) {
        this.feedId = feedId;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    public String getFileChecksum() {
        return fileChecksum;
    }

    public void setFileChecksum(String fileChecksum) {
        this.fileChecksum = fileChecksum;
    }

    public SubmissionType getSubmissionType() {
        return submissionType;
    }

    public void setSubmissionType(SubmissionType submissionType) {
        this.submissionType = submissionType;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getSourceFileName() {
        return sourceFileName;
    }

    public void setSourceFileName(String sourceFileName) {
        this.sourceFileName = sourceFileName;
    }

    public Long getSourceRecordCount() {
        return sourceRecordCount;
    }

    public void setSourceRecordCount(Long sourceRecordCount) {
        this.sourceRecordCount = sourceRecordCount;
    }

    public String getReportingPeriod() {
        return reportingPeriod;
    }

    public void setReportingPeriod(String reportingPeriod) {
        this.reportingPeriod = reportingPeriod;
    }

    public OffsetDateTime getSubmissionTime() {
        return submissionTime;
    }

    public void setSubmissionTime(OffsetDateTime submissionTime) {
        this.submissionTime = submissionTime;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DataSubmission)) {
            return false;
        }
        DataSubmission that = (DataSubmission) o;
        if (submissionId != null && that.submissionId != null) {
            return Objects.equals(submissionId, that.submissionId);
        }
        return Objects.equals(feedId, that.feedId)
            && Objects.equals(idempotencyKey, that.idempotencyKey);
    }

    @Override
    public int hashCode() {
        return submissionId != null
            ? Objects.hash(submissionId)
            : Objects.hash(feedId, idempotencyKey);
    }

    @Override
    public String toString() {
        return "DataSubmission{"
            + "submissionId=" + submissionId
            + ", feedId=" + feedId
            + ", idempotencyKey='" + idempotencyKey + '''
            + ", fileChecksum='" + fileChecksum + '''
            + ", submissionType=" + submissionType
            + ", fileName='" + fileName + '''
            + ", sourceFileName='" + sourceFileName + '''
            + ", sourceRecordCount=" + sourceRecordCount
            + ", reportingPeriod='" + reportingPeriod + '''
            + ", submissionTime=" + submissionTime
            + ", status=" + status
            + ", createdBy='" + createdBy + '''
            + '}';
    }
}
