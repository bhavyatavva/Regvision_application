package com.regvision.basel4.useraccess.serviceimpl;

import com.regvision.basel4.audit.service.AuditService;
import com.regvision.basel4.audit.serviceimpl.AuditServiceImpl;
import com.regvision.basel4.common.config.TransactionManager;
import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.common.exception.BusinessRuleException;
import com.regvision.basel4.common.exception.DuplicateRecordException;
import com.regvision.basel4.common.exception.ValidationException;
import com.regvision.basel4.common.util.PasswordUtil;
import com.regvision.basel4.common.util.ValidationUtil;
import com.regvision.basel4.useraccess.dao.PasswordHistoryDAO;
import com.regvision.basel4.useraccess.dao.PasswordPolicyDAO;
import com.regvision.basel4.useraccess.dao.RoleDAO;
import com.regvision.basel4.useraccess.dao.UserDAO;
import com.regvision.basel4.useraccess.dao.UserNotificationDAO;
import com.regvision.basel4.useraccess.daoimpl.PasswordHistoryDAOImpl;
import com.regvision.basel4.useraccess.daoimpl.PasswordPolicyDAOImpl;
import com.regvision.basel4.useraccess.daoimpl.RoleDAOImpl;
import com.regvision.basel4.useraccess.daoimpl.UserDAOImpl;
import com.regvision.basel4.useraccess.daoimpl.UserNotificationDAOImpl;
import com.regvision.basel4.useraccess.entity.PasswordPolicy;
import com.regvision.basel4.useraccess.entity.Role;
import com.regvision.basel4.useraccess.entity.User;
import com.regvision.basel4.useraccess.entity.UserNotification;
import com.regvision.basel4.useraccess.service.UserAccessService;

import java.util.List;
import java.util.Optional;

public class UserAccessServiceImpl implements UserAccessService {
    private static final String INITIAL_TEMP_PASSWORD = "Basel@123";

    private final UserDAO userDAO = new UserDAOImpl();
    private final RoleDAO roleDAO = new RoleDAOImpl();
    private final PasswordPolicyDAO policyDAO = new PasswordPolicyDAOImpl();
    private final PasswordHistoryDAO historyDAO = new PasswordHistoryDAOImpl();
    private final UserNotificationDAO notificationDAO = new UserNotificationDAOImpl();
    private final AuditService auditService = new AuditServiceImpl();

    @Override
    public List<User> listUsers() {
        return userDAO.findAll();
    }

    @Override
    public User createUser(SessionUser actor, String username, String fullName, String roleCode, String status, String ipAddress) {
        String idErr = ValidationUtil.validateEmployeeId(username);
        if (idErr != null) throw new ValidationException(idErr);
        String nameErr = ValidationUtil.validateFullName(fullName);
        if (nameErr != null) throw new ValidationException(nameErr);
        if (roleCode == null || roleCode.isBlank()) throw new ValidationException("Role is required.");

        String normUser = username.trim().toUpperCase();
        if (userDAO.findByUsernameOrEmployeeCode(normUser).isPresent()) {
            throw new DuplicateRecordException("Username already exists: " + normUser);
        }

        Role role = roleDAO.findByCode(roleCode.trim())
            .orElseThrow(() -> new ValidationException("Selected role does not exist: " + roleCode));
        Optional<PasswordPolicy> policyOpt = policyDAO.findActiveDefaultPolicy();

        String normalizedStatus = "INACTIVE".equalsIgnoreCase(status) ? "INACTIVE" : "ACTIVE";
        String passwordHash = PasswordUtil.hashPassword(INITIAL_TEMP_PASSWORD);

        User u = new User();
        u.setRoleId(role.getRoleId());
        u.setBankId(actor.getBankId());
        u.setDataAccessScope("GLOBAL_ALL_BANKS");
        u.setPasswordPolicyId(policyOpt.map(PasswordPolicy::getPolicyId).orElse(null));
        u.setUsername(normUser);
        u.setEmployeeCode(normUser);
        u.setFullName(fullName.trim().replaceAll("\s+", " "));
        u.setEmail(normUser.toLowerCase() + "@baseltrack.com");
        u.setMobileNumber("+91-9000000000");
        u.setPasswordHash(passwordHash);
        u.setDepartment(role.getRoleName());
        u.setJobTitle(role.getRoleName());
        u.setSessionTimeoutMinutes(30);
        u.setStatus(normalizedStatus);
        u.setCreatedBy(actor.getEmployeeId());

        Long createdId = TransactionManager.executeInTransaction(conn -> {
            long newId = userDAO.createUser(conn, u);
            historyDAO.insert(conn, newId, passwordHash, u.getPasswordPolicyId());
            auditService.logInTransaction(conn, actor, "USER_ACCESS", "CREATE", "USERS", String.valueOf(newId),
                null, "username=" + u.getUsername() + ", role=" + role.getRoleCode() + ", status=" + normalizedStatus,
                "SUCCESS", "Created user " + u.getUsername(), ipAddress);
            return newId;
        });

        return userDAO.findById(createdId).orElse(u);
    }

