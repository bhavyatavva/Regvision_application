package com.regvision.basel4.calculations.entity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class LiquidityResult {
    private long liquidityResultId;
    private long calculationId;
    private long liquidityInputId;
    private BigDecimal hqla;
    private BigDecimal totalCashOutflows;
    private BigDecimal totalCashInflows;
    private BigDecimal netCashOutflows;
    private BigDecimal availableStableFunding;
    private BigDecimal requiredStableFunding;
    private BigDecimal lcrRatio;
    private BigDecimal nsfrRatio;
    private String currencyCode;
    private OffsetDateTime createdAt;

    public LiquidityResult() {
    }

    public long getLiquidityResultId() { return liquidityResultId; }
    public void setLiquidityResultId(long liquidityResultId) { this.liquidityResultId = liquidityResultId; }

    public long getCalculationId() { return calculationId; }
    public void setCalculationId(long calculationId) { this.calculationId = calculationId; }

    public long getLiquidityInputId() { return liquidityInputId; }
    public void setLiquidityInputId(long liquidityInputId) { this.liquidityInputId = liquidityInputId; }

    public BigDecimal getHqla() { return hqla; }
    public void setHqla(BigDecimal hqla) { this.hqla = hqla; }

    public BigDecimal getTotalCashOutflows() { return totalCashOutflows; }
    public void setTotalCashOutflows(BigDecimal totalCashOutflows) { this.totalCashOutflows = totalCashOutflows; }

    public BigDecimal getTotalCashInflows() { return totalCashInflows; }
    public void setTotalCashInflows(BigDecimal totalCashInflows) { this.totalCashInflows = totalCashInflows; }

    public BigDecimal getNetCashOutflows() { return netCashOutflows; }
    public void setNetCashOutflows(BigDecimal netCashOutflows) { this.netCashOutflows = netCashOutflows; }

    public BigDecimal getAvailableStableFunding() { return availableStableFunding; }
    public void setAvailableStableFunding(BigDecimal availableStableFunding) { this.availableStableFunding = availableStableFunding; }

    public BigDecimal getRequiredStableFunding() { return requiredStableFunding; }
    public void setRequiredStableFunding(BigDecimal requiredStableFunding) { this.requiredStableFunding = requiredStableFunding; }

    public BigDecimal getLcrRatio() { return lcrRatio; }
    public void setLcrRatio(BigDecimal lcrRatio) { this.lcrRatio = lcrRatio; }

    public BigDecimal getNsfrRatio() { return nsfrRatio; }
    public void setNsfrRatio(BigDecimal nsfrRatio) { this.nsfrRatio = nsfrRatio; }

    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
