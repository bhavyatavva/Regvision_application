package com.regvision.basel4.validation.entity;

import java.time.OffsetDateTime;
import java.util.Objects;

public class DqValidationFailure {

    public enum FailureScope {
        SUBMISSION,
        RECORD,
        FIELD;

        public static FailureScope fromValue(String value) {
            if (value == null) {
                return null;
            }
            return FailureScope.valueOf(value.trim().toUpperCase());
        }
    }

    private Long failureId;
    private Long resultId;
    private Long validationRunId;
    private Long ruleId;
    private Long fileId;
    private Long submissionId;
    private FailureScope failureScope;
    private String fieldName;
    private String recordKey;
    private String errorCode;
    private String errorMessage;
    private OffsetDateTime detectedAt;

    public DqValidationFailure() {
    }

    public Long getFailureId() {
        return failureId;
    }

    public void setFailureId(Long failureId) {
        this.failureId = failureId;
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

    public FailureScope getFailureScope() {
        return failureScope;
    }

    public void setFailureScope(FailureScope failureScope) {
        this.failureScope = failureScope;
    }

    public String getFieldName() {
        return fieldName;
    }

    public void setFieldName(String fieldName) {
        this.fieldName = fieldName;
    }

    public String getRecordKey() {
        return recordKey;
    }

    public void setRecordKey(String recordKey) {
        this.recordKey = recordKey;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public OffsetDateTime getDetectedAt() {
        return detectedAt;
    }

    public void setDetectedAt(OffsetDateTime detectedAt) {
        this.detectedAt = detectedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DqValidationFailure)) {
            return false;
        }
        DqValidationFailure that = (DqValidationFailure) o;
        return Objects.equals(failureId, that.failureId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(failureId);
    }

    @Override
    public String toString() {
        return "DqValidationFailure{"
            + "failureId=" + failureId
            + ", resultId=" + resultId
            + ", validationRunId=" + validationRunId
            + ", ruleId=" + ruleId
            + ", fileId=" + fileId
            + ", submissionId=" + submissionId
            + ", failureScope=" + failureScope
            + ", fieldName='" + fieldName + '\''
            + ", recordKey='" + recordKey + '\''
            + ", errorCode='" + errorCode + '\''
            + ", errorMessage='" + errorMessage + '\''
            + ", detectedAt=" + detectedAt
            + '}';
    }
}
