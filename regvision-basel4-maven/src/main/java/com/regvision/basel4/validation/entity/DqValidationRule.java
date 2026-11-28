package com.regvision.basel4.validation.entity;

import java.time.OffsetDateTime;
import java.util.Objects;

public class DqValidationRule {

    public enum RuleCategory {
        COMPLETENESS,
        ACCURACY,
        CONSISTENCY,
        TIMELINESS,
        VALIDITY,
        UNIQUENESS,
        RECONCILIATION;

        public static RuleCategory fromValue(String value) {
            if (value == null) {
                return null;
            }
            return RuleCategory.valueOf(value.trim().toUpperCase());
        }
    }

    public enum Severity {
        CRITICAL,
        HIGH,
        MEDIUM,
        LOW,
        INFO;

        public static Severity fromValue(String value) {
            if (value == null) {
                return null;
            }
            return Severity.valueOf(value.trim().toUpperCase());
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

    private Long ruleId;
    private String ruleCode;
    private String ruleName;
    private String ruleType;
    private RuleCategory ruleCategory;
    private Integer executionPriority;
    private Severity severity;
    private String validationLogic;
    private OffsetDateTime effectiveFrom;
    private OffsetDateTime effectiveTo;
    private Status status;
    private String createdBy;
    private OffsetDateTime createdAt;
    private String updatedBy;
    private OffsetDateTime updatedAt;

    public DqValidationRule() {
        this.ruleCategory = RuleCategory.COMPLETENESS;
        this.executionPriority = 100;
        this.status = Status.ACTIVE;
    }

    public DqValidationRule(
            Long ruleId,
            String ruleCode,
            String ruleName,
            String ruleType,
            RuleCategory ruleCategory,
            Integer executionPriority,
            Severity severity,
            String validationLogic,
            OffsetDateTime effectiveFrom,
            OffsetDateTime effectiveTo,
            Status status,
            String createdBy,
            OffsetDateTime createdAt,
            String updatedBy,
            OffsetDateTime updatedAt) {
        this.ruleId = ruleId;
        this.ruleCode = ruleCode;
        this.ruleName = ruleName;
        this.ruleType = ruleType;
        this.ruleCategory = ruleCategory != null ? ruleCategory : RuleCategory.COMPLETENESS;
        this.executionPriority = executionPriority != null ? executionPriority : 100;
        this.severity = severity;
        this.validationLogic = validationLogic;
        this.effectiveFrom = effectiveFrom;
        this.effectiveTo = effectiveTo;
        this.status = status != null ? status : Status.ACTIVE;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
        this.updatedBy = updatedBy;
        this.updatedAt = updatedAt;
    }

    public Long getRuleId() {
        return ruleId;
    }

    public void setRuleId(Long ruleId) {
        this.ruleId = ruleId;
    }

    public String getRuleCode() {
        return ruleCode;
    }

    public void setRuleCode(String ruleCode) {
        this.ruleCode = ruleCode;
    }

    public String getRuleName() {
        return ruleName;
    }

    public void setRuleName(String ruleName) {
        this.ruleName = ruleName;
    }

    public String getRuleType() {
        return ruleType;
    }

    public void setRuleType(String ruleType) {
        this.ruleType = ruleType;
    }

    public RuleCategory getRuleCategory() {
        return ruleCategory;
    }

    public void setRuleCategory(RuleCategory ruleCategory) {
        this.ruleCategory = ruleCategory;
    }

    public Integer getExecutionPriority() {
        return executionPriority;
    }

    public void setExecutionPriority(Integer executionPriority) {
        this.executionPriority = executionPriority;
    }

    public Severity getSeverity() {
        return severity;
    }

    public void setSeverity(Severity severity) {
        this.severity = severity;
    }

    public String getValidationLogic() {
        return validationLogic;
    }

    public void setValidationLogic(String validationLogic) {
        this.validationLogic = validationLogic;
    }

    public OffsetDateTime getEffectiveFrom() {
        return effectiveFrom;
    }

    public void setEffectiveFrom(OffsetDateTime effectiveFrom) {
        this.effectiveFrom = effectiveFrom;
    }

    public OffsetDateTime getEffectiveTo() {
        return effectiveTo;
    }

    public void setEffectiveTo(OffsetDateTime effectiveTo) {
        this.effectiveTo = effectiveTo;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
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

    public String getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(String updatedBy) {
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
        if (!(o instanceof DqValidationRule)) {
            return false;
        }
        DqValidationRule that = (DqValidationRule) o;
        if (ruleId != null && that.ruleId != null) {
            return Objects.equals(ruleId, that.ruleId);
        }
        return Objects.equals(ruleCode, that.ruleCode)
            && Objects.equals(effectiveFrom, that.effectiveFrom);
    }

    @Override
    public int hashCode() {
        return ruleId != null ? Objects.hash(ruleId) : Objects.hash(ruleCode, effectiveFrom);
    }

    @Override
    public String toString() {
        return "DqValidationRule{"
            + "ruleId=" + ruleId
            + ", ruleCode='" + ruleCode + '''
            + ", ruleName='" + ruleName + '''
            + ", ruleType='" + ruleType + '''
            + ", ruleCategory=" + ruleCategory
            + ", executionPriority=" + executionPriority
            + ", severity=" + severity
            + ", effectiveFrom=" + effectiveFrom
            + ", effectiveTo=" + effectiveTo
            + ", status=" + status
            + ", createdBy='" + createdBy + '''
            + ", createdAt=" + createdAt
            + ", updatedBy='" + updatedBy + '''
            + ", updatedAt=" + updatedAt
            + '}';
    }
}
