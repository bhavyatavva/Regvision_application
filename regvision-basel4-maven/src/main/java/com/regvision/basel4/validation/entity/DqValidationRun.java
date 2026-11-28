package com.regvision.basel4.validation.entity;

import java.time.OffsetDateTime;
import java.util.Objects;

public class DqValidationRun {

    public enum RunStatus {
        PENDING,
        RUNNING,
        COMPLETED,
        PASSED,
        FAILED,
        CANCELLED;

        public static RunStatus fromValue(String value) {
            if (value == null) {
                return null;
            }
            return RunStatus.valueOf(value.trim().toUpperCase());
        }
    }

    private Long validationRunId;
    private Long fileId;
    private OffsetDateTime startTime;
    private OffsetDateTime endTime;
    private RunStatus runStatus;
    private Long recordsProcessed;
    private Long recordsPassed;
    private Long recordsFailed;
    private Long initiatedBy;
    private OffsetDateTime createdAt;

    public DqValidationRun() {
        this.recordsProcessed = 0L;
        this.recordsPassed = 0L;
        this.recordsFailed = 0L;
    }

    public DqValidationRun(
            Long validationRunId,
            Long fileId,
            OffsetDateTime startTime,
            OffsetDateTime endTime,
            RunStatus runStatus,
            Long recordsProcessed,
            Long recordsPassed,
            Long recordsFailed,
            Long initiatedBy,
            OffsetDateTime createdAt) {
        this.validationRunId = validationRunId;
        this.fileId = fileId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.runStatus = runStatus;
        this.recordsProcessed = recordsProcessed != null ? recordsProcessed : 0L;
        this.recordsPassed = recordsPassed != null ? recordsPassed : 0L;
        this.recordsFailed = recordsFailed != null ? recordsFailed : 0L;
        this.initiatedBy = initiatedBy;
        this.createdAt = createdAt;
    }

    public Long getValidationRunId() {
        return validationRunId;
    }

    public void setValidationRunId(Long validationRunId) {
        this.validationRunId = validationRunId;
    }

    public Long getFileId() {
        return fileId;
    }

    public void setFileId(Long fileId) {
        this.fileId = fileId;
    }

    public OffsetDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(OffsetDateTime startTime) {
        this.startTime = startTime;
    }

    public OffsetDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(OffsetDateTime endTime) {
        this.endTime = endTime;
    }

    public RunStatus getRunStatus() {
        return runStatus;
    }

    public void setRunStatus(RunStatus runStatus) {
        this.runStatus = runStatus;
    }

    public Long getRecordsProcessed() {
        return recordsProcessed;
    }

    public void setRecordsProcessed(Long recordsProcessed) {
        this.recordsProcessed = recordsProcessed;
    }

    public Long getRecordsPassed() {
        return recordsPassed;
    }

    public void setRecordsPassed(Long recordsPassed) {
        this.recordsPassed = recordsPassed;
    }

    public Long getRecordsFailed() {
        return recordsFailed;
    }

    public void setRecordsFailed(Long recordsFailed) {
        this.recordsFailed = recordsFailed;
    }

    public Long getInitiatedBy() {
        return initiatedBy;
    }

    public void setInitiatedBy(Long initiatedBy) {
        this.initiatedBy = initiatedBy;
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
        if (!(o instanceof DqValidationRun)) {
            return false;
        }
        DqValidationRun that = (DqValidationRun) o;
        return Objects.equals(validationRunId, that.validationRunId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(validationRunId);
    }

    @Override
    public String toString() {
        return "DqValidationRun{"
            + "validationRunId=" + validationRunId
            + ", fileId=" + fileId
            + ", startTime=" + startTime
            + ", endTime=" + endTime
            + ", runStatus=" + runStatus
            + ", recordsProcessed=" + recordsProcessed
            + ", recordsPassed=" + recordsPassed
            + ", recordsFailed=" + recordsFailed
            + ", initiatedBy=" + initiatedBy
            + ", createdAt=" + createdAt
            + '}';
    }
}
