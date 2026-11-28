package com.regvision.basel4.validation.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public class ValidatedRiskInput {
    public enum RiskDomain {
        RWA, LIQUIDITY, CAPITAL, LEVERAGE
    }

    private long riskInputId;
    private RiskDomain riskDomain;
    private long readinessId;
    private long ingestionId;
    private String readinessStatus;
    private long validationRunId;
    private Long exposureId;
    private String riskCategory;
    private String exposureType;
    private String exposureClass;
    private BigDecimal exposureAmount;
    private String creditRating;
    private String counterpartyType;
    private BigDecimal collateralAmount;
    private BigDecimal riskWeight;
    private BigDecimal hqla;
    private BigDecimal totalCashOutflows;
    private BigDecimal totalCashInflows;
    private BigDecimal availableStableFunding;
    private BigDecimal requiredStableFunding;
    private BigDecimal cet1Capital;
    private BigDecimal additionalTier1Capital;
    private BigDecimal tier2Capital;
    private BigDecimal onBalanceSheetExposure;
    private BigDecimal offBalanceSheetExposure;
    private BigDecimal derivativeExposure;
    private BigDecimal sftExposure;
    private String currencyCode;
    private LocalDate businessDate;
    private OffsetDateTime createdAt;

    public ValidatedRiskInput() {
    }

    public long getRiskInputId() { return riskInputId; }
    public void setRiskInputId(long riskInputId) { this.riskInputId = riskInputId; }

    public RiskDomain getRiskDomain() { return riskDomain; }
    public void setRiskDomain(RiskDomain riskDomain) { this.riskDomain = riskDomain; }

    public long getReadinessId() { return readinessId; }
    public void setReadinessId(long readinessId) { this.readinessId = readinessId; }

    public long getIngestionId() { return ingestionId; }
    public void setIngestionId(long ingestionId) { this.ingestionId = ingestionId; }

    public String getReadinessStatus() { return readinessStatus; }
    public void setReadinessStatus(String readinessStatus) { this.readinessStatus = readinessStatus; }

    public long getValidationRunId() { return validationRunId; }
    public void setValidationRunId(long validationRunId) { this.validationRunId = validationRunId; }

    public Long getExposureId() { return exposureId; }
    public void setExposureId(Long exposureId) { this.exposureId = exposureId; }

    public String getRiskCategory() { return riskCategory; }
    public void setRiskCategory(String riskCategory) { this.riskCategory = riskCategory; }

    public String getExposureType() { return exposureType; }
    public void setExposureType(String exposureType) { this.exposureType = exposureType; }

    public String getExposureClass() { return exposureClass; }
    public void setExposureClass(String exposureClass) { this.exposureClass = exposureClass; }

    public BigDecimal getExposureAmount() { return exposureAmount; }
    public void setExposureAmount(BigDecimal exposureAmount) { this.exposureAmount = exposureAmount; }

    public String getCreditRating() { return creditRating; }
    public void setCreditRating(String creditRating) { this.creditRating = creditRating; }

    public String getCounterpartyType() { return counterpartyType; }
    public void setCounterpartyType(String counterpartyType) { this.counterpartyType = counterpartyType; }

    public BigDecimal getCollateralAmount() { return collateralAmount; }
    public void setCollateralAmount(BigDecimal collateralAmount) { this.collateralAmount = collateralAmount; }

    public BigDecimal getRiskWeight() { return riskWeight; }
    public void setRiskWeight(BigDecimal riskWeight) { this.riskWeight = riskWeight; }

    public BigDecimal getHqla() { return hqla; }
    public void setHqla(BigDecimal hqla) { this.hqla = hqla; }

    public BigDecimal getTotalCashOutflows() { return totalCashOutflows; }
    public void setTotalCashOutflows(BigDecimal totalCashOutflows) { this.totalCashOutflows = totalCashOutflows; }

    public BigDecimal getTotalCashInflows() { return totalCashInflows; }
    public void setTotalCashInflows(BigDecimal totalCashInflows) { this.totalCashInflows = totalCashInflows; }

    public BigDecimal getAvailableStableFunding() { return availableStableFunding; }
    public void setAvailableStableFunding(BigDecimal availableStableFunding) { this.availableStableFunding = availableStableFunding; }

    public BigDecimal getRequiredStableFunding() { return requiredStableFunding; }
    public void setRequiredStableFunding(BigDecimal requiredStableFunding) { this.requiredStableFunding = requiredStableFunding; }

    public BigDecimal getCet1Capital() { return cet1Capital; }
    public void setCet1Capital(BigDecimal cet1Capital) { this.cet1Capital = cet1Capital; }

    public BigDecimal getAdditionalTier1Capital() { return additionalTier1Capital; }
    public void setAdditionalTier1Capital(BigDecimal additionalTier1Capital) { this.additionalTier1Capital = additionalTier1Capital; }

    public BigDecimal getTier2Capital() { return tier2Capital; }
    public void setTier2Capital(BigDecimal tier2Capital) { this.tier2Capital = tier2Capital; }

    public BigDecimal getOnBalanceSheetExposure() { return onBalanceSheetExposure; }
    public void setOnBalanceSheetExposure(BigDecimal onBalanceSheetExposure) { this.onBalanceSheetExposure = onBalanceSheetExposure; }

    public BigDecimal getOffBalanceSheetExposure() { return offBalanceSheetExposure; }
    public void setOffBalanceSheetExposure(BigDecimal offBalanceSheetExposure) { this.offBalanceSheetExposure = offBalanceSheetExposure; }

    public BigDecimal getDerivativeExposure() { return derivativeExposure; }
    public void setDerivativeExposure(BigDecimal derivativeExposure) { this.derivativeExposure = derivativeExposure; }

    public BigDecimal getSftExposure() { return sftExposure; }
    public void setSftExposure(BigDecimal sftExposure) { this.sftExposure = sftExposure; }

    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }

    public LocalDate getBusinessDate() { return businessDate; }
    public void setBusinessDate(LocalDate businessDate) { this.businessDate = businessDate; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
