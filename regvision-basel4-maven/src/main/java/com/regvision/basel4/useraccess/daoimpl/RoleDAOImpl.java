package com.regvision.basel4.useraccess.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.useraccess.dao.RoleDAO;
import com.regvision.basel4.useraccess.entity.Role;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class RoleDAOImpl implements RoleDAO {
    private static final String BASE_SELECT =
        "SELECT r.role_id, r.role_code, r.role_name, r.description, r.status, r.created_by, " +
        "r.created_at, r.updated_by, r.updated_at, " +
        "(SELECT COUNT(*) FROM USERS u WHERE u.role_id = r.role_id) AS assigned_users_count " +
        "FROM ROLES r ";

    @Override
    public List<Role> findAllWithUserCount() {
        List<Role> roles = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "ORDER BY r.role_id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                roles.add(mapRow(rs));
            }
            return roles;
        } catch (SQLException e) {
            throw new DataAccessException("Error querying ROLES: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Role> findByCode(String roleCode) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE r.role_code = ?")) {
            ps.setString(1, roleCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error finding role by code: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Role> findById(long roleId) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE r.role_id = ?")) {
            ps.setLong(1, roleId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error finding role by id: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean updateRole(long roleId, String description, String status, long updatedBy) {
        String sql = "UPDATE ROLES SET description = ?, status = ?, updated_by = ?, updated_at = CURRENT_TIMESTAMP WHERE role_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, description);
            ps.setString(2, status);
            ps.setLong(3, updatedBy);
            ps.setLong(4, roleId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Error updating ROLES: " + e.getMessage(), e);
        }
    }

    private Role mapRow(ResultSet rs) throws SQLException {
        Role r = new Role();
        r.setRoleId(rs.getLong("role_id"));
        r.setRoleCode(rs.getString("role_code"));
        r.setRoleName(rs.getString("role_name"));
        r.setDescription(rs.getString("description"));
        r.setStatus(rs.getString("status"));
        r.setCreatedBy(rs.getString("created_by"));
        r.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        long upd = rs.getLong("updated_by");
        r.setUpdatedBy(rs.wasNull() ? null : upd);
        r.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        r.setAssignedUsersCount(rs.getInt("assigned_users_count"));
        return r;
    }
}
