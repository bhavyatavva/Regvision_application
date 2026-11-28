package com.regvision.basel4.ingestion.entity;

import java.time.OffsetDateTime;
import java.util.Objects;

public class IngestionScheduleRun {

    public enum RunStatus {
        PENDING,
        RUNNING,
        SUCCESS,
        COMPLETED,
        FAILED,
        SKIPPED,
        DELAYED;

        public static RunStatus fromValue(String value) {
            if (value == null) {
                return null;
            }
            return RunStatus.valueOf(value.trim().toUpperCase());
        }
    }

    private Long scheduleRunId;
    private Long scheduleId;
    private Long feedId;
    private Long submissionId;
    private OffsetDateTime expectedAt;
    private OffsetDateTime startedAt;
    private OffsetDateTime completedAt;
    private RunStatus runStatus;
    private String errorMessage;
    private String createdBy;
    private OffsetDateTime createdAt;
    private Long updatedBy;
    private OffsetDateTime updatedAt;

    public IngestionScheduleRun() {
        this.runStatus = RunStatus.PENDING;
    }

    public IngestionScheduleRun(
            Long scheduleRunId,
            Long scheduleId,
            Long feedId,
            Long submissionId,
            OffsetDateTime expectedAt,
            OffsetDateTime startedAt,
            OffsetDateTime completedAt,
            RunStatus runStatus,
            String errorMessage,
            String createdBy,
            OffsetDateTime createdAt,
            Long updatedBy,
            OffsetDateTime updatedAt) {
        this.scheduleRunId = scheduleRunId;
        this.scheduleId = scheduleId;
        this.feedId = feedId;
        this.submissionId = submissionId;
        this.expectedAt = expectedAt;
        this.startedAt = startedAt;
        this.completedAt = completedAt;
        this.runStatus = runStatus != null ? runStatus : RunStatus.PENDING;
        this.errorMessage = errorMessage;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
        this.updatedBy = updatedBy;
        this.updatedAt = updatedAt;
    }

    public Long getScheduleRunId() {
        return scheduleRunId;
    }

    public void setScheduleRunId(Long scheduleRunId) {
        this.scheduleRunId = scheduleRunId;
    }

    public Long getScheduleId() {
        return scheduleId;
    }

    public void setScheduleId(Long scheduleId) {
        this.scheduleId = scheduleId;
    }

    public Long getFeedId() {
        return feedId;
    }

    public void setFeedId(Long feedId) {
        this.feedId = feedId;
    }

    public Long getSubmissionId() {
        return submissionId;
    }

    public void setSubmissionId(Long submissionId) {
        this.submissionId = submissionId;
    }

    public OffsetDateTime getExpectedAt() {
        return expectedAt;
    }

    public void setExpectedAt(OffsetDateTime expectedAt) {
        this.expectedAt = expectedAt;
    }

    public OffsetDateTime getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(OffsetDateTime startedAt) {
        this.startedAt = startedAt;
    }

    public OffsetDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(OffsetDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public RunStatus getRunStatus() {
        return runStatus;
    }

    public void setRunStatus(RunStatus runStatus) {
        this.runStatus = runStatus;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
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

    public Long getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(Long updatedBy) {
        this.updatedBy = updatedBy;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(OffsetDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof IngestionScheduleRun)) {
            return false;
        }
        IngestionScheduleRun that = (IngestionScheduleRun) o;
        return Objects.equals(scheduleRunId, that.scheduleRunId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(scheduleRunId);
    }

    @Override
    public String toString() {
        return "IngestionScheduleRun{"
            + "scheduleRunId=" + scheduleRunId
            + ", scheduleId=" + scheduleId
            + ", feedId=" + feedId
            + ", submissionId=" + submissionId
            + ", expectedAt=" + expectedAt
            + ", startedAt=" + startedAt
            + ", completedAt=" + completedAt
            + ", runStatus=" + runStatus
            + ", errorMessage='" + errorMessage + '''
            + ", createdBy='" + createdBy + '''
            + ", createdAt=" + createdAt
            + ", updatedBy=" + updatedBy
            + ", updatedAt=" + updatedAt
            + '}';
    }
}
