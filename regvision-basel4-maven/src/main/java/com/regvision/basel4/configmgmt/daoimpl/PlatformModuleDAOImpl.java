package com.regvision.basel4.configmgmt.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.configmgmt.dao.PlatformModuleDAO;
import com.regvision.basel4.configmgmt.entity.PlatformModule;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PlatformModuleDAOImpl implements PlatformModuleDAO {
    private static final String BASE_SELECT =
        "SELECT module_id, module_code, module_name, module_description, status, " +
        "created_by, created_at, updated_by, updated_at FROM MODULES ";

    @Override
    public List<PlatformModule> findAll() {
        List<PlatformModule> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "ORDER BY module_id ASC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list modules: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<PlatformModule> findById(long moduleId) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE module_id = ?")) {
            ps.setLong(1, moduleId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load module by id: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<PlatformModule> findByCode(String moduleCode) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE module_code = ?")) {
            ps.setString(1, moduleCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load module by code: " + e.getMessage(), e);
        }
    }

    @Override
    public PlatformModule create(Connection conn, PlatformModule module) {
        String sql = "INSERT INTO MODULES (module_code, module_name, module_description, status, created_by) " +
                     "VALUES (?, ?, ?, ?, ?) RETURNING module_id, created_at";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, module.getModuleCode());
            ps.setString(2, module.getModuleName());
            ps.setString(3, module.getModuleDescription());
            ps.setString(4, module.getStatus());
            ps.setString(5, module.getCreatedBy());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    module.setModuleId(rs.getLong("module_id"));
                    Timestamp ts = rs.getTimestamp("created_at");
                    if (ts != null) {
                        module.setCreatedAt(ts.toLocalDateTime());
                    }
                }
            }
            return module;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create module: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean updateStatus(Connection conn, long moduleId, String status, String updatedBy) {
        String sql = "UPDATE MODULES SET status = ?, updated_by = ?, updated_at = CURRENT_TIMESTAMP WHERE module_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, updatedBy);
            ps.setLong(3, moduleId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update module status: " + e.getMessage(), e);
        }
    }

    private PlatformModule mapRow(ResultSet rs) throws SQLException {
        PlatformModule m = new PlatformModule();
        m.setModuleId(rs.getLong("module_id"));
        m.setModuleCode(rs.getString("module_code"));
        m.setModuleName(rs.getString("module_name"));
        m.setModuleDescription(rs.getString("module_description"));
        m.setStatus(rs.getString("status"));
        m.setCreatedBy(rs.getString("created_by"));
        Timestamp cAt = rs.getTimestamp("created_at");
        if (cAt != null) m.setCreatedAt(cAt.toLocalDateTime());
        m.setUpdatedBy(rs.getString("updated_by"));
        Timestamp uAt = rs.getTimestamp("updated_at");
        if (uAt != null) m.setUpdatedAt(uAt.toLocalDateTime());
        return m;
    }
}
