package com.regvision.basel4.useraccess.serviceimpl;

import com.regvision.basel4.audit.service.AuditService;
import com.regvision.basel4.audit.serviceimpl.AuditServiceImpl;
import com.regvision.basel4.common.config.TransactionManager;
import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.common.exception.BusinessRuleException;
import com.regvision.basel4.common.exception.UnauthorizedException;
import com.regvision.basel4.common.exception.ValidationException;
import com.regvision.basel4.common.util.PasswordUtil;
import com.regvision.basel4.common.util.ValidationUtil;
import com.regvision.basel4.useraccess.dao.PasswordHistoryDAO;
import com.regvision.basel4.useraccess.dao.PasswordPolicyDAO;
import com.regvision.basel4.useraccess.dao.RoleDAO;
import com.regvision.basel4.useraccess.dao.UserDAO;
import com.regvision.basel4.useraccess.dao.UserSessionDAO;
import com.regvision.basel4.useraccess.daoimpl.PasswordHistoryDAOImpl;
import com.regvision.basel4.useraccess.daoimpl.PasswordPolicyDAOImpl;
import com.regvision.basel4.useraccess.daoimpl.RoleDAOImpl;
import com.regvision.basel4.useraccess.daoimpl.UserDAOImpl;
import com.regvision.basel4.useraccess.daoimpl.UserSessionDAOImpl;
import com.regvision.basel4.useraccess.entity.PasswordHistory;
import com.regvision.basel4.useraccess.entity.PasswordPolicy;
import com.regvision.basel4.useraccess.entity.Role;
import com.regvision.basel4.useraccess.entity.User;
import com.regvision.basel4.useraccess.entity.UserSession;
import com.regvision.basel4.useraccess.service.AuthService;

