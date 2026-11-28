package com.regvision.basel4.calculations.entity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class CapitalResult {
    private long capitalResultId;
    private long calculationId;
    private long capitalInputId;
    private long rwaResultId;
    private Long rwaCalculationId;
    private BigDecimal cet1Capital;
    private BigDecimal additionalTier1Capital;
    private BigDecimal tier1Capital;
    private BigDecimal tier2Capital;
    private BigDecimal totalCapital;
    private BigDecimal totalRwa;
    private BigDecimal cet1Ratio;
    private BigDecimal tier1Ratio;
    private BigDecimal capitalAdequacyRatio;
    private String currencyCode;
    private OffsetDateTime createdAt;

    public CapitalResult() {
    }

    public long getCapitalResultId() { return capitalResultId; }
    public void setCapitalResultId(long capitalResultId) { this.capitalResultId = capitalResultId; }

    public long getCalculationId() { return calculationId; }
    public void setCalculationId(long calculationId) { this.calculationId = calculationId; }

    public long getCapitalInputId() { return capitalInputId; }
    public void setCapitalInputId(long capitalInputId) { this.capitalInputId = capitalInputId; }

    public long getRwaResultId() { return rwaResultId; }
    public void setRwaResultId(long rwaResultId) { this.rwaResultId = rwaResultId; }

    public Long getRwaCalculationId() { return rwaCalculationId; }
    public void setRwaCalculationId(Long rwaCalculationId) { this.rwaCalculationId = rwaCalculationId; }

    public BigDecimal getCet1Capital() { return cet1Capital; }
    public void setCet1Capital(BigDecimal cet1Capital) { this.cet1Capital = cet1Capital; }

    public BigDecimal getAdditionalTier1Capital() { return additionalTier1Capital; }
    public void setAdditionalTier1Capital(BigDecimal additionalTier1Capital) { this.additionalTier1Capital = additionalTier1Capital; }

    public BigDecimal getTier1Capital() { return tier1Capital; }
    public void setTier1Capital(BigDecimal tier1Capital) { this.tier1Capital = tier1Capital; }

    public BigDecimal getTier2Capital() { return tier2Capital; }
    public void setTier2Capital(BigDecimal tier2Capital) { this.tier2Capital = tier2Capital; }

    public BigDecimal getTotalCapital() { return totalCapital; }
    public void setTotalCapital(BigDecimal totalCapital) { this.totalCapital = totalCapital; }

    public BigDecimal getTotalRwa() { return totalRwa; }
    public void setTotalRwa(BigDecimal totalRwa) { this.totalRwa = totalRwa; }

    public BigDecimal getCet1Ratio() { return cet1Ratio; }
    public void setCet1Ratio(BigDecimal cet1Ratio) { this.cet1Ratio = cet1Ratio; }

    public BigDecimal getTier1Ratio() { return tier1Ratio; }
    public void setTier1Ratio(BigDecimal tier1Ratio) { this.tier1Ratio = tier1Ratio; }

    public BigDecimal getCapitalAdequacyRatio() { return capitalAdequacyRatio; }
    public void setCapitalAdequacyRatio(BigDecimal capitalAdequacyRatio) { this.capitalAdequacyRatio = capitalAdequacyRatio; }

    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
