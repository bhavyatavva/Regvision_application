package com.regvision.basel4.validation.entity;

import java.time.OffsetDateTime;
import java.util.Objects;

public class DqValidationIssue {

    public enum IssueStatus {
        OPEN,
        IN_PROGRESS,
        RESOLVED,
        CLOSED,
        WAIVED;

        public static IssueStatus fromValue(String value) {
            if (value == null) {
                return null;
            }
            return IssueStatus.valueOf(value.trim().toUpperCase());
        }
    }

    public enum IssuePriority {
        CRITICAL,
        HIGH,
        MEDIUM,
        LOW,
        INFO;

        public static IssuePriority fromValue(String value) {
            if (value == null) {
                return null;
            }
            return IssuePriority.valueOf(value.trim().toUpperCase());
        }
    }

    private Long issueId;
    private Long resultId;
    private Long failureId;
    private Long fileId;
    private Long submissionId;
    private String issueCategory;
    private String issueDescription;
    private IssueStatus issueStatus;
    private IssuePriority issuePriority;
    private OffsetDateTime issueCreatedAt;
    private OffsetDateTime issueClosedAt;

    public DqValidationIssue() {
        this.issueStatus = IssueStatus.OPEN;
    }

    public Long getIssueId() {
        return issueId;
    }

    public void setIssueId(Long issueId) {
        this.issueId = issueId;
    }

    public Long getResultId() {
        return resultId;
    }

    public void setResultId(Long resultId) {
        this.resultId = resultId;
    }

    public Long getFailureId() {
        return failureId;
    }

    public void setFailureId(Long failureId) {
        this.failureId = failureId;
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

    public String getIssueCategory() {
        return issueCategory;
    }

    public void setIssueCategory(String issueCategory) {
        this.issueCategory = issueCategory;
    }

    public String getIssueDescription() {
        return issueDescription;
    }

    public void setIssueDescription(String issueDescription) {
        this.issueDescription = issueDescription;
    }

    public IssueStatus getIssueStatus() {
        return issueStatus;
    }

    public void setIssueStatus(IssueStatus issueStatus) {
        this.issueStatus = issueStatus;
    }

    public IssuePriority getIssuePriority() {
        return issuePriority;
    }

    public void setIssuePriority(IssuePriority issuePriority) {
        this.issuePriority = issuePriority;
    }

    public OffsetDateTime getIssueCreatedAt() {
        return issueCreatedAt;
    }

    public void setIssueCreatedAt(OffsetDateTime issueCreatedAt) {
        this.issueCreatedAt = issueCreatedAt;
    }

    public OffsetDateTime getIssueClosedAt() {
        return issueClosedAt;
    }

    public void setIssueClosedAt(OffsetDateTime issueClosedAt) {
        this.issueClosedAt = issueClosedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DqValidationIssue)) {
            return false;
        }
        DqValidationIssue that = (DqValidationIssue) o;
        return Objects.equals(issueId, that.issueId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(issueId);
    }

    @Override
    public String toString() {
        return "DqValidationIssue{"
            + "issueId=" + issueId
            + ", resultId=" + resultId
            + ", failureId=" + failureId
            + ", fileId=" + fileId
            + ", submissionId=" + submissionId
            + ", issueCategory='" + issueCategory + '''
            + ", issueDescription='" + issueDescription + '''
            + ", issueStatus=" + issueStatus
            + ", issuePriority=" + issuePriority
            + ", issueCreatedAt=" + issueCreatedAt
            + ", issueClosedAt=" + issueClosedAt
            + '}';
    }
}
