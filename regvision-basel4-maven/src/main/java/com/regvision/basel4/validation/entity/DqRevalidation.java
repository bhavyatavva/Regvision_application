package com.regvision.basel4.validation.entity;

import java.time.OffsetDateTime;
import java.util.Objects;

public class DqRevalidation {

    public enum RevalidationStatus {
        PENDING,
        COMPLETED,
        FAILED;

        public static RevalidationStatus fromValue(String value) {
            if (value == null) {
                return null;
            }
            return RevalidationStatus.valueOf(value.trim().toUpperCase());
        }
    }

    public enum ValidationResult {
        PASSED,
        FAILED;

        public static ValidationResult fromValue(String value) {
            if (value == null) {
                return null;
            }
            return ValidationResult.valueOf(value.trim().toUpperCase());
        }
    }

    private Long revalidationId;
    private Long issueId;
    private Long validationRunId;
    private Integer attemptNo;
    private RevalidationStatus revalidationStatus;
    private ValidationResult validationResult;
    private Long revalidatedBy;
    private OffsetDateTime revalidationDate;

    public DqRevalidation() {
    }

    public Long getRevalidationId() {
        return revalidationId;
    }

    public void setRevalidationId(Long revalidationId) {
        this.revalidationId = revalidationId;
    }

    public Long getIssueId() {
        return issueId;
    }

    public void setIssueId(Long issueId) {
        this.issueId = issueId;
    }

    public Long getValidationRunId() {
        return validationRunId;
    }

    public void setValidationRunId(Long validationRunId) {
        this.validationRunId = validationRunId;
    }

    public Integer getAttemptNo() {
        return attemptNo;
    }

    public void setAttemptNo(Integer attemptNo) {
        this.attemptNo = attemptNo;
    }

    public RevalidationStatus getRevalidationStatus() {
        return revalidationStatus;
    }

    public void setRevalidationStatus(RevalidationStatus revalidationStatus) {
        this.revalidationStatus = revalidationStatus;
    }

    public ValidationResult getValidationResult() {
        return validationResult;
    }

    public void setValidationResult(ValidationResult validationResult) {
        this.validationResult = validationResult;
    }

    public Long getRevalidatedBy() {
        return revalidatedBy;
    }

    public void setRevalidatedBy(Long revalidatedBy) {
        this.revalidatedBy = revalidatedBy;
    }

    public OffsetDateTime getRevalidationDate() {
        return revalidationDate;
    }

    public void setRevalidationDate(OffsetDateTime revalidationDate) {
        this.revalidationDate = revalidationDate;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DqRevalidation)) {
            return false;
        }
        DqRevalidation that = (DqRevalidation) o;
        if (revalidationId != null && that.revalidationId != null) {
            return Objects.equals(revalidationId, that.revalidationId);
        }
        return Objects.equals(issueId, that.issueId)
            && Objects.equals(attemptNo, that.attemptNo);
    }

    @Override
    public int hashCode() {
        return revalidationId != null
            ? Objects.hash(revalidationId)
            : Objects.hash(issueId, attemptNo);
    }

    @Override
    public String toString() {
        return "DqRevalidation{"
            + "revalidationId=" + revalidationId
            + ", issueId=" + issueId
            + ", validationRunId=" + validationRunId
            + ", attemptNo=" + attemptNo
            + ", revalidationStatus=" + revalidationStatus
            + ", validationResult=" + validationResult
            + ", revalidatedBy=" + revalidatedBy
            + ", revalidationDate=" + revalidationDate
            + '}';
    }
}
