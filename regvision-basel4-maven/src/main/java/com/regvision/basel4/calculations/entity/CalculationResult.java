package com.regvision.basel4.calculations.entity;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public class CalculationResult {
    public enum CalculationType {
        RWA, CAPITAL, LIQUIDITY, LEVERAGE
    }

    public enum Status {
        PENDING, RUNNING, COMPLETED, SUCCESS, FAILED
    }

    private long calculationId;
    private long readinessId;
    private Long reportId;
    private Long rwaResultId;
    private Long parentCalculationId;
    private int runSeq = 1;
    private String rerunReason;
    private CalculationType calculationType;
    private String methodologyVersion = "BASEL_IV_V1";
    private String engineVersion = "CALC_ENGINE_V1";
    private String bankName;
    private String reportingPeriod;
    private LocalDate businessDate;
    private String currencyCode;
    private OffsetDateTime executionTimestamp;
    private Status status;
    private Long executedBy;
    private String errorMessage;
    private String executionHistory = "[]";
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public CalculationResult() {
    }

    public long getCalculationId() { return calculationId; }
    public void setCalculationId(long calculationId) { this.calculationId = calculationId; }

    public long getReadinessId() { return readinessId; }
    public void setReadinessId(long readinessId) { this.readinessId = readinessId; }

    public Long getReportId() { return reportId; }
    public void setReportId(Long reportId) { this.reportId = reportId; }

    public Long getRwaResultId() { return rwaResultId; }
    public void setRwaResultId(Long rwaResultId) { this.rwaResultId = rwaResultId; }

    public Long getParentCalculationId() { return parentCalculationId; }
    public void setParentCalculationId(Long parentCalculationId) { this.parentCalculationId = parentCalculationId; }

    public int getRunSeq() { return runSeq; }
    public void setRunSeq(int runSeq) { this.runSeq = runSeq; }

    public String getRerunReason() { return rerunReason; }
    public void setRerunReason(String rerunReason) { this.rerunReason = rerunReason; }

    public CalculationType getCalculationType() { return calculationType; }
    public void setCalculationType(CalculationType calculationType) { this.calculationType = calculationType; }

    public String getMethodologyVersion() { return methodologyVersion; }
    public void setMethodologyVersion(String methodologyVersion) { this.methodologyVersion = methodologyVersion; }

    public String getEngineVersion() { return engineVersion; }
    public void setEngineVersion(String engineVersion) { this.engineVersion = engineVersion; }

    public String getBankName() { return bankName; }
    public void setBankName(String bankName) { this.bankName = bankName; }

    public String getReportingPeriod() { return reportingPeriod; }
    public void setReportingPeriod(String reportingPeriod) { this.reportingPeriod = reportingPeriod; }

    public LocalDate getBusinessDate() { return businessDate; }
    public void setBusinessDate(LocalDate businessDate) { this.businessDate = businessDate; }

    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }

    public OffsetDateTime getExecutionTimestamp() { return executionTimestamp; }
    public void setExecutionTimestamp(OffsetDateTime executionTimestamp) { this.executionTimestamp = executionTimestamp; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public Long getExecutedBy() { return executedBy; }
    public void setExecutedBy(Long executedBy) { this.executedBy = executedBy; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }

    public String getExecutionHistory() { return executionHistory; }
    public void setExecutionHistory(String executionHistory) { this.executionHistory = executionHistory; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
