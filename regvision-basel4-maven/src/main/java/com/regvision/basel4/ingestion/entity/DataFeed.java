package com.regvision.basel4.ingestion.entity;

import java.time.OffsetDateTime;
import java.util.Objects;

public class DataFeed {

    public enum FeedFormat {
        CSV,
        JSON,
        XML,
        PARQUET,
        XLSX,
        FIXED_WIDTH,
        API_STREAM;

        public static FeedFormat fromValue(String value) {
            if (value == null) {
                return null;
            }
            return FeedFormat.valueOf(value.trim().toUpperCase());
        }
    }

    public enum FeedFrequency {
        REAL_TIME,
        HOURLY,
        DAILY,
        WEEKLY,
        MONTHLY,
        QUARTERLY,
        ON_DEMAND;

        public static FeedFrequency fromValue(String value) {
            if (value == null) {
                return null;
            }
            return FeedFrequency.valueOf(value.trim().toUpperCase());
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

    private Long feedId;
    private Long sourceId;
    private String feedCode;
    private String feedName;
    private FeedFormat feedFormat;
    private FeedFrequency frequency;
    private Status status;
    private OffsetDateTime createdAt;
    private String createdBy;

    public DataFeed() {
        this.status = Status.ACTIVE;
    }

    public DataFeed(
            Long feedId,
            Long sourceId,
            String feedCode,
            String feedName,
            FeedFormat feedFormat,
            FeedFrequency frequency,
            Status status,
            OffsetDateTime createdAt,
            String createdBy) {
        this.feedId = feedId;
        this.sourceId = sourceId;
        this.feedCode = feedCode;
        this.feedName = feedName;
        this.feedFormat = feedFormat;
        this.frequency = frequency;
        this.status = status != null ? status : Status.ACTIVE;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
    }

    public Long getFeedId() {
        return feedId;
    }

    public void setFeedId(Long feedId) {
        this.feedId = feedId;
    }

    public Long getSourceId() {
        return sourceId;
    }

    public void setSourceId(Long sourceId) {
        this.sourceId = sourceId;
    }

    public String getFeedCode() {
        return feedCode;
    }

    public void setFeedCode(String feedCode) {
        this.feedCode = feedCode;
    }

    public String getFeedName() {
        return feedName;
    }

    public void setFeedName(String feedName) {
        this.feedName = feedName;
    }

    public FeedFormat getFeedFormat() {
        return feedFormat;
    }

    public void setFeedFormat(FeedFormat feedFormat) {
        this.feedFormat = feedFormat;
    }

    public FeedFrequency getFrequency() {
        return frequency;
    }

    public void setFrequency(FeedFrequency frequency) {
        this.frequency = frequency;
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
        if (!(o instanceof DataFeed)) {
            return false;
        }
        DataFeed that = (DataFeed) o;
        if (feedId != null && that.feedId != null) {
            return Objects.equals(feedId, that.feedId);
        }
        return Objects.equals(feedCode, that.feedCode);
    }

    @Override
    public int hashCode() {
        return feedId != null ? Objects.hash(feedId) : Objects.hash(feedCode);
    }

    @Override
    public String toString() {
        return "DataFeed{"
            + "feedId=" + feedId
            + ", sourceId=" + sourceId
            + ", feedCode='" + feedCode + '''
            + ", feedName='" + feedName + '''
            + ", feedFormat=" + feedFormat
            + ", frequency=" + frequency
            + ", status=" + status
            + ", createdAt=" + createdAt
            + ", createdBy='" + createdBy + '''
            + '}';
    }
}
