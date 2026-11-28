package com.regvision.basel4.configmgmt.entity;

import java.time.OffsetDateTime;

public class Bank {
    private long bankId;
    private String bankCode;
    private String bankName;
    private String status;
    private OffsetDateTime createdAt;
    private String createdBy;

    public Bank() {
    }

    public long getBankId() { return bankId; }
    public void setBankId(long bankId) { this.bankId = bankId; }

    public String getBankCode() { return bankCode; }
    public void setBankCode(String bankCode) { this.bankCode = bankCode; }

    public String getBankName() { return bankName; }
    public void setBankName(String bankName) { this.bankName = bankName; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
}
