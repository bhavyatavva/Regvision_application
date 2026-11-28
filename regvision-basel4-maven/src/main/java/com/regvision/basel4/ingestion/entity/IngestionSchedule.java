package com.regvision.basel4.ingestion.entity;

import java.time.OffsetDateTime;
import java.util.Objects;

public class IngestionSchedule {

    public enum ScheduleStatus {
        ACTIVE,
        INACTIVE,
        PAUSED;

        public static ScheduleStatus fromValue(String value) {
            if (value == null) {
                return null;
            }
            return ScheduleStatus.valueOf(value.trim().toUpperCase());
        }
    }

    private Long scheduleId;
    private Long feedId;
    private Long scheduleRunId;
    private String scheduleExpression;
    private String timeZone;
    private OffsetDateTime nextExpectedAt;
    private OffsetDateTime lastRunAt;
    private ScheduleStatus status;
    private String createdBy;
    private OffsetDateTime createdAt;
    private Long updatedBy;
    private OffsetDateTime updatedAt;

    public IngestionSchedule() {
        this.timeZone = "UTC";
        this.status = ScheduleStatus.ACTIVE;
    }

    public IngestionSchedule(
            Long scheduleId,
            Long feedId,
            Long scheduleRunId,
            String scheduleExpression,
            String timeZone,
            OffsetDateTime nextExpectedAt,
            OffsetDateTime lastRunAt,
            ScheduleStatus status,
            String createdBy,
            OffsetDateTime createdAt,
            Long updatedBy,
            OffsetDateTime updatedAt) {
        this.scheduleId = scheduleId;
        this.feedId = feedId;
        this.scheduleRunId = scheduleRunId;
        this.scheduleExpression = scheduleExpression;
        this.timeZone = (timeZone != null && !timeZone.trim().isEmpty()) ? timeZone : "UTC";
        this.nextExpectedAt = nextExpectedAt;
        this.lastRunAt = lastRunAt;
        this.status = status != null ? status : ScheduleStatus.ACTIVE;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
        this.updatedBy = updatedBy;
        this.updatedAt = updatedAt;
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

    public Long getScheduleRunId() {
        return scheduleRunId;
    }

    public void setScheduleRunId(Long scheduleRunId) {
        this.scheduleRunId = scheduleRunId;
    }

    public String getScheduleExpression() {
        return scheduleExpression;
    }

    public void setScheduleExpression(String scheduleExpression) {
        this.scheduleExpression = scheduleExpression;
    }

    public String getTimeZone() {
        return timeZone;
    }

    public void setTimeZone(String timeZone) {
        this.timeZone = timeZone;
    }

    public OffsetDateTime getNextExpectedAt() {
        return nextExpectedAt;
    }

    public void setNextExpectedAt(OffsetDateTime nextExpectedAt) {
        this.nextExpectedAt = nextExpectedAt;
    }

    public OffsetDateTime getLastRunAt() {
        return lastRunAt;
    }

    public void setLastRunAt(OffsetDateTime lastRunAt) {
        this.lastRunAt = lastRunAt;
    }

    public ScheduleStatus getStatus() {
        return status;
    }

    public void setStatus(ScheduleStatus status) {
        this.status = status;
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
        if (!(o instanceof IngestionSchedule)) {
            return false;
        }
        IngestionSchedule that = (IngestionSchedule) o;
        if (scheduleId != null && that.scheduleId != null) {
            return Objects.equals(scheduleId, that.scheduleId);
        }
        return Objects.equals(feedId, that.feedId)
            && Objects.equals(scheduleExpression, that.scheduleExpression);
    }

    @Override
    public int hashCode() {
        return scheduleId != null
            ? Objects.hash(scheduleId)
            : Objects.hash(feedId, scheduleExpression);
    }

    @Override
    public String toString() {
        return "IngestionSchedule{"
            + "scheduleId=" + scheduleId
            + ", feedId=" + feedId
            + ", scheduleRunId=" + scheduleRunId
            + ", scheduleExpression='" + scheduleExpression + '''
            + ", timeZone='" + timeZone + '''
            + ", nextExpectedAt=" + nextExpectedAt
            + ", lastRunAt=" + lastRunAt
            + ", status=" + status
            + ", createdBy='" + createdBy + '''
            + ", createdAt=" + createdAt
            + ", updatedBy=" + updatedBy
            + ", updatedAt=" + updatedAt
            + '}';
    }
}
