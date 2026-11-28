package com.regvision.basel4.calculations.entity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class RwaResult {
    private long rwaResultId;
    private long calculationId;
    private BigDecimal creditRiskRwa = BigDecimal.ZERO;
    private BigDecimal marketRiskRwa = BigDecimal.ZERO;
    private BigDecimal operationalRiskRwa = BigDecimal.ZERO;
    private BigDecimal totalRwa = BigDecimal.ZERO;
    private String currencyCode;
    private OffsetDateTime createdAt;

    public RwaResult() {
    }

    public long getRwaResultId() { return rwaResultId; }
    public void setRwaResultId(long rwaResultId) { this.rwaResultId = rwaResultId; }

    public long getCalculationId() { return calculationId; }
    public void setCalculationId(long calculationId) { this.calculationId = calculationId; }

    public BigDecimal getCreditRiskRwa() { return creditRiskRwa; }
    public void setCreditRiskRwa(BigDecimal creditRiskRwa) { this.creditRiskRwa = creditRiskRwa; }

    public BigDecimal getMarketRiskRwa() { return marketRiskRwa; }
    public void setMarketRiskRwa(BigDecimal marketRiskRwa) { this.marketRiskRwa = marketRiskRwa; }

    public BigDecimal getOperationalRiskRwa() { return operationalRiskRwa; }
    public void setOperationalRiskRwa(BigDecimal operationalRiskRwa) { this.operationalRiskRwa = operationalRiskRwa; }

    public BigDecimal getTotalRwa() { return totalRwa; }
    public void setTotalRwa(BigDecimal totalRwa) { this.totalRwa = totalRwa; }

    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
