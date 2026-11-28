package com.regvision.basel4.useraccess.entity;

import java.time.OffsetDateTime;

public class UserSession {
    private Long sessionId;
    private Long userId;
    private String sessionTokenHash;
    private OffsetDateTime loginTime;
    private OffsetDateTime lastActivityAt;
    private OffsetDateTime logoutTime;
    private OffsetDateTime expiresAt;
    private String ipAddress;
    private String deviceType;
    private String browserName;
    private String sessionStatus;

    public UserSession() {
    }

    public Long getSessionId() { return sessionId; }
    public void setSessionId(Long sessionId) { this.sessionId = sessionId; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getSessionTokenHash() { return sessionTokenHash; }
    public void setSessionTokenHash(String sessionTokenHash) { this.sessionTokenHash = sessionTokenHash; }

    public OffsetDateTime getLoginTime() { return loginTime; }
    public void setLoginTime(OffsetDateTime loginTime) { this.loginTime = loginTime; }

    public OffsetDateTime getLastActivityAt() { return lastActivityAt; }
    public void setLastActivityAt(OffsetDateTime lastActivityAt) { this.lastActivityAt = lastActivityAt; }

    public OffsetDateTime getLogoutTime() { return logoutTime; }
    public void setLogoutTime(OffsetDateTime logoutTime) { this.logoutTime = logoutTime; }

    public OffsetDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(OffsetDateTime expiresAt) { this.expiresAt = expiresAt; }

    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }

    public String getDeviceType() { return deviceType; }
    public void setDeviceType(String deviceType) { this.deviceType = deviceType; }

    public String getBrowserName() { return browserName; }
    public void setBrowserName(String browserName) { this.browserName = browserName; }

    public String getSessionStatus() { return sessionStatus; }
    public void setSessionStatus(String sessionStatus) { this.sessionStatus = sessionStatus; }
}
