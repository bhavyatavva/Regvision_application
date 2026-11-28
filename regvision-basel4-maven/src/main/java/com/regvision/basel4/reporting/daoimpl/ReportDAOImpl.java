package com.regvision.basel4.reporting.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.reporting.dao.ReportDAO;
import com.regvision.basel4.reporting.entity.Report;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ReportDAOImpl implements ReportDAO {
    private static final String BASE_SELECT =
        "SELECT r.report_id, r.report_request_id, r.bank_id, r.report_code, r.report_version, r.parent_report_id, " +
        "r.is_latest_version, r.regeneration_reason, r.report_name, r.report_type, r.bank_name, r.template_code, " +
        "r.template_version, r.reporting_period, r.period_start, r.period_end, r.business_date, r.currency_code, " +
        "r.report_status, r.total_records, r.failure_message, r.generated_by, r.generated_at, r.archived_at, " +
        "r.created_by, r.created_at, r.updated_by, r.updated_at, " +
        "u.full_name AS generated_by_name, rr.report_code AS report_request_code, " +
        "wi.workflow_status, wsm.stage_name AS current_stage_name, rl.role_name AS current_owner_role " +
        "FROM REPORTS r " +
        "JOIN REPORT_REQUESTS rr ON rr.report_request_id = r.report_request_id " +
        "JOIN USERS u ON u.user_id = r.generated_by " +
        "LEFT JOIN LATERAL (" +
        "  SELECT workflow_status, current_stage_id, assigned_role_id " +
        "  FROM WORKFLOW_INSTANCE wi2 " +
        "  WHERE wi2.report_request_id = r.report_request_id " +
        "  ORDER BY wi2.workflow_version DESC, wi2.workflow_instance_id DESC LIMIT 1" +
        ") wi ON TRUE " +
        "LEFT JOIN WORKFLOW_STAGE_MASTER wsm ON wsm.stage_id = wi.current_stage_id " +
        "LEFT JOIN ROLES rl ON rl.role_id = wi.assigned_role_id ";

    @Override
    public Report create(Connection conn, Report r) {
        String sql = "INSERT INTO REPORTS (" +
            "report_request_id, bank_id, report_code, report_version, parent_report_id, is_latest_version, " +
            "regeneration_reason, report_name, report_type, bank_name, template_code, template_version, " +
            "reporting_period, period_start, period_end, business_date, currency_code, report_status, " +
            "total_records, failure_message, generated_by, archived_at, created_by" +
            ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NULL, ?) " +
            "RETURNING report_id, bank_name, generated_at, created_at";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, r.getReportRequestId());
            ps.setLong(2, r.getBankId());
            ps.setString(3, r.getReportCode());
            ps.setInt(4, r.getReportVersion());
            if (r.getParentReportId() != null) ps.setLong(5, r.getParentReportId()); else ps.setNull(5, Types.BIGINT);
            ps.setBoolean(6, r.isLatestVersion());
            ps.setString(7, r.getRegenerationReason());
            ps.setString(8, r.getReportName());
            ps.setString(9, r.getReportType());
            ps.setString(10, r.getBankName() == null ? "RegVision Global Bank" : r.getBankName());
            ps.setString(11, r.getTemplateCode());
            ps.setString(12, r.getTemplateVersion());
            ps.setString(13, r.getReportingPeriod());
            if (r.getPeriodStart() != null) ps.setDate(14, Date.valueOf(r.getPeriodStart())); else ps.setNull(14, Types.DATE);
            if (r.getPeriodEnd() != null) ps.setDate(15, Date.valueOf(r.getPeriodEnd())); else ps.setNull(15, Types.DATE);
            ps.setDate(16, Date.valueOf(r.getBusinessDate()));
            ps.setString(17, r.getCurrencyCode());
            ps.setString(18, r.getReportStatus() == null ? "GENERATED" : r.getReportStatus());
            ps.setInt(19, r.getTotalRecords());
            ps.setString(20, r.getFailureMessage());
            ps.setLong(21, r.getGeneratedBy());
            ps.setString(22, r.getCreatedBy());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    r.setReportId(rs.getLong("report_id"));
                    r.setBankName(rs.getString("bank_name"));
                    r.setGeneratedAt(rs.getObject("generated_at", OffsetDateTime.class));
                    r.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                }
            }
            return r;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create REPORTS record: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Report> findById(long reportId) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE r.report_id = ?")) {
            ps.setLong(1, reportId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find REPORTS by id: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Report> findByCode(String reportCode) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE r.report_code = ?")) {
            ps.setString(1, reportCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find REPORTS by code: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Report> findLatestVersion(Connection conn, long reportRequestId, String reportingPeriod, LocalDate businessDate) {
        String sql = BASE_SELECT +
            "WHERE r.report_request_id = ? AND r.reporting_period = ? AND r.business_date = ? " +
            "ORDER BY r.report_version DESC LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, reportRequestId);
            ps.setString(2, reportingPeriod);
            ps.setDate(3, Date.valueOf(businessDate));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find latest report version: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Report> findLatestByRequestId(long reportRequestId) {
        String sql = BASE_SELECT + "WHERE r.report_request_id = ? ORDER BY r.is_latest_version DESC, r.report_id DESC LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, reportRequestId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find latest report for request: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Report> findAll(String status, String bankName, String period, String search, boolean publishedOnly) {
        StringBuilder sb = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (publishedOnly) {
            sb.append("AND r.report_status = 'PUBLISHED' ");
        } else if (status != null && !status.trim().isEmpty() && !"ALL".equalsIgnoreCase(status.trim()) && !"All Reports".equalsIgnoreCase(status.trim())) {
            sb.append("AND UPPER(r.report_status) = UPPER(?) ");
            params.add(status.trim());
        }
        if (bankName != null && !bankName.trim().isEmpty() && !"ALL".equalsIgnoreCase(bankName.trim()) && !"All Banks".equalsIgnoreCase(bankName.trim())) {
            sb.append("AND LOWER(r.bank_name) = LOWER(?) ");
            params.add(bankName.trim());
        }
        if (period != null && !period.trim().isEmpty() && !"ALL".equalsIgnoreCase(period.trim()) && !"All Periods".equalsIgnoreCase(period.trim())) {
            sb.append("AND LOWER(r.reporting_period) = LOWER(?) ");
            params.add(period.trim());
        }
        if (search != null && !search.trim().isEmpty()) {
            sb.append("AND (r.report_code ILIKE ? OR r.report_name ILIKE ? OR r.bank_name ILIKE ? OR rr.report_code ILIKE ?) ");
            String p = "%" + search.trim() + "%";
            params.add(p);
            params.add(p);
            params.add(p);
            params.add(p);
        }
        sb.append("ORDER BY r.generated_at DESC, r.report_id DESC");

        List<Report> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sb.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list REPORTS: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Report> findVersions(long reportRequestId, String reportingPeriod, LocalDate businessDate) {
        String sql = BASE_SELECT +
            "WHERE r.report_request_id = ? AND r.reporting_period = ? AND r.business_date = ? " +
            "ORDER BY r.report_version DESC";
        List<Report> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, reportRequestId);
            ps.setString(2, reportingPeriod);
            ps.setDate(3, Date.valueOf(businessDate));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list report versions: " + e.getMessage(), e);
        }
    }

    @Override
    public void clearLatestFlag(Connection conn, long reportRequestId, String reportingPeriod, LocalDate businessDate) {
        String sql = "UPDATE REPORTS SET is_latest_version = FALSE, updated_at = CURRENT_TIMESTAMP " +
                     "WHERE report_request_id = ? AND reporting_period = ? AND business_date = ? AND is_latest_version = TRUE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, reportRequestId);
            ps.setString(2, reportingPeriod);
            ps.setDate(3, Date.valueOf(businessDate));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to clear previous latest version flag: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean updateStatus(Connection conn, long reportId, String newStatus, Long updatedBy, String failureMessage, boolean archived) {
        String sql = "UPDATE REPORTS SET report_status = ?, updated_by = ?, updated_at = CURRENT_TIMESTAMP, " +
                     "failure_message = ?, archived_at = " + (archived ? "CURRENT_TIMESTAMP" : "NULL") +
                     " WHERE report_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newStatus);
            if (updatedBy != null) ps.setLong(2, updatedBy); else ps.setNull(2, Types.BIGINT);
            ps.setString(3, failureMessage);
            ps.setLong(4, reportId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update REPORTS status: " + e.getMessage(), e);
        }
    }

    private Report mapRow(ResultSet rs) throws SQLException {
        Report r = new Report();
        r.setReportId(rs.getLong("report_id"));
        r.setReportRequestId(rs.getLong("report_request_id"));
        r.setBankId(rs.getLong("bank_id"));
        r.setReportCode(rs.getString("report_code"));
        r.setReportVersion(rs.getInt("report_version"));
        long parentId = rs.getLong("parent_report_id");
        r.setParentReportId(rs.wasNull() ? null : parentId);
        r.setLatestVersion(rs.getBoolean("is_latest_version"));
        r.setRegenerationReason(rs.getString("regeneration_reason"));
        r.setReportName(rs.getString("report_name"));
        r.setReportType(rs.getString("report_type"));
        r.setBankName(rs.getString("bank_name"));
        r.setTemplateCode(rs.getString("template_code"));
        r.setTemplateVersion(rs.getString("template_version"));
        r.setReportingPeriod(rs.getString("reporting_period"));
        Date ps = rs.getDate("period_start");
        r.setPeriodStart(ps == null ? null : ps.toLocalDate());
        Date pe = rs.getDate("period_end");
        r.setPeriodEnd(pe == null ? null : pe.toLocalDate());
        Date bd = rs.getDate("business_date");
        r.setBusinessDate(bd == null ? null : bd.toLocalDate());
        r.setCurrencyCode(rs.getString("currency_code"));
        r.setReportStatus(rs.getString("report_status"));
        r.setTotalRecords(rs.getInt("total_records"));
        r.setFailureMessage(rs.getString("failure_message"));
        r.setGeneratedBy(rs.getLong("generated_by"));
        r.setGeneratedAt(rs.getObject("generated_at", OffsetDateTime.class));
        r.setArchivedAt(rs.getObject("archived_at", OffsetDateTime.class));
        r.setCreatedBy(rs.getString("created_by"));
        r.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        long ub = rs.getLong("updated_by");
        r.setUpdatedBy(rs.wasNull() ? null : ub);
        r.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        r.setGeneratedByName(rs.getString("generated_by_name"));
        r.setReportRequestCode(rs.getString("report_request_code"));
        r.setWorkflowStatus(rs.getString("workflow_status"));
        r.setCurrentStageName(rs.getString("current_stage_name"));
        r.setCurrentOwnerRole(rs.getString("current_owner_role"));
        return r;
    }
}