import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class AuthServiceImpl implements AuthService {
    private final UserDAO userDAO = new UserDAOImpl();
    private final RoleDAO roleDAO = new RoleDAOImpl();
    private final UserSessionDAO sessionDAO = new UserSessionDAOImpl();
    private final PasswordPolicyDAO policyDAO = new PasswordPolicyDAOImpl();
    private final PasswordHistoryDAO historyDAO = new PasswordHistoryDAOImpl();
    private final AuditService auditService = new AuditServiceImpl();

    @Override
    public SessionUser login(String usernameOrEmpId, String rawPassword, String ipAddress, String userAgent) {
        String idErr = ValidationUtil.validateEmployeeId(usernameOrEmpId);
        if (idErr != null) {
            throw new ValidationException(idErr);
        }
        if (rawPassword == null || rawPassword.isEmpty()) {
            throw new ValidationException("Enter your password.");
        }

        String normalized = usernameOrEmpId.trim().toUpperCase();
        Optional<User> optUser = userDAO.findByUsernameOrEmployeeCode(normalized);
        if (optUser.isEmpty()) {
            throw new UnauthorizedException("Invalid Employee ID or password.");
        }

        User user = optUser.get();
        PasswordPolicy policy = policyDAO.findActiveDefaultPolicy().orElse(defaultPolicyFallback());

        if (user.isLocked() && user.getLockedUntil() != null && user.getLockedUntil().isAfter(OffsetDateTime.now())) {
            long mins = Math.max(1, ChronoUnit.MINUTES.between(OffsetDateTime.now(), user.getLockedUntil()) + 1);
            throw new UnauthorizedException("This account is locked after too many failed attempts. Try again in " + mins + " minute(s).");
        }

        if ("INACTIVE".equalsIgnoreCase(user.getStatus()) || "SUSPENDED".equalsIgnoreCase(user.getStatus())) {
            throw new UnauthorizedException("This account is inactive. Contact your administrator.");
        }

        if (user.getRoleId() != null) {
            Optional<Role> roleOpt = roleDAO.findById(user.getRoleId());
            if (roleOpt.isPresent() && !"ACTIVE".equalsIgnoreCase(roleOpt.get().getStatus())) {
                throw new UnauthorizedException("Assigned role is inactive. Contact your administrator.");
            }
        }

        if (!PasswordUtil.verifyPassword(rawPassword, user.getPasswordHash())) {
            int nextAttempts = user.getFailedLoginAttempts() + 1;
            int threshold = policy.getLockoutThreshold();
            if (nextAttempts >= threshold) {
                OffsetDateTime now = OffsetDateTime.now();
                OffsetDateTime until = now.plusMinutes(policy.getLockoutDuration());
                userDAO.recordFailedLogin(user.getUserId(), nextAttempts, true, now, until);
                auditService.log(null, "USER_ACCESS", "LOCKOUT", "USERS", String.valueOf(user.getUserId()),
                    "ACTIVE", "LOCKED", "FAILURE", "Account locked after " + nextAttempts + " failed login attempts for " + normalized, ipAddress);
                throw new UnauthorizedException("Too many failed attempts. The account is locked for " + policy.getLockoutDuration() + " minutes.");
            }
            userDAO.recordFailedLogin(user.getUserId(), nextAttempts, false, null, null);
            int left = threshold - nextAttempts;
            throw new UnauthorizedException("Invalid Employee ID or password. " + left + " attempt(s) remaining.");
        }

        userDAO.resetLockAndTouchLogin(user.getUserId());

        int timeoutMinutes = user.getSessionTimeoutMinutes() != null && user.getSessionTimeoutMinutes() > 0
            ? user.getSessionTimeoutMinutes() : 30;
        UserSession dbSess = new UserSession();
        dbSess.setUserId(user.getUserId());
        dbSess.setSessionTokenHash(PasswordUtil.sha256Hex(UUID.randomUUID().toString() + ":" + user.getUserId()));
        dbSess.setExpiresAt(OffsetDateTime.now().plusMinutes(timeoutMinutes));
        dbSess.setIpAddress(ipAddress);
        dbSess.setDeviceType(detectDevice(userAgent));
        dbSess.setBrowserName(detectBrowser(userAgent));
        long sessionId = sessionDAO.createSession(dbSess);

        SessionUser sessionUser = toSessionUser(user, sessionId, timeoutMinutes);
        auditService.log(sessionUser, "USER_ACCESS", "LOGIN", "USER_SESSION", String.valueOf(sessionId),
            null, "ACTIVE", "SUCCESS", "User signed in: " + user.getUsername(), ipAddress);
        return sessionUser;
    }

    @Override
    public boolean validateAndTouchSession(long dbSessionId) {
        if (dbSessionId <= 0) return false;
        Optional<UserSession> opt = sessionDAO.findById(dbSessionId);
        if (opt.isEmpty()) return false;
        UserSession s = opt.get();
        if (!"ACTIVE".equalsIgnoreCase(s.getSessionStatus())) return false;
        if (s.getExpiresAt() != null && s.getExpiresAt().isBefore(OffsetDateTime.now())) {
            sessionDAO.closeSession(dbSessionId, "EXPIRED");
            return false;
        }
        sessionDAO.touchSession(dbSessionId, OffsetDateTime.now().plusMinutes(30));
        return true;
    }

    @Override
    public void logout(SessionUser actor, String ipAddress) {
        if (actor == null) return;
        if (actor.getDbSessionId() > 0) {
            sessionDAO.closeSession(actor.getDbSessionId(), "LOGGED_OUT");
        }
        auditService.log(actor, "USER_ACCESS", "LOGOUT", "USER_SESSION", String.valueOf(actor.getDbSessionId()),
            "ACTIVE", "LOGGED_OUT", "SUCCESS", "User signed out: " + actor.getUsername(), ipAddress);
    }

    @Override
    public SessionUser updateProfile(SessionUser actor, String fullName, String mobileNumber, String photoDataUrl, String ipAddress) {
        String nameErr = ValidationUtil.validateFullName(fullName);
        if (nameErr != null) throw new ValidationException(nameErr);
        String phoneErr = ValidationUtil.validatePhone(mobileNumber, false);
        if (phoneErr != null) throw new ValidationException(phoneErr);

        User current = userDAO.findById(actor.getUserId())
            .orElseThrow(() -> new BusinessRuleException("User account not found."));

        String cleanName = fullName.trim().replaceAll("\s+", " ");
        String cleanPhone = (mobileNumber == null || mobileNumber.trim().isEmpty())
            ? current.getMobileNumber() : mobileNumber.trim();
        String finalPhoto = photoDataUrl == null ? current.getProfilePicture() : photoDataUrl;
        if (finalPhoto != null && finalPhoto.length() > 250) {
            // Column profile_picture is VARCHAR(255) in script.sql
            finalPhoto = current.getProfilePicture();
        }

        final String photoVal = finalPhoto;
        TransactionManager.executeInTransaction(conn -> {
            userDAO.updateProfile(conn, actor.getUserId(), cleanName, cleanPhone, photoVal, actor.getUserId());
            auditService.logInTransaction(conn, actor, "USER_ACCESS", "UPDATE", "USERS",
                String.valueOf(actor.getUserId()),
                "name=" + current.getFullName() + ", mobile=" + current.getMobileNumber(),
                "name=" + cleanName + ", mobile=" + cleanPhone,
                "SUCCESS", "Profile updated by user", ipAddress);
            return null;
        });

        actor.setFullName(cleanName);
        actor.setMobileNumber(cleanPhone);
        actor.setProfilePicture(finalPhoto);
        return actor;
    }

    @Override
    public void changePassword(SessionUser actor, String currentPassword, String newPassword, String confirmPassword, String ipAddress) {
        if (currentPassword == null || currentPassword.isEmpty()) {
            throw new ValidationException("Enter your current password.");
        }
        if (newPassword == null || !newPassword.equals(confirmPassword)) {
            throw new ValidationException("Passwords do not match.");
        }

        User user = userDAO.findById(actor.getUserId())
            .orElseThrow(() -> new BusinessRuleException("User account not found."));

        if (!PasswordUtil.verifyPassword(currentPassword, user.getPasswordHash())) {
            throw new ValidationException("Current password is incorrect.");
        }
        if (currentPassword.equals(newPassword)) {
            throw new ValidationException("New password must be different from the current password.");
        }

        PasswordPolicy policy = policyDAO.findActiveDefaultPolicy().orElse(defaultPolicyFallback());
        String complexityErr = ValidationUtil.validatePasswordComplexity(newPassword, policy.getMinimumLength(), policy.getMaximumLength());
        if (complexityErr != null) {
            throw new ValidationException(complexityErr);
        }

        List<PasswordHistory> recent = historyDAO.findRecentByUserId(user.getUserId(), Math.max(1, policy.getPasswordHistoryCount()));
        for (PasswordHistory ph : recent) {
            if (PasswordUtil.verifyPassword(newPassword, ph.getPasswordHash())) {
                throw new BusinessRuleException("Password reuse is not permitted. Choose a password not used recently.");
            }
        }

        String newHash = PasswordUtil.hashPassword(newPassword);
        OffsetDateTime expiry = policy.getExpiryDays() > 0 ? OffsetDateTime.now().plusDays(policy.getExpiryDays()) : null;

        TransactionManager.executeInTransaction(conn -> {
            userDAO.updatePassword(conn, user.getUserId(), newHash, expiry, actor.getUserId());
            historyDAO.insert(conn, user.getUserId(), newHash, policy.getPolicyId());
            auditService.logInTransaction(conn, actor, "USER_ACCESS", "PASSWORD_CHANGE", "USERS",
                String.valueOf(user.getUserId()), "REDACTED", "REDACTED",
                "SUCCESS", "User password changed", ipAddress);
            return null;
        });
    }

    private SessionUser toSessionUser(User u, long dbSessionId, int timeoutMinutes) {
        SessionUser su = new SessionUser();
        su.setUserId(u.getUserId());
        su.setRoleId(u.getRoleId() == null ? 0L : u.getRoleId());
        su.setBankId(u.getBankId());
        su.setUsername(u.getUsername());
        su.setEmployeeId(u.getEmployeeCode() != null ? u.getEmployeeCode() : u.getUsername());
        su.setFullName(u.getFullName());
        su.setEmail(u.getEmail());
        su.setDepartment(u.getDepartment());
        su.setMobileNumber(u.getMobileNumber());
        su.setRoleCode(u.getRoleCode());
        su.setRoleName(u.getRoleName());
        su.setDataAccessScope(u.getDataAccessScope());
        su.setSessionTimeoutMinutes(timeoutMinutes);
        su.setDbSessionId(dbSessionId);
        su.setLoginTime(OffsetDateTime.now().toString());
        su.setProfilePicture(u.getProfilePicture());
        return su;
    }

    private PasswordPolicy defaultPolicyFallback() {
        PasswordPolicy p = new PasswordPolicy();
        p.setMinimumLength(8);
        p.setMaximumLength(64);
        p.setPasswordHistoryCount(3);
        p.setExpiryDays(90);
        p.setLockoutThreshold(5);
        p.setLockoutDuration(15);
        return p;
    }

    private String detectDevice(String ua) {
        if (ua == null) return "WEB";
        String lower = ua.toLowerCase();
        return (lower.contains("mobile") || lower.contains("android") || lower.contains("iphone")) ? "MOBILE" : "DESKTOP";
    }

    private String detectBrowser(String ua) {
        if (ua == null) return "Unknown";
        if (ua.contains("Edg")) return "Edge";
        if (ua.contains("Chrome")) return "Chrome";
        if (ua.contains("Firefox")) return "Firefox";
        if (ua.contains("Safari")) return "Safari";
        return "Other";
    }
}
