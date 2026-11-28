package com.regvision.basel4.configmgmt.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.configmgmt.dao.ReportTemplateDAO;
import com.regvision.basel4.configmgmt.entity.ReportTemplate;
import com.regvision.basel4.configmgmt.entity.ReportTemplateVersion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ReportTemplateDAOImpl implements ReportTemplateDAO {
    private static final String BASE_SELECT =
        "SELECT template_id, template_code, template_name, template_content, description, " +
        "latest_version, status, created_by, created_at, updated_by, updated_at FROM REPORT_TEMPLATES ";

    @Override
    public List<ReportTemplate> findAll() {
        List<ReportTemplate> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "ORDER BY template_id ASC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapTemplate(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list report templates: " + e.getMessage(), e);
        }
    }

    @Override
    public List<ReportTemplate> findAllActive() {
        List<ReportTemplate> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE status = 'ACTIVE' ORDER BY template_id ASC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapTemplate(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list active report templates: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<ReportTemplate> findById(long templateId) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE template_id = ?")) {
            ps.setLong(1, templateId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapTemplate(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load report template by id: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<ReportTemplate> findByCode(String templateCode) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE template_code = ?")) {
            ps.setString(1, templateCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapTemplate(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load report template by code: " + e.getMessage(), e);
        }
    }

    @Override
    public List<ReportTemplateVersion> findVersionsByCode(String templateCode) {
        String sql = "SELECT template_version_id, template_code, template_name, description, version_no, " +
                     "template_content, status, effective_from, effective_to, is_latest, created_by, created_at " +
                     "FROM REPORT_TEMPLATE_VERSIONS WHERE template_code = ? ORDER BY template_version_id DESC";
        List<ReportTemplateVersion> versions = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, templateCode);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ReportTemplateVersion v = new ReportTemplateVersion();
                    v.setTemplateVersionId(rs.getLong("template_version_id"));
                    v.setTemplateCode(rs.getString("template_code"));
                    v.setTemplateName(rs.getString("template_name"));
                    v.setDescription(rs.getString("description"));
                    v.setVersionNo(rs.getString("version_no"));
                    v.setTemplateContent(rs.getString("template_content"));
                    v.setStatus(rs.getString("status"));
                    v.setEffectiveFrom(rs.getObject("effective_from", OffsetDateTime.class));
                    v.setEffectiveTo(rs.getObject("effective_to", OffsetDateTime.class));
                    v.setLatest(rs.getBoolean("is_latest"));
                    v.setCreatedBy(rs.getString("created_by"));
                    v.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                    versions.add(v);
                }
            }
            return versions;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list template versions: " + e.getMessage(), e);
        }
    }

    @Override
    public ReportTemplate createWithInitialVersion(Connection conn, ReportTemplate template, ReportTemplateVersion version) {
        String insertTpl = "INSERT INTO REPORT_TEMPLATES (template_code, template_name, template_content, " +
                           "description, latest_version, status, created_by) VALUES (?, ?, ?, ?, ?, ?, ?) " +
                           "RETURNING template_id, created_at";
        try (PreparedStatement ps = conn.prepareStatement(insertTpl)) {
            ps.setString(1, template.getTemplateCode());
            ps.setString(2, template.getTemplateName());
            ps.setString(3, template.getTemplateContent());
            ps.setString(4, template.getDescription());
            ps.setString(5, template.getLatestVersion());
            ps.setString(6, template.getStatus());
            ps.setString(7, template.getCreatedBy());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    template.setTemplateId(rs.getLong("template_id"));
                    template.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                }
            }
            insertVersionRow(conn, version);
            return template;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create report template: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean updateAndAddVersion(Connection conn, ReportTemplate template, ReportTemplateVersion newVersion) {
        // Close out any active effective range before inserting the new ACTIVE version
        // to satisfy EX_TEMPLATE_VERSION_EFFECTIVE_PERIOD exclusion constraint.
        String closeActiveSql =
            "UPDATE REPORT_TEMPLATE_VERSIONS SET effective_to = ?, is_latest = FALSE, " +
            "status = CASE WHEN status = 'ACTIVE' THEN 'ARCHIVED' ELSE status END " +
            "WHERE template_code = ? AND effective_to IS NULL";
        String updateTplSql =
            "UPDATE REPORT_TEMPLATES SET template_name = ?, template_content = ?, description = ?, " +
            "latest_version = ?, status = ?, updated_by = ?, updated_at = CURRENT_TIMESTAMP " +
            "WHERE template_id = ?";
        try {
            try (PreparedStatement psClose = conn.prepareStatement(closeActiveSql)) {
                psClose.setObject(1, newVersion.getEffectiveFrom());
                psClose.setString(2, template.getTemplateCode());
                psClose.executeUpdate();
            }
            try (PreparedStatement psUpd = conn.prepareStatement(updateTplSql)) {
                psUpd.setString(1, template.getTemplateName());
                psUpd.setString(2, template.getTemplateContent());
                psUpd.setString(3, template.getDescription());
                psUpd.setString(4, newVersion.getVersionNo());
                psUpd.setString(5, template.getStatus());
                psUpd.setString(6, template.getUpdatedBy());
                psUpd.setLong(7, template.getTemplateId());
                if (psUpd.executeUpdate() == 0) {
                    return false;
                }
            }
            insertVersionRow(conn, newVersion);
            return true;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update report template: " + e.getMessage(), e);
        }
    }

    private void insertVersionRow(Connection conn, ReportTemplateVersion version) throws SQLException {
        String sql = "INSERT INTO REPORT_TEMPLATE_VERSIONS (template_code, template_name, description, " +
                     "version_no, template_content, status, effective_from, effective_to, is_latest, created_by) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING template_version_id, created_at";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, version.getTemplateCode());
            ps.setString(2, version.getTemplateName());
            ps.setString(3, version.getDescription());
            ps.setString(4, version.getVersionNo());
            ps.setString(5, version.getTemplateContent());
            ps.setString(6, version.getStatus());
            ps.setObject(7, version.getEffectiveFrom());
            ps.setObject(8, version.getEffectiveTo());
            ps.setBoolean(9, version.isLatest());
            ps.setString(10, version.getCreatedBy());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    version.setTemplateVersionId(rs.getLong("template_version_id"));
                    version.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                }
            }
        }
    }

    private ReportTemplate mapTemplate(ResultSet rs) throws SQLException {
        ReportTemplate t = new ReportTemplate();
        t.setTemplateId(rs.getLong("template_id"));
        t.setTemplateCode(rs.getString("template_code"));
        t.setTemplateName(rs.getString("template_name"));
        t.setTemplateContent(rs.getString("template_content"));
        t.setDescription(rs.getString("description"));
        t.setLatestVersion(rs.getString("latest_version"));
        t.setStatus(rs.getString("status"));
        t.setCreatedBy(rs.getString("created_by"));
        t.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        t.setUpdatedBy(rs.getString("updated_by"));
        t.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        return t;
    }
}
