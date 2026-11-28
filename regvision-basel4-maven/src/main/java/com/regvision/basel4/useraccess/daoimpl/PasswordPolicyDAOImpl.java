package com.regvision.basel4.useraccess.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.useraccess.dao.PasswordPolicyDAO;
import com.regvision.basel4.useraccess.entity.PasswordPolicy;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Optional;

public class PasswordPolicyDAOImpl implements PasswordPolicyDAO {
    @Override
    public Optional<PasswordPolicy> findActiveDefaultPolicy() {
        String sql = "SELECT policy_id, policy_scope, version_no, minimum_length, maximum_length, " +
                     "password_history_count, expiry_days, lockout_threshold, lockout_duration, " +
                     "effective_from, effective_to, status FROM PASSWORD_POLICY " +
                     "WHERE policy_scope = 'DEFAULT' AND status = 'ACTIVE' ORDER BY version_no DESC LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) return Optional.empty();
            PasswordPolicy p = new PasswordPolicy();
            p.setPolicyId(rs.getLong("policy_id"));
            p.setPolicyScope(rs.getString("policy_scope"));
            p.setVersionNo(rs.getInt("version_no"));
            p.setMinimumLength(rs.getInt("minimum_length"));
            p.setMaximumLength(rs.getInt("maximum_length"));
            p.setPasswordHistoryCount(rs.getInt("password_history_count"));
            p.setExpiryDays(rs.getInt("expiry_days"));
            p.setLockoutThreshold(rs.getInt("lockout_threshold"));
            p.setLockoutDuration(rs.getInt("lockout_duration"));
            p.setEffectiveFrom(rs.getObject("effective_from", OffsetDateTime.class));
            p.setEffectiveTo(rs.getObject("effective_to", OffsetDateTime.class));
            p.setStatus(rs.getString("status"));
            return Optional.of(p);
        } catch (SQLException e) {
            throw new DataAccessException("Error reading PASSWORD_POLICY: " + e.getMessage(), e);
        }
    }
}
