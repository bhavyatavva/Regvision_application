package com.regvision.basel4.useraccess.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.common.exception.DuplicateRecordException;
import com.regvision.basel4.useraccess.dao.UserDAO;
import com.regvision.basel4.useraccess.entity.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserDAOImpl implements UserDAO {
    private static final String BASE_SELECT =
        "SELECT u.user_id, u.role_id, u.bank_id, u.organizational_unit, u.data_access_scope, " +
        "u.password_policy_id, u.password_policy_enforced_at, u.username, u.full_name, u.email, " +
        "u.mobile_number, u.password_hash, u.failed_login_attempts, u.is_locked, u.locked_at, " +
        "u.locked_until, u.password_changed_at, u.password_expiry_at, u.department, u.job_title, " +
        "u.employee_code, u.timezone, u.preferred_language, u.profile_picture, u.session_timeout_minutes, " +
        "u.last_sign_in, u.profile_created_at, u.profile_updated_at, u.status, u.created_by, " +
        "u.created_at, u.updated_by, u.updated_at, r.role_code, r.role_name " +
        "FROM USERS u LEFT JOIN ROLES r ON r.role_id = u.role_id ";

    @Override
    public Optional<User> findByUsernameOrEmployeeCode(String username) {
        String sql = BASE_SELECT + "WHERE UPPER(u.username) = UPPER(?) OR UPPER(u.employee_code) = UPPER(?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error finding user: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<User> findById(long userId) {
        String sql = BASE_SELECT + "WHERE u.user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error finding user by id: " + e.getMessage(), e);
        }
    }

    @Override
    public List<User> findAll() {
        List<User> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "ORDER BY u.user_id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error listing USERS: " + e.getMessage(), e);
        }
    }

    @Override
    public long createUser(Connection conn, User user) {
        String sql =
            "INSERT INTO USERS (role_id, bank_id, organizational_unit, data_access_scope, password_policy_id, " +
            "username, full_name, email, mobile_number, password_hash, department, job_title, employee_code, " +
            "session_timeout_minutes, status, created_by) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, user.getRoleId());
            if (user.getBankId() != null) ps.setLong(2, user.getBankId());
            else ps.setNull(2, Types.BIGINT);
            ps.setString(3, user.getOrganizationalUnit());
            ps.setString(4, user.getDataAccessScope() == null ? "GLOBAL_ALL_BANKS" : user.getDataAccessScope());
            if (user.getPasswordPolicyId() != null) ps.setLong(5, user.getPasswordPolicyId());
            else ps.setNull(5, Types.BIGINT);
            ps.setString(6, user.getUsername());
            ps.setString(7, user.getFullName());
            ps.setString(8, user.getEmail());
            ps.setString(9, user.getMobileNumber() == null ? "+91-9000000000" : user.getMobileNumber());
            ps.setString(10, user.getPasswordHash());
            ps.setString(11, user.getDepartment());
            ps.setString(12, user.getJobTitle());
            ps.setString(13, user.getEmployeeCode());
            ps.setInt(14, user.getSessionTimeoutMinutes() == null ? 30 : user.getSessionTimeoutMinutes());
            ps.setString(15, user.getStatus() == null ? "ACTIVE" : user.getStatus());
            ps.setString(16, user.getCreatedBy());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    long id = keys.getLong(1);
                    user.setUserId(id);
                    return id;
                }
            }
            return 0L;
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                throw new DuplicateRecordException("Username or email already exists.", e);
            }
            throw new DataAccessException("Error creating user: " + e.getMessage(), e);
        }
    }

    @Override
    public void updateUserStatusAndName(Connection conn, long userId, String fullName, String status, long updatedBy) {
        // Respect CK_USERS_LOCK_CONSISTENCY: unlocking clears locked flags when moving out of LOCKED
        String sql = "UPDATE USERS SET full_name = ?, status = ?, is_locked = FALSE, locked_at = NULL, " +
                     "locked_until = NULL, failed_login_attempts = 0, updated_by = ?, updated_at = CURRENT_TIMESTAMP " +
                     "WHERE user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, status);
            ps.setLong(3, updatedBy);
            ps.setLong(4, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error updating user: " + e.getMessage(), e);
        }
    }

    @Override
    public void updateProfile(Connection conn, long userId, String fullName, String mobileNumber, String profilePicture, long updatedBy) {
        String sql = "UPDATE USERS SET full_name = ?, mobile_number = ?, profile_picture = ?, " +
                     "profile_updated_at = CURRENT_TIMESTAMP, updated_by = ?, updated_at = CURRENT_TIMESTAMP " +
                     "WHERE user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, mobileNumber);
            ps.setString(3, profilePicture);
            ps.setLong(4, updatedBy);
            ps.setLong(5, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error updating profile: " + e.getMessage(), e);
        }
    }

    @Override
    public void updatePassword(Connection conn, long userId, String newPasswordHash, OffsetDateTime expiryAt, long updatedBy) {
        String sql = "UPDATE USERS SET password_hash = ?, password_changed_at = CURRENT_TIMESTAMP, " +
                     "password_expiry_at = ?, updated_by = ?, updated_at = CURRENT_TIMESTAMP WHERE user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newPasswordHash);
            if (expiryAt != null) ps.setObject(2, expiryAt);
            else ps.setNull(2, Types.TIMESTAMP_WITH_TIMEZONE);
            ps.setLong(3, updatedBy);
            ps.setLong(4, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error updating password: " + e.getMessage(), e);
        }
    }

    @Override
    public void recordFailedLogin(long userId, int attempts, boolean locked, OffsetDateTime lockedAt, OffsetDateTime lockedUntil) {
        String sql = locked
            ? "UPDATE USERS SET failed_login_attempts = ?, is_locked = TRUE, status = 'LOCKED', locked_at = ?, locked_until = ? WHERE user_id = ?"
            : "UPDATE USERS SET failed_login_attempts = ? WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, attempts);
            if (locked) {
                ps.setObject(2, lockedAt);
                ps.setObject(3, lockedUntil);
                ps.setLong(4, userId);
            } else {
                ps.setLong(2, userId);
            }
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error recording failed login: " + e.getMessage(), e);
        }
    }

    @Override
    public void resetLockAndTouchLogin(long userId) {
        String sql = "UPDATE USERS SET failed_login_attempts = 0, is_locked = FALSE, locked_at = NULL, locked_until = NULL, " +
                     "status = CASE WHEN status = 'LOCKED' THEN 'ACTIVE' ELSE status END, " +
                     "last_sign_in = CURRENT_TIMESTAMP WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error touching sign-in timestamp: " + e.getMessage(), e);
        }
    }

    private User mapRow(ResultSet rs) throws SQLException {
        User u = new User();
        u.setUserId(rs.getLong("user_id"));
        long roleId = rs.getLong("role_id");
        u.setRoleId(rs.wasNull() ? null : roleId);
        long bankId = rs.getLong("bank_id");
        u.setBankId(rs.wasNull() ? null : bankId);
        u.setOrganizationalUnit(rs.getString("organizational_unit"));
        u.setDataAccessScope(rs.getString("data_access_scope"));
        long policyId = rs.getLong("password_policy_id");
        u.setPasswordPolicyId(rs.wasNull() ? null : policyId);
        u.setPasswordPolicyEnforcedAt(rs.getObject("password_policy_enforced_at", OffsetDateTime.class));
        u.setUsername(rs.getString("username"));
        u.setFullName(rs.getString("full_name"));
        u.setEmail(rs.getString("email"));
        u.setMobileNumber(rs.getString("mobile_number"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setFailedLoginAttempts(rs.getInt("failed_login_attempts"));
        u.setLocked(rs.getBoolean("is_locked"));
        u.setLockedAt(rs.getObject("locked_at", OffsetDateTime.class));
        u.setLockedUntil(rs.getObject("locked_until", OffsetDateTime.class));
        u.setPasswordChangedAt(rs.getObject("password_changed_at", OffsetDateTime.class));
        u.setPasswordExpiryAt(rs.getObject("password_expiry_at", OffsetDateTime.class));
        u.setDepartment(rs.getString("department"));
        u.setJobTitle(rs.getString("job_title"));
        u.setEmployeeCode(rs.getString("employee_code"));
        u.setTimezone(rs.getString("timezone"));
        u.setPreferredLanguage(rs.getString("preferred_language"));
        u.setProfilePicture(rs.getString("profile_picture"));
        int timeout = rs.getInt("session_timeout_minutes");
        u.setSessionTimeoutMinutes(rs.wasNull() ? null : timeout);
        u.setLastSignIn(rs.getObject("last_sign_in", OffsetDateTime.class));
        u.setProfileCreatedAt(rs.getObject("profile_created_at", OffsetDateTime.class));
        u.setProfileUpdatedAt(rs.getObject("profile_updated_at", OffsetDateTime.class));
        u.setStatus(rs.getString("status"));
        u.setCreatedBy(rs.getString("created_by"));
        u.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        long upd = rs.getLong("updated_by");
        u.setUpdatedBy(rs.wasNull() ? null : upd);
        u.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        u.setRoleCode(rs.getString("role_code"));
        u.setRoleName(rs.getString("role_name"));
        return u;
    }
}
