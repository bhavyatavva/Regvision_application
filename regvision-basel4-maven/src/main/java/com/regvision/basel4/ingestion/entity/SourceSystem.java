package com.regvision.basel4.ingestion.entity;

import java.time.OffsetDateTime;
import java.util.Objects;

public class SourceSystem {

    public enum SourceType {
        CORE_BANKING,
        TREASURY,
        RISK_ENGINE,
        GL_LEDGER,
        DATA_WAREHOUSE,
        EXTERNAL_VENDOR;

        public static SourceType fromValue(String value) {
            if (value == null) {
                return null;
            }
            return SourceType.valueOf(value.trim().toUpperCase());
        }
    }

    public enum SubmissionChannel {
        SFTP,
        REST_API,
        KAFKA,
        OBJECT_STORAGE,
        MANUAL_UPLOAD,
        BATCH_ETL;

        public static SubmissionChannel fromValue(String value) {
            if (value == null) {
                return null;
            }
            return SubmissionChannel.valueOf(value.trim().toUpperCase());
        }
    }

    public enum Status {
        ACTIVE,
        INACTIVE;

        public static Status fromValue(String value) {
            if (value == null) {
                return null;
            }
            return Status.valueOf(value.trim().toUpperCase());
        }
    }

    private Long sourceId;
    private Long bankId;
    private String sourceCode;
    private String sourceName;
    private SourceType sourceType;
    private SubmissionChannel submissionChannel;
    private Status status;
    private OffsetDateTime createdAt;
    private String createdBy;

    public SourceSystem() {
        this.status = Status.ACTIVE;
    }

    public SourceSystem(
            Long sourceId,
            Long bankId,
            String sourceCode,
            String sourceName,
            SourceType sourceType,
            SubmissionChannel submissionChannel,
            Status status,
            OffsetDateTime createdAt,
            String createdBy) {
        this.sourceId = sourceId;
        this.bankId = bankId;
        this.sourceCode = sourceCode;
        this.sourceName = sourceName;
        this.sourceType = sourceType;
        this.submissionChannel = submissionChannel;
        this.status = status != null ? status : Status.ACTIVE;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
    }

    public Long getSourceId() {
        return sourceId;
    }

    public void setSourceId(Long sourceId) {
        this.sourceId = sourceId;
    }

    public Long getBankId() {
        return bankId;
    }

    public void setBankId(Long bankId) {
        this.bankId = bankId;
    }

    public String getSourceCode() {
        return sourceCode;
    }

    public void setSourceCode(String sourceCode) {
        this.sourceCode = sourceCode;
    }

    public String getSourceName() {
        return sourceName;
    }

    public void setSourceName(String sourceName) {
        this.sourceName = sourceName;
    }

    public SourceType getSourceType() {
        return sourceType;
    }

    public void setSourceType(SourceType sourceType) {
        this.sourceType = sourceType;
    }

    public SubmissionChannel getSubmissionChannel() {
        return submissionChannel;
    }

    public void setSubmissionChannel(SubmissionChannel submissionChannel) {
        this.submissionChannel = submissionChannel;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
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
        if (!(o instanceof SourceSystem)) {
            return false;
        }
        SourceSystem that = (SourceSystem) o;
        if (sourceId != null && that.sourceId != null) {
            return Objects.equals(sourceId, that.sourceId);
        }
        return Objects.equals(sourceCode, that.sourceCode);
    }

    @Override
    public int hashCode() {
        return sourceId != null ? Objects.hash(sourceId) : Objects.hash(sourceCode);
    }

    @Override
    public String toString() {
        return "SourceSystem{"
            + "sourceId=" + sourceId
            + ", bankId=" + bankId
            + ", sourceCode='" + sourceCode + '''
            + ", sourceName='" + sourceName + '''
            + ", sourceType=" + sourceType
            + ", submissionChannel=" + submissionChannel
            + ", status=" + status
            + ", createdAt=" + createdAt
            + ", createdBy='" + createdBy + '''
            + '}';
    }
}
