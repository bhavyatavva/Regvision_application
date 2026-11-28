package com.regvision.basel4.calculations.entity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class LeverageResult {
    private long leverageResultId;
    private long calculationId;
    private long leverageInputId;
    private long capitalResultId;
    private BigDecimal cet1Capital;
    private BigDecimal additionalTier1Capital;
    private BigDecimal tier1Capital;
    private BigDecimal onBalanceSheetExposure;
    private BigDecimal offBalanceSheetExposure;
    private BigDecimal derivativeExposure;
    private BigDecimal sftExposure;
    private BigDecimal totalExposureMeasure;
    private BigDecimal leverageRatio;
    private String currencyCode;
    private OffsetDateTime createdAt;

    public LeverageResult() {
    }

    public long getLeverageResultId() { return leverageResultId; }
    public void setLeverageResultId(long leverageResultId) { this.leverageResultId = leverageResultId; }

    public long getCalculationId() { return calculationId; }
    public void setCalculationId(long calculationId) { this.calculationId = calculationId; }

    public long getLeverageInputId() { return leverageInputId; }
    public void setLeverageInputId(long leverageInputId) { this.leverageInputId = leverageInputId; }

    public long getCapitalResultId() { return capitalResultId; }
    public void setCapitalResultId(long capitalResultId) { this.capitalResultId = capitalResultId; }

    public BigDecimal getCet1Capital() { return cet1Capital; }
    public void setCet1Capital(BigDecimal cet1Capital) { this.cet1Capital = cet1Capital; }

    public BigDecimal getAdditionalTier1Capital() { return additionalTier1Capital; }
    public void setAdditionalTier1Capital(BigDecimal additionalTier1Capital) { this.additionalTier1Capital = additionalTier1Capital; }

    public BigDecimal getTier1Capital() { return tier1Capital; }
    public void setTier1Capital(BigDecimal tier1Capital) { this.tier1Capital = tier1Capital; }

    public BigDecimal getOnBalanceSheetExposure() { return onBalanceSheetExposure; }
    public void setOnBalanceSheetExposure(BigDecimal onBalanceSheetExposure) { this.onBalanceSheetExposure = onBalanceSheetExposure; }

    public BigDecimal getOffBalanceSheetExposure() { return offBalanceSheetExposure; }
    public void setOffBalanceSheetExposure(BigDecimal offBalanceSheetExposure) { this.offBalanceSheetExposure = offBalanceSheetExposure; }

    public BigDecimal getDerivativeExposure() { return derivativeExposure; }
    public void setDerivativeExposure(BigDecimal derivativeExposure) { this.derivativeExposure = derivativeExposure; }

    public BigDecimal getSftExposure() { return sftExposure; }
    public void setSftExposure(BigDecimal sftExposure) { this.sftExposure = sftExposure; }

    public BigDecimal getTotalExposureMeasure() { return totalExposureMeasure; }
    public void setTotalExposureMeasure(BigDecimal totalExposureMeasure) { this.totalExposureMeasure = totalExposureMeasure; }

    public BigDecimal getLeverageRatio() { return leverageRatio; }
    public void setLeverageRatio(BigDecimal leverageRatio) { this.leverageRatio = leverageRatio; }

    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
