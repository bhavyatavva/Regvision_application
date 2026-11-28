package com.regvision.basel4.validation.entity;

import java.time.OffsetDateTime;
import java.util.Objects;

public class DqValidationResult {

    public enum ResultStatus {
        PASSED,
        FAILED,
        WARNING,
        SKIPPED;

        public static ResultStatus fromValue(String value) {
            if (value == null) {
                return null;
            }
            return ResultStatus.valueOf(value.trim().toUpperCase());
        }
    }

    private Long resultId;
    private Long validationRunId;
    private Long ruleId;
    private Long fileId;
    private Long submissionId;
    private Long failureId;
    private Long issueId;
    private Long revalidationId;
    private ResultStatus resultStatus;
    private Long affectedRecords;
    private String errorMessage;
    private String recordKey;
    private String fieldName;
    private String beforeValue;
    private String afterValue;
    private Long correctedBy;
    private OffsetDateTime correctedAt;
    private String correctionNotes;
    private OffsetDateTime createdAt;

    public DqValidationResult() {
        this.affectedRecords = 0L;
    }

    public Long getResultId() {
        return resultId;
    }

    public void setResultId(Long resultId) {
        this.resultId = resultId;
    }

    public Long getValidationRunId() {
        return validationRunId;
    }

    public void setValidationRunId(Long validationRunId) {
        this.validationRunId = validationRunId;
    }

    public Long getRuleId() {
        return ruleId;
    }

    public void setRuleId(Long ruleId) {
        this.ruleId = ruleId;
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

    public Long getFailureId() {
        return failureId;
    }

    public void setFailureId(Long failureId) {
        this.failureId = failureId;
    }

    public Long getIssueId() {
        return issueId;
    }

    public void setIssueId(Long issueId) {
        this.issueId = issueId;
    }

    public Long getRevalidationId() {
        return revalidationId;
    }

    public void setRevalidationId(Long revalidationId) {
        this.revalidationId = revalidationId;
    }

    public ResultStatus getResultStatus() {
        return resultStatus;
    }

    public void setResultStatus(ResultStatus resultStatus) {
        this.resultStatus = resultStatus;
    }

    public Long getAffectedRecords() {
        return affectedRecords;
    }

    public void setAffectedRecords(Long affectedRecords) {
        this.affectedRecords = affectedRecords;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getRecordKey() {
        return recordKey;
    }

    public void setRecordKey(String recordKey) {
        this.recordKey = recordKey;
    }

    public String getFieldName() {
        return fieldName;
    }

    public void setFieldName(String fieldName) {
        this.fieldName = fieldName;
    }

    public String getBeforeValue() {
        return beforeValue;
    }

    public void setBeforeValue(String beforeValue) {
        this.beforeValue = beforeValue;
    }

    public String getAfterValue() {
        return afterValue;
    }

    public void setAfterValue(String afterValue) {
        this.afterValue = afterValue;
    }

    public Long getCorrectedBy() {
        return correctedBy;
    }

    public void setCorrectedBy(Long correctedBy) {
        this.correctedBy = correctedBy;
    }

    public OffsetDateTime getCorrectedAt() {
        return correctedAt;
    }

    public void setCorrectedAt(OffsetDateTime correctedAt) {
        this.correctedAt = correctedAt;
    }

    public String getCorrectionNotes() {
        return correctionNotes;
    }

    public void setCorrectionNotes(String correctionNotes) {
        this.correctionNotes = correctionNotes;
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
        if (!(o instanceof DqValidationResult)) {
            return false;
        }
        DqValidationResult that = (DqValidationResult) o;
        if (resultId != null && that.resultId != null) {
            return Objects.equals(resultId, that.resultId);
        }
        return Objects.equals(validationRunId, that.validationRunId)
            && Objects.equals(ruleId, that.ruleId);
    }

    @Override
    public int hashCode() {
        return resultId != null
            ? Objects.hash(resultId)
            : Objects.hash(validationRunId, ruleId);
    }

    @Override
    public String toString() {
        return "DqValidationResult{"
            + "resultId=" + resultId
            + ", validationRunId=" + validationRunId
            + ", ruleId=" + ruleId
            + ", fileId=" + fileId
            + ", submissionId=" + submissionId
            + ", failureId=" + failureId
            + ", issueId=" + issueId
            + ", revalidationId=" + revalidationId
            + ", resultStatus=" + resultStatus
            + ", affectedRecords=" + affectedRecords
            + ", recordKey='" + recordKey + '''
            + ", fieldName='" + fieldName + '''
            + ", correctedBy=" + correctedBy
            + ", correctedAt=" + correctedAt
            + ", createdAt=" + createdAt
            + '}';
    }
}
