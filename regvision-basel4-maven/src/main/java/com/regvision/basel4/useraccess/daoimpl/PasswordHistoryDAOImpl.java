package com.regvision.basel4.useraccess.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.useraccess.dao.PasswordHistoryDAO;
import com.regvision.basel4.useraccess.entity.PasswordHistory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

public class PasswordHistoryDAOImpl implements PasswordHistoryDAO {
    @Override
    public List<PasswordHistory> findRecentByUserId(long userId, int limit) {
        String sql = "SELECT password_history_id, user_id, password_hash, policy_id, created_at " +
                     "FROM PASSWORD_HISTORY WHERE user_id = ? ORDER BY created_at DESC LIMIT ?";
        List<PasswordHistory> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setInt(2, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PasswordHistory ph = new PasswordHistory();
                    ph.setPasswordHistoryId(rs.getLong("password_history_id"));
                    ph.setUserId(rs.getLong("user_id"));
                    ph.setPasswordHash(rs.getString("password_hash"));
                    long pid = rs.getLong("policy_id");
                    ph.setPolicyId(rs.wasNull() ? null : pid);
                    ph.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                    list.add(ph);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error reading PASSWORD_HISTORY: " + e.getMessage(), e);
        }
    }

    @Override
    public void insert(Connection conn, long userId, String passwordHash, Long policyId) {
        String sql = "INSERT INTO PASSWORD_HISTORY (user_id, password_hash, policy_id) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setString(2, passwordHash);
            if (policyId != null) ps.setLong(3, policyId);
            else ps.setNull(3, Types.BIGINT);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error inserting PASSWORD_HISTORY: " + e.getMessage(), e);
        }
    }
}
