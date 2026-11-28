package com.regvision.basel4.reporting.entity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class ReportDetail {
    private long reportDetailId;
    private String recordType = "METRIC";
    private long reportId;
    private Long calculationId;
    private Long reportSourceId;
    private String sourceCategory;
    private Long metricResultId;
    private String categoryName;
    private String metricCode;
    private String metricName;
    private BigDecimal metricValue;
    private String unitCode;
    private String currencyCode;
    private String calculationVersion;
    private OffsetDateTime calculatedAt;
    private String metricStatus;
    private String createdBy;
    private OffsetDateTime createdAt;

    public long getReportDetailId() { return reportDetailId; }
    public void setReportDetailId(long reportDetailId) { this.reportDetailId = reportDetailId; }
    public String getRecordType() { return recordType; }
    public void setRecordType(String recordType) { this.recordType = recordType; }
    public long getReportId() { return reportId; }
    public void setReportId(long reportId) { this.reportId = reportId; }
    public Long getCalculationId() { return calculationId; }
    public void setCalculationId(Long calculationId) { this.calculationId = calculationId; }
    public Long getReportSourceId() { return reportSourceId; }
    public void setReportSourceId(Long reportSourceId) { this.reportSourceId = reportSourceId; }
    public String getSourceCategory() { return sourceCategory; }
    public void setSourceCategory(String sourceCategory) { this.sourceCategory = sourceCategory; }
    public Long getMetricResultId() { return metricResultId; }
    public void setMetricResultId(Long metricResultId) { this.metricResultId = metricResultId; }
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
    public String getMetricCode() { return metricCode; }
    public void setMetricCode(String metricCode) { this.metricCode = metricCode; }
    public String getMetricName() { return metricName; }
    public void setMetricName(String metricName) { this.metricName = metricName; }
    public BigDecimal getMetricValue() { return metricValue; }
    public void setMetricValue(BigDecimal metricValue) { this.metricValue = metricValue; }
    public String getUnitCode() { return unitCode; }
    public void setUnitCode(String unitCode) { this.unitCode = unitCode; }
    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }
    public String getCalculationVersion() { return calculationVersion; }
    public void setCalculationVersion(String calculationVersion) { this.calculationVersion = calculationVersion; }
    public OffsetDateTime getCalculatedAt() { return calculatedAt; }
    public void setCalculatedAt(OffsetDateTime calculatedAt) { this.calculatedAt = calculatedAt; }
    public String getMetricStatus() { return metricStatus; }
    public void setMetricStatus(String metricStatus) { this.metricStatus = metricStatus; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
