package com.regvision.basel4.validation.entity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Objects;

public class DqReportingReadiness {

    public enum ReadinessStatus {
        READY,
        NOT_READY,
        BLOCKED,
        PENDING,
        OVERRIDDEN,
        APPROVED,
        REJECTED;

        public static ReadinessStatus fromValue(String value) {
            if (value == null) {
                return null;
            }
            return ReadinessStatus.valueOf(value.trim().toUpperCase());
        }

        public boolean requiresDecisionTracking() {
            return this == APPROVED || this == OVERRIDDEN || this == REJECTED;
        }
    }

    private Long readinessId;
    private Long fileId;
    private Long validationRunId;
    private Integer versionNo;
    private Boolean isLatest;
    private ReadinessStatus readinessStatus;
    private BigDecimal dqScore;
    private String blockedReason;
    private Long approvedBy;
    private String decisionComments;
    private OffsetDateTime decidedAt;
    private String decisionHistory;
    private OffsetDateTime createdAt;

    public DqReportingReadiness() {
        this.versionNo = 1;
        this.isLatest = Boolean.TRUE;
        this.decisionHistory = "[]";
    }

    public Long getReadinessId() {
        return readinessId;
    }

    public void setReadinessId(Long readinessId) {
        this.readinessId = readinessId;
    }

    public Long getFileId() {
        return fileId;
    }

    public void setFileId(Long fileId) {
        this.fileId = fileId;
    }

    public Long getValidationRunId() {
        return validationRunId;
    }

    public void setValidationRunId(Long validationRunId) {
        this.validationRunId = validationRunId;
    }

    public Integer getVersionNo() {
        return versionNo;
    }

    public void setVersionNo(Integer versionNo) {
        this.versionNo = versionNo;
    }

    public Boolean getIsLatest() {
        return isLatest;
    }

    public void setIsLatest(Boolean isLatest) {
        this.isLatest = isLatest;
    }

    public ReadinessStatus getReadinessStatus() {
        return readinessStatus;
    }

    public void setReadinessStatus(ReadinessStatus readinessStatus) {
        this.readinessStatus = readinessStatus;
    }

    public BigDecimal getDqScore() {
        return dqScore;
    }

    public void setDqScore(BigDecimal dqScore) {
        this.dqScore = dqScore;
    }

    public String getBlockedReason() {
        return blockedReason;
    }

    public void setBlockedReason(String blockedReason) {
        this.blockedReason = blockedReason;
    }

    public Long getApprovedBy() {
        return approvedBy;
    }

    public void setApprovedBy(Long approvedBy) {
        this.approvedBy = approvedBy;
    }

    public String getDecisionComments() {
        return decisionComments;
    }

    public void setDecisionComments(String decisionComments) {
        this.decisionComments = decisionComments;
    }

    public OffsetDateTime getDecidedAt() {
        return decidedAt;
    }

    public void setDecidedAt(OffsetDateTime decidedAt) {
        this.decidedAt = decidedAt;
    }

    public String getDecisionHistory() {
        return decisionHistory;
    }

    public void setDecisionHistory(String decisionHistory) {
        this.decisionHistory = decisionHistory;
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
        if (!(o instanceof DqReportingReadiness)) {
            return false;
        }
        DqReportingReadiness that = (DqReportingReadiness) o;
        if (readinessId != null && that.readinessId != null) {
            return Objects.equals(readinessId, that.readinessId);
        }
        return Objects.equals(validationRunId, that.validationRunId);
    }

    @Override
    public int hashCode() {
        return readinessId != null ? Objects.hash(readinessId) : Objects.hash(validationRunId);
    }

    @Override
    public String toString() {
        return "DqReportingReadiness{"
            + "readinessId=" + readinessId
            + ", fileId=" + fileId
            + ", validationRunId=" + validationRunId
            + ", versionNo=" + versionNo
            + ", isLatest=" + isLatest
            + ", readinessStatus=" + readinessStatus
            + ", dqScore=" + dqScore
            + ", approvedBy=" + approvedBy
            + ", decidedAt=" + decidedAt
            + ", createdAt=" + createdAt
            + '}';
    }
}
