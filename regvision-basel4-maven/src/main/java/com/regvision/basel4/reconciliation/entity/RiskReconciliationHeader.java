package com.regvision.basel4.reconciliation.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public class RiskReconciliationHeader {
    private long reconciliationId;
    private long calculationId;
    private Long reportId;
    private int reconciliationVersion = 1;
    private boolean latest = true;
    private String reportingPeriod;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private LocalDate businessDate;
    private String currencyCode;
    private String riskCategory;
    private BigDecimal matchTolerance;
    private BigDecimal sourceTotal;
    private BigDecimal reportTotal;
    private BigDecimal varianceAmount;
    private int totalRecords;
    private int matchedRecords;
    private int unmatchedRecords;
    private BigDecimal matchRate;
    private String status;
    private long runBy;
    private OffsetDateTime runDatetime;
    private OffsetDateTime finalizedAt;
    private Long finalizedBy;
    private Long riskInputId;
    private Long calculationResultId;
    private Long riskId;
    private String metricName;
    private String sourceRecordKey = "";
    private String reportRecordKey = "";
    private BigDecimal calculatedValue;
    private BigDecimal sourceValue;
    private BigDecimal differenceAmount;
    private BigDecimal variancePercentage;
    private String reconciliationStatus;

    // Transient display helper from RISK_METRIC_MASTER join
    private String riskCode;

    public RiskReconciliationHeader() {
    }

    public long getReconciliationId() { return reconciliationId; }
    public void setReconciliationId(long reconciliationId) { this.reconciliationId = reconciliationId; }

    public long getCalculationId() { return calculationId; }
    public void setCalculationId(long calculationId) { this.calculationId = calculationId; }

    public Long getReportId() { return reportId; }
    public void setReportId(Long reportId) { this.reportId = reportId; }

    public int getReconciliationVersion() { return reconciliationVersion; }
    public void setReconciliationVersion(int reconciliationVersion) { this.reconciliationVersion = reconciliationVersion; }

    public boolean isLatest() { return latest; }
    public void setLatest(boolean latest) { this.latest = latest; }

    public String getReportingPeriod() { return reportingPeriod; }
    public void setReportingPeriod(String reportingPeriod) { this.reportingPeriod = reportingPeriod; }

    public LocalDate getPeriodStart() { return periodStart; }
    public void setPeriodStart(LocalDate periodStart) { this.periodStart = periodStart; }

    public LocalDate getPeriodEnd() { return periodEnd; }
    public void setPeriodEnd(LocalDate periodEnd) { this.periodEnd = periodEnd; }

    public LocalDate getBusinessDate() { return businessDate; }
    public void setBusinessDate(LocalDate businessDate) { this.businessDate = businessDate; }

    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }

    public String getRiskCategory() { return riskCategory; }
    public void setRiskCategory(String riskCategory) { this.riskCategory = riskCategory; }

    public BigDecimal getMatchTolerance() { return matchTolerance; }
    public void setMatchTolerance(BigDecimal matchTolerance) { this.matchTolerance = matchTolerance; }

    public BigDecimal getSourceTotal() { return sourceTotal; }
    public void setSourceTotal(BigDecimal sourceTotal) { this.sourceTotal = sourceTotal; }

    public BigDecimal getReportTotal() { return reportTotal; }
    public void setReportTotal(BigDecimal reportTotal) { this.reportTotal = reportTotal; }

    public BigDecimal getVarianceAmount() { return varianceAmount; }
    public void setVarianceAmount(BigDecimal varianceAmount) { this.varianceAmount = varianceAmount; }

    public int getTotalRecords() { return totalRecords; }
    public void setTotalRecords(int totalRecords) { this.totalRecords = totalRecords; }

    public int getMatchedRecords() { return matchedRecords; }
    public void setMatchedRecords(int matchedRecords) { this.matchedRecords = matchedRecords; }

    public int getUnmatchedRecords() { return unmatchedRecords; }
    public void setUnmatchedRecords(int unmatchedRecords) { this.unmatchedRecords = unmatchedRecords; }

    public BigDecimal getMatchRate() { return matchRate; }
    public void setMatchRate(BigDecimal matchRate) { this.matchRate = matchRate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public long getRunBy() { return runBy; }
    public void setRunBy(long runBy) { this.runBy = runBy; }

    public OffsetDateTime getRunDatetime() { return runDatetime; }
    public void setRunDatetime(OffsetDateTime runDatetime) { this.runDatetime = runDatetime; }

    public OffsetDateTime getFinalizedAt() { return finalizedAt; }
    public void setFinalizedAt(OffsetDateTime finalizedAt) { this.finalizedAt = finalizedAt; }

    public Long getFinalizedBy() { return finalizedBy; }
    public void setFinalizedBy(Long finalizedBy) { this.finalizedBy = finalizedBy; }

    public Long getRiskInputId() { return riskInputId; }
    public void setRiskInputId(Long riskInputId) { this.riskInputId = riskInputId; }

    public Long getCalculationResultId() { return calculationResultId; }
    public void setCalculationResultId(Long calculationResultId) { this.calculationResultId = calculationResultId; }

    public Long getRiskId() { return riskId; }
    public void setRiskId(Long riskId) { this.riskId = riskId; }

    public String getMetricName() { return metricName; }
    public void setMetricName(String metricName) { this.metricName = metricName; }

    public String getSourceRecordKey() { return sourceRecordKey; }
    public void setSourceRecordKey(String sourceRecordKey) { this.sourceRecordKey = sourceRecordKey; }

    public String getReportRecordKey() { return reportRecordKey; }
    public void setReportRecordKey(String reportRecordKey) { this.reportRecordKey = reportRecordKey; }

    public BigDecimal getCalculatedValue() { return calculatedValue; }
    public void setCalculatedValue(BigDecimal calculatedValue) { this.calculatedValue = calculatedValue; }

    public BigDecimal getSourceValue() { return sourceValue; }
    public void setSourceValue(BigDecimal sourceValue) { this.sourceValue = sourceValue; }

    public BigDecimal getDifferenceAmount() { return differenceAmount; }
    public void setDifferenceAmount(BigDecimal differenceAmount) { this.differenceAmount = differenceAmount; }

    public BigDecimal getVariancePercentage() { return variancePercentage; }
    public void setVariancePercentage(BigDecimal variancePercentage) { this.variancePercentage = variancePercentage; }

    public String getReconciliationStatus() { return reconciliationStatus; }
    public void setReconciliationStatus(String reconciliationStatus) { this.reconciliationStatus = reconciliationStatus; }

    public String getRiskCode() { return riskCode; }
    public void setRiskCode(String riskCode) { this.riskCode = riskCode; }
}