    @Override
    public User updateUser(SessionUser actor, long userId, String fullName, String status, String ipAddress) {
        String nameErr = ValidationUtil.validateFullName(fullName);
        if (nameErr != null) throw new ValidationException(nameErr);

        User existing = userDAO.findById(userId)
            .orElseThrow(() -> new BusinessRuleException("User not found."));

        String normalizedStatus = "INACTIVE".equalsIgnoreCase(status) ? "INACTIVE" : "ACTIVE";
        String cleanName = fullName.trim().replaceAll("\s+", " ");

        TransactionManager.executeInTransaction(conn -> {
            userDAO.updateUserStatusAndName(conn, userId, cleanName, normalizedStatus, actor.getUserId());
            auditService.logInTransaction(conn, actor, "USER_ACCESS", "UPDATE", "USERS", String.valueOf(userId),
                "fullName=" + existing.getFullName() + ", status=" + existing.getStatus(),
                "fullName=" + cleanName + ", status=" + normalizedStatus,
                "SUCCESS", "Updated user " + existing.getUsername(), ipAddress);
            return null;
        });

        return userDAO.findById(userId).orElse(existing);
    }

    @Override
    public List<Role> listRoles() {
        return roleDAO.findAllWithUserCount();
    }

    @Override
    public Role updateRole(SessionUser actor, String roleCode, String description, String status, String ipAddress) {
        if (description == null || description.trim().isEmpty()) {
            throw new ValidationException("Description is required.");
        }
        Role existing = roleDAO.findByCode(roleCode)
            .orElseThrow(() -> new BusinessRuleException("Role not found: " + roleCode));
        String normalizedStatus = "INACTIVE".equalsIgnoreCase(status) ? "INACTIVE" : "ACTIVE";

        TransactionManager.executeInTransaction(conn -> {
            roleDAO.updateRole(existing.getRoleId(), description.trim(), normalizedStatus, actor.getUserId());
            auditService.logInTransaction(conn, actor, "USER_ACCESS", "UPDATE", "ROLES", String.valueOf(existing.getRoleId()),
                "description=" + existing.getDescription() + ", status=" + existing.getStatus(),
                "description=" + description.trim() + ", status=" + normalizedStatus,
                "SUCCESS", "Updated role " + existing.getRoleCode(), ipAddress);
            return null;
        });

        return roleDAO.findByCode(roleCode).orElse(existing);
    }

    @Override
    public List<UserNotification> listNotifications(long userId) {
        return notificationDAO.findByUserId(userId, 50);
    }

    @Override
    public boolean markNotificationRead(long userId, long notificationId) {
        return notificationDAO.markAsRead(notificationId, userId);
    }
}
