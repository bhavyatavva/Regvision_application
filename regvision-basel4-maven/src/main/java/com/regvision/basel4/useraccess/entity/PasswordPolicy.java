package com.regvision.basel4.useraccess.entity;

import java.time.OffsetDateTime;

public class PasswordPolicy {
    private Long policyId;
    private String policyScope;
    private int versionNo;
    private int minimumLength;
    private int maximumLength;
    private int passwordHistoryCount;
    private int expiryDays;
    private int lockoutThreshold;
    private int lockoutDuration;
    private OffsetDateTime effectiveFrom;
    private OffsetDateTime effectiveTo;
    private String status;

    public PasswordPolicy() {
    }

    public Long getPolicyId() { return policyId; }
    public void setPolicyId(Long policyId) { this.policyId = policyId; }

    public String getPolicyScope() { return policyScope; }
    public void setPolicyScope(String policyScope) { this.policyScope = policyScope; }

    public int getVersionNo() { return versionNo; }
    public void setVersionNo(int versionNo) { this.versionNo = versionNo; }

    public int getMinimumLength() { return minimumLength; }
    public void setMinimumLength(int minimumLength) { this.minimumLength = minimumLength; }

    public int getMaximumLength() { return maximumLength; }
    public void setMaximumLength(int maximumLength) { this.maximumLength = maximumLength; }

    public int getPasswordHistoryCount() { return passwordHistoryCount; }
    public void setPasswordHistoryCount(int passwordHistoryCount) { this.passwordHistoryCount = passwordHistoryCount; }

    public int getExpiryDays() { return expiryDays; }
    public void setExpiryDays(int expiryDays) { this.expiryDays = expiryDays; }

    public int getLockoutThreshold() { return lockoutThreshold; }
    public void setLockoutThreshold(int lockoutThreshold) { this.lockoutThreshold = lockoutThreshold; }

    public int getLockoutDuration() { return lockoutDuration; }
    public void setLockoutDuration(int lockoutDuration) { this.lockoutDuration = lockoutDuration; }

    public OffsetDateTime getEffectiveFrom() { return effectiveFrom; }
    public void setEffectiveFrom(OffsetDateTime effectiveFrom) { this.effectiveFrom = effectiveFrom; }

    public OffsetDateTime getEffectiveTo() { return effectiveTo; }
    public void setEffectiveTo(OffsetDateTime effectiveTo) { this.effectiveTo = effectiveTo; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
