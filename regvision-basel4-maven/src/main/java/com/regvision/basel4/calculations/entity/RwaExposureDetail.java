package com.regvision.basel4.calculations.entity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class RwaExposureDetail {
    private long rwaDetailId;
    private long rwaResultId;
    private long rwaInputId;
    private long exposureId;
    private String riskCategory;
    private String exposureType;
    private BigDecimal exposureAmount;
    private BigDecimal riskWeight;
    private BigDecimal calculatedRwa;
    private String currencyCode;
    private OffsetDateTime createdAt;

    public RwaExposureDetail() {
    }

    public long getRwaDetailId() { return rwaDetailId; }
    public void setRwaDetailId(long rwaDetailId) { this.rwaDetailId = rwaDetailId; }

    public long getRwaResultId() { return rwaResultId; }
    public void setRwaResultId(long rwaResultId) { this.rwaResultId = rwaResultId; }

    public long getRwaInputId() { return rwaInputId; }
    public void setRwaInputId(long rwaInputId) { this.rwaInputId = rwaInputId; }

    public long getExposureId() { return exposureId; }
    public void setExposureId(long exposureId) { this.exposureId = exposureId; }

    public String getRiskCategory() { return riskCategory; }
    public void setRiskCategory(String riskCategory) { this.riskCategory = riskCategory; }

    public String getExposureType() { return exposureType; }
    public void setExposureType(String exposureType) { this.exposureType = exposureType; }

    public BigDecimal getExposureAmount() { return exposureAmount; }
    public void setExposureAmount(BigDecimal exposureAmount) { this.exposureAmount = exposureAmount; }

    public BigDecimal getRiskWeight() { return riskWeight; }
    public void setRiskWeight(BigDecimal riskWeight) { this.riskWeight = riskWeight; }

    public BigDecimal getCalculatedRwa() { return calculatedRwa; }
    public void setCalculatedRwa(BigDecimal calculatedRwa) { this.calculatedRwa = calculatedRwa; }

    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
