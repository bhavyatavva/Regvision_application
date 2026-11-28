package com.regvision.basel4.configmgmt.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.configmgmt.dao.ReportRequestDAO;
import com.regvision.basel4.configmgmt.entity.ReportRequest;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ReportRequestDAOImpl implements ReportRequestDAO {
    private static final String BASE_SELECT =
        "SELECT report_request_id, bank_id, report_code, report_name, description, template_code, " +
        "template_version, reporting_period, frequency, period_start, period_end, due_date, " +
        "priority, instructions, regulator_status, bank_status, created_by, created_at, updated_by, updated_at " +
        "FROM REPORT_REQUESTS ";

    @Override
    public List<ReportRequest> findAll() {
        List<ReportRequest> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "ORDER BY due_date ASC, report_request_id DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list report requests: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<ReportRequest> findById(long reportRequestId) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE report_request_id = ?")) {
            ps.setLong(1, reportRequestId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load report request by id: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<ReportRequest> findByReportCode(String reportCode) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE report_code = ?")) {
            ps.setString(1, reportCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load report request by code: " + e.getMessage(), e);
        }
    }

    @Override
    public ReportRequest create(Connection conn, ReportRequest req) {
        String sql = "INSERT INTO REPORT_REQUESTS (bank_id, report_code, report_name, description, " +
                     "template_code, template_version, reporting_period, frequency, period_start, period_end, " +
                     "due_date, priority, instructions, regulator_status, bank_status, created_by) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                     "RETURNING report_request_id, created_at";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, req.getBankId());
            ps.setString(2, req.getReportCode());
            ps.setString(3, req.getReportName());
            ps.setString(4, req.getDescription());
            ps.setString(5, req.getTemplateCode());
            ps.setString(6, req.getTemplateVersion());
            ps.setString(7, req.getReportingPeriod());
            ps.setString(8, req.getFrequency());
            ps.setObject(9, req.getPeriodStart());
            ps.setObject(10, req.getPeriodEnd());
            ps.setObject(11, req.getDueDate());
            ps.setString(12, req.getPriority());
            ps.setString(13, req.getInstructions());
            ps.setString(14, req.getRegulatorStatus());
            ps.setString(15, req.getBankStatus());
            ps.setString(16, req.getCreatedBy());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    req.setReportRequestId(rs.getLong("report_request_id"));
                    req.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                }
            }
            return req;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create report request: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean update(Connection conn, ReportRequest req) {
        String sql = "UPDATE REPORT_REQUESTS SET report_name = ?, description = ?, template_code = ?, " +
                     "template_version = ?, reporting_period = ?, frequency = ?, period_start = ?, " +
                     "period_end = ?, due_date = ?, priority = ?, instructions = ?, regulator_status = ?, " +
                     "bank_status = ?, updated_by = ?, updated_at = CURRENT_TIMESTAMP " +
                     "WHERE report_request_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, req.getReportName());
            ps.setString(2, req.getDescription());
            ps.setString(3, req.getTemplateCode());
            ps.setString(4, req.getTemplateVersion());
            ps.setString(5, req.getReportingPeriod());
            ps.setString(6, req.getFrequency());
            ps.setObject(7, req.getPeriodStart());
            ps.setObject(8, req.getPeriodEnd());
            ps.setObject(9, req.getDueDate());
            ps.setString(10, req.getPriority());
            ps.setString(11, req.getInstructions());
            ps.setString(12, req.getRegulatorStatus());
            ps.setString(13, req.getBankStatus());
            ps.setString(14, req.getUpdatedBy());
            ps.setLong(15, req.getReportRequestId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update report request: " + e.getMessage(), e);
        }
    }

    private ReportRequest mapRow(ResultSet rs) throws SQLException {
        ReportRequest r = new ReportRequest();
        r.setReportRequestId(rs.getLong("report_request_id"));
        r.setBankId(rs.getLong("bank_id"));
        r.setReportCode(rs.getString("report_code"));
        r.setReportName(rs.getString("report_name"));
        r.setDescription(rs.getString("description"));
        r.setTemplateCode(rs.getString("template_code"));
        r.setTemplateVersion(rs.getString("template_version"));
        r.setReportingPeriod(rs.getString("reporting_period"));
        r.setFrequency(rs.getString("frequency"));
        Date pStart = rs.getDate("period_start");
        r.setPeriodStart(pStart == null ? null : pStart.toLocalDate());
        Date pEnd = rs.getDate("period_end");
        r.setPeriodEnd(pEnd == null ? null : pEnd.toLocalDate());
        Date due = rs.getDate("due_date");
        r.setDueDate(due == null ? null : due.toLocalDate());
        r.setPriority(rs.getString("priority"));
        r.setInstructions(rs.getString("instructions"));
        r.setRegulatorStatus(rs.getString("regulator_status"));
        r.setBankStatus(rs.getString("bank_status"));
        r.setCreatedBy(rs.getString("created_by"));
        r.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        r.setUpdatedBy(rs.getString("updated_by"));
        r.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        return r;
    }
}
