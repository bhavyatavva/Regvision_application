package com.regvision.basel4.useraccess.entity;

import java.time.OffsetDateTime;

public class User {
    private Long userId;
    private Long roleId;
    private Long bankId;
    private String organizationalUnit;
    private String dataAccessScope;
    private Long passwordPolicyId;
    private OffsetDateTime passwordPolicyEnforcedAt;
    private String username;
    private String fullName;
    private String email;
    private String mobileNumber;
    private transient String passwordHash;
    private int failedLoginAttempts;
    private boolean locked;
    private OffsetDateTime lockedAt;
    private OffsetDateTime lockedUntil;
    private OffsetDateTime passwordChangedAt;
    private OffsetDateTime passwordExpiryAt;
    private String department;
    private String jobTitle;
    private String employeeCode;
    private String timezone;
    private String preferredLanguage;
    private String profilePicture;
    private Integer sessionTimeoutMinutes;
    private OffsetDateTime lastSignIn;
    private OffsetDateTime profileCreatedAt;
    private OffsetDateTime profileUpdatedAt;
    private String status;
    private String createdBy;
    private OffsetDateTime createdAt;
    private Long updatedBy;
    private OffsetDateTime updatedAt;
    // Joined convenience display fields
    private String roleCode;
    private String roleName;

    public User() {
    }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Long getRoleId() { return roleId; }
    public void setRoleId(Long roleId) { this.roleId = roleId; }

    public Long getBankId() { return bankId; }
    public void setBankId(Long bankId) { this.bankId = bankId; }

    public String getOrganizationalUnit() { return organizationalUnit; }
    public void setOrganizationalUnit(String organizationalUnit) { this.organizationalUnit = organizationalUnit; }

    public String getDataAccessScope() { return dataAccessScope; }
    public void setDataAccessScope(String dataAccessScope) { this.dataAccessScope = dataAccessScope; }

    public Long getPasswordPolicyId() { return passwordPolicyId; }
    public void setPasswordPolicyId(Long passwordPolicyId) { this.passwordPolicyId = passwordPolicyId; }

    public OffsetDateTime getPasswordPolicyEnforcedAt() { return passwordPolicyEnforcedAt; }
    public void setPasswordPolicyEnforcedAt(OffsetDateTime passwordPolicyEnforcedAt) { this.passwordPolicyEnforcedAt = passwordPolicyEnforcedAt; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getMobileNumber() { return mobileNumber; }
    public void setMobileNumber(String mobileNumber) { this.mobileNumber = mobileNumber; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public int getFailedLoginAttempts() { return failedLoginAttempts; }
    public void setFailedLoginAttempts(int failedLoginAttempts) { this.failedLoginAttempts = failedLoginAttempts; }

    public boolean isLocked() { return locked; }
    public void setLocked(boolean locked) { this.locked = locked; }

    public OffsetDateTime getLockedAt() { return lockedAt; }
    public void setLockedAt(OffsetDateTime lockedAt) { this.lockedAt = lockedAt; }

    public OffsetDateTime getLockedUntil() { return lockedUntil; }
    public void setLockedUntil(OffsetDateTime lockedUntil) { this.lockedUntil = lockedUntil; }

    public OffsetDateTime getPasswordChangedAt() { return passwordChangedAt; }
    public void setPasswordChangedAt(OffsetDateTime passwordChangedAt) { this.passwordChangedAt = passwordChangedAt; }

    public OffsetDateTime getPasswordExpiryAt() { return passwordExpiryAt; }
    public void setPasswordExpiryAt(OffsetDateTime passwordExpiryAt) { this.passwordExpiryAt = passwordExpiryAt; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getJobTitle() { return jobTitle; }
    public void setJobTitle(String jobTitle) { this.jobTitle = jobTitle; }

    public String getEmployeeCode() { return employeeCode; }
    public void setEmployeeCode(String employeeCode) { this.employeeCode = employeeCode; }

    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }

    public String getPreferredLanguage() { return preferredLanguage; }
    public void setPreferredLanguage(String preferredLanguage) { this.preferredLanguage = preferredLanguage; }

    public String getProfilePicture() { return profilePicture; }
    public void setProfilePicture(String profilePicture) { this.profilePicture = profilePicture; }

    public Integer getSessionTimeoutMinutes() { return sessionTimeoutMinutes; }
    public void setSessionTimeoutMinutes(Integer sessionTimeoutMinutes) { this.sessionTimeoutMinutes = sessionTimeoutMinutes; }

    public OffsetDateTime getLastSignIn() { return lastSignIn; }
    public void setLastSignIn(OffsetDateTime lastSignIn) { this.lastSignIn = lastSignIn; }

    public OffsetDateTime getProfileCreatedAt() { return profileCreatedAt; }
    public void setProfileCreatedAt(OffsetDateTime profileCreatedAt) { this.profileCreatedAt = profileCreatedAt; }

    public OffsetDateTime getProfileUpdatedAt() { return profileUpdatedAt; }
    public void setProfileUpdatedAt(OffsetDateTime profileUpdatedAt) { this.profileUpdatedAt = profileUpdatedAt; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }

    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }

    public String getRoleCode() { return roleCode; }
    public void setRoleCode(String roleCode) { this.roleCode = roleCode; }

    public String getRoleName() { return roleName; }
    public void setRoleName(String roleName) { this.roleName = roleName; }
}
