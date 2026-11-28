package com.regvision.basel4.useraccess.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.useraccess.dao.UserSessionDAO;
import com.regvision.basel4.useraccess.entity.UserSession;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.OffsetDateTime;
import java.util.Optional;

public class UserSessionDAOImpl implements UserSessionDAO {
    @Override
    public long createSession(UserSession s) {
        String sql = "INSERT INTO USER_SESSION (user_id, session_token_hash, last_activity_at, expires_at, ip_address, device_type, browser_name, session_status) " +
                     "VALUES (?, ?, CURRENT_TIMESTAMP, ?, ?, ?, ?, 'ACTIVE')";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, s.getUserId());
            ps.setString(2, s.getSessionTokenHash());
            ps.setObject(3, s.getExpiresAt());
            ps.setString(4, s.getIpAddress());
            ps.setString(5, s.getDeviceType());
            ps.setString(6, s.getBrowserName());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    long id = keys.getLong(1);
                    s.setSessionId(id);
                    return id;
                }
            }
            return 0L;
        } catch (SQLException e) {
            throw new DataAccessException("Error creating USER_SESSION: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<UserSession> findById(long sessionId) {
        String sql = "SELECT session_id, user_id, session_token_hash, login_time, last_activity_at, logout_time, " +
                     "expires_at, ip_address, device_type, browser_name, session_status FROM USER_SESSION WHERE session_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, sessionId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                UserSession s = new UserSession();
                s.setSessionId(rs.getLong("session_id"));
                s.setUserId(rs.getLong("user_id"));
                s.setSessionTokenHash(rs.getString("session_token_hash"));
                s.setLoginTime(rs.getObject("login_time", OffsetDateTime.class));
                s.setLastActivityAt(rs.getObject("last_activity_at", OffsetDateTime.class));
                s.setLogoutTime(rs.getObject("logout_time", OffsetDateTime.class));
                s.setExpiresAt(rs.getObject("expires_at", OffsetDateTime.class));
                s.setIpAddress(rs.getString("ip_address"));
                s.setDeviceType(rs.getString("device_type"));
                s.setBrowserName(rs.getString("browser_name"));
                s.setSessionStatus(rs.getString("session_status"));
                return Optional.of(s);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error reading USER_SESSION: " + e.getMessage(), e);
        }
    }

    @Override
    public void touchSession(long sessionId, OffsetDateTime newExpiresAt) {
        String sql = "UPDATE USER_SESSION SET last_activity_at = CURRENT_TIMESTAMP, expires_at = ? " +
                     "WHERE session_id = ? AND session_status = 'ACTIVE'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, newExpiresAt);
            ps.setLong(2, sessionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error updating USER_SESSION: " + e.getMessage(), e);
        }
    }

    @Override
    public void closeSession(long sessionId, String status) {
        String sql = "LOGGED_OUT".equals(status)
            ? "UPDATE USER_SESSION SET session_status = 'LOGGED_OUT', logout_time = CURRENT_TIMESTAMP WHERE session_id = ? AND session_status = 'ACTIVE'"
            : "UPDATE USER_SESSION SET session_status = ? WHERE session_id = ? AND session_status = 'ACTIVE'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if ("LOGGED_OUT".equals(status)) {
                ps.setLong(1, sessionId);
            } else {
                ps.setString(1, status);
                ps.setLong(2, sessionId);
            }
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error closing USER_SESSION: " + e.getMessage(), e);
        }
    }
}
