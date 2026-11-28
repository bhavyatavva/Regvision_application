package com.regvision.basel4.useraccess.entity;

import java.time.OffsetDateTime;

public class PasswordHistory {
    private Long passwordHistoryId;
    private Long userId;
    private String passwordHash;
    private Long policyId;
    private OffsetDateTime createdAt;

    public PasswordHistory() {
    }

    public Long getPasswordHistoryId() { return passwordHistoryId; }
    public void setPasswordHistoryId(Long passwordHistoryId) { this.passwordHistoryId = passwordHistoryId; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public Long getPolicyId() { return policyId; }
    public void setPolicyId(Long policyId) { this.policyId = policyId; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
