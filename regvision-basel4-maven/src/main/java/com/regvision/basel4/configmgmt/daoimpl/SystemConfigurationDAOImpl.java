package com.regvision.basel4.configmgmt.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.configmgmt.dao.SystemConfigurationDAO;
import com.regvision.basel4.configmgmt.entity.SystemConfiguration;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SystemConfigurationDAOImpl implements SystemConfigurationDAO {
    private static final String BASE_SELECT =
        "SELECT config_id, module_code, config_key, config_description, config_value, " +
        "status, created_by, created_at, updated_by, updated_at FROM SYSTEM_CONFIGURATION ";

    @Override
    public List<SystemConfiguration> findAll() {
        List<SystemConfiguration> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "ORDER BY module_code ASC, config_id ASC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load system configurations: " + e.getMessage(), e);
        }
    }

    @Override
    public List<SystemConfiguration> findByModuleCode(String moduleCode) {
        List<SystemConfiguration> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE module_code = ? ORDER BY config_id ASC")) {
            ps.setString(1, moduleCode);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load configurations for module: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<SystemConfiguration> findById(long configId) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE config_id = ?")) {
            ps.setLong(1, configId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find system configuration: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<SystemConfiguration> findActiveByKey(String moduleCode, String configKey) {
        String sql = BASE_SELECT + "WHERE module_code = ? AND config_key = ? AND status = 'ACTIVE'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, moduleCode);
            ps.setString(2, configKey);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find active system configuration: " + e.getMessage(), e);
        }
    }

    @Override
    public SystemConfiguration create(Connection conn, SystemConfiguration config) {
        String sql = "INSERT INTO SYSTEM_CONFIGURATION (module_code, config_key, config_description, " +
                     "config_value, status, created_by) VALUES (?, ?, ?, ?, ?, ?) RETURNING config_id, created_at";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, config.getModuleCode());
            ps.setString(2, config.getConfigKey());
            ps.setString(3, config.getConfigDescription());
            ps.setString(4, config.getConfigValue());
            ps.setString(5, config.getStatus());
            ps.setString(6, config.getCreatedBy());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    config.setConfigId(rs.getLong("config_id"));
                    config.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                }
            }
            return config;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create system configuration: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean update(Connection conn, SystemConfiguration config) {
        String sql = "UPDATE SYSTEM_CONFIGURATION SET module_code = ?, config_description = ?, " +
                     "config_value = ?, status = ?, updated_by = ?, updated_at = CURRENT_TIMESTAMP " +
                     "WHERE config_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, config.getModuleCode());
            ps.setString(2, config.getConfigDescription());
            ps.setString(3, config.getConfigValue());
            ps.setString(4, config.getStatus());
            ps.setString(5, config.getUpdatedBy());
            ps.setLong(6, config.getConfigId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update system configuration: " + e.getMessage(), e);
        }
    }

    private SystemConfiguration mapRow(ResultSet rs) throws SQLException {
        SystemConfiguration c = new SystemConfiguration();
        c.setConfigId(rs.getLong("config_id"));
        c.setModuleCode(rs.getString("module_code"));
        c.setConfigKey(rs.getString("config_key"));
        c.setConfigDescription(rs.getString("config_description"));
        c.setConfigValue(rs.getString("config_value"));
        c.setStatus(rs.getString("status"));
        c.setCreatedBy(rs.getString("created_by"));
        c.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        c.setUpdatedBy(rs.getString("updated_by"));
        c.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        return c;
    }
}
