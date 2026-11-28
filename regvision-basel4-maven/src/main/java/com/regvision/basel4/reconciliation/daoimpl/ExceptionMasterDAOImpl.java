package com.regvision.basel4.reconciliation.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.BusinessRuleException;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.reconciliation.dao.ExceptionMasterDAO;
import com.regvision.basel4.reconciliation.entity.ExceptionMaster;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ExceptionMasterDAOImpl implements ExceptionMasterDAO {
    private static final String BASE_SELECT =
        "SELECT e.exception_id, e.owner_user_id, e.assigned_to, e.variance_detail_id, e.reconciliation_id, " +
        "e.submission_id, e.allow_multiple_sources, e.risk_id, e.exception_type, e.metric_name, e.risk_category, " +
        "e.variance_percentage, e.severity, e.status, e.investigation_notes, e.root_cause, e.remediation_plan, " +
        "e.closure_summary, e.due_at, e.resolved_at, e.created_at, e.closure_id, e.closure_approval_id, " +
        "e.controls_verified, e.closure_comments, e.closed_by, e.closed_at, " +
        "rmm.risk_code, ou.full_name AS owner_name, au.full_name AS assigned_to_name, " +
        "vh.current_value, vh.previous_value " +
        "FROM EXCEPTION_MASTER e " +
        "LEFT JOIN RISK_METRIC_MASTER rmm ON rmm.risk_id = e.risk_id " +
        "LEFT JOIN USERS ou ON ou.user_id = e.owner_user_id " +
        "LEFT JOIN USERS au ON au.user_id = e.assigned_to " +
        "LEFT JOIN VARIANCE_ANALYSIS_HEADER vh ON vh.variance_run_id = e.variance_detail_id ";

    @Override
    public ExceptionMaster create(Connection conn, ExceptionMaster ex) {
        String sql = "INSERT INTO EXCEPTION_MASTER (" +
            "owner_user_id, assigned_to, variance_detail_id, reconciliation_id, submission_id, allow_multiple_sources, " +
            "risk_id, exception_type, metric_name, risk_category, variance_percentage, severity, status, " +
            "investigation_notes, root_cause, remediation_plan, due_at" +
            ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING exception_id, created_at";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, ex.getOwnerUserId());
            if (ex.getAssignedTo() != null) ps.setLong(2, ex.getAssignedTo()); else ps.setNull(2, Types.BIGINT);
            if (ex.getVarianceDetailId() != null) ps.setLong(3, ex.getVarianceDetailId()); else ps.setNull(3, Types.BIGINT);
            if (ex.getReconciliationId() != null) ps.setLong(4, ex.getReconciliationId()); else ps.setNull(4, Types.BIGINT);
            if (ex.getSubmissionId() != null) ps.setLong(5, ex.getSubmissionId()); else ps.setNull(5, Types.BIGINT);
            ps.setBoolean(6, ex.isAllowMultipleSources());
            ps.setLong(7, ex.getRiskId());
            ps.setString(8, ex.getExceptionType());
            ps.setString(9, ex.getMetricName());
            ps.setString(10, ex.getRiskCategory());
            ps.setBigDecimal(11, ex.getVariancePercentage());
            ps.setString(12, ex.getSeverity());
            ps.setString(13, ex.getStatus());
            ps.setString(14, ex.getInvestigationNotes());
            ps.setString(15, ex.getRootCause());
            ps.setString(16, ex.getRemediationPlan());
            if (ex.getDueAt() != null) ps.setObject(17, ex.getDueAt()); else ps.setNull(17, Types.TIMESTAMP_WITH_TIMEZONE);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    ex.setExceptionId(rs.getLong("exception_id"));
                    ex.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                }
            }
            return ex;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to insert EXCEPTION_MASTER: " + e.getMessage(), e);
        }
    }

    @Override
    public List<ExceptionMaster> findAll() {
        List<ExceptionMaster> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "ORDER BY e.exception_id DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapRow(rs));
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load EXCEPTION_MASTER: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<ExceptionMaster> findById(long exceptionId) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE e.exception_id = ?")) {
            ps.setLong(1, exceptionId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find EXCEPTION_MASTER: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean existsByRiskAndMetricOpenOrActive(Connection conn, long riskId, String metricName) {
        String sql = "SELECT COUNT(*) FROM EXCEPTION_MASTER WHERE risk_id = ? AND LOWER(metric_name) = LOWER(?) AND status <> 'CLOSED'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, riskId);
            ps.setString(2, metricName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to check existing exception: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean assignOwner(Connection conn, long exceptionId, long assignedToUserId) {
        String sql = "UPDATE EXCEPTION_MASTER SET assigned_to = ?, status = 'IN_PROGRESS' WHERE exception_id = ? AND status <> 'CLOSED'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, assignedToUserId);
            ps.setLong(2, exceptionId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to assign exception owner: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean updateStatus(Connection conn, long exceptionId, String status) {
        String sql = "UPDATE EXCEPTION_MASTER SET status = ?, resolved_at = CASE WHEN ? = 'RESOLVED' THEN GREATEST(CURRENT_TIMESTAMP, created_at) ELSE NULL END, " +
                     "closed_at = NULL, closed_by = NULL, closure_approval_id = NULL WHERE exception_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, status);
            ps.setLong(3, exceptionId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update EXCEPTION_MASTER status: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean closeException(Connection conn, long exceptionId, long closureApprovalId, String controlsVerified,
                                  String closureSummary, String closureComments, long closedBy) {
        String sql = "UPDATE EXCEPTION_MASTER SET status = 'CLOSED', closure_approval_id = ?, controls_verified = ?, " +
            "closure_summary = ?, closure_comments = ?, closed_by = ?, " +
            "resolved_at = COALESCE(resolved_at, GREATEST(CURRENT_TIMESTAMP, created_at)), " +
            "closed_at = GREATEST(CURRENT_TIMESTAMP, COALESCE(resolved_at, created_at)) " +
            "WHERE exception_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, closureApprovalId);
            ps.setString(2, controlsVerified);
            ps.setString(3, closureSummary);
            ps.setString(4, closureComments);
            ps.setLong(5, closedBy);
            ps.setLong(6, exceptionId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to close EXCEPTION_MASTER: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean deleteById(Connection conn, long exceptionId) {
        String sql = "DELETE FROM EXCEPTION_MASTER WHERE exception_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, exceptionId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            if ("23503".equals(e.getSQLState())) {
                throw new BusinessRuleException("Exception #" + exceptionId + " already has an investigation or approval record and cannot be deleted.");
            }
            throw new DataAccessException("Failed to delete EXCEPTION_MASTER: " + e.getMessage(), e);
        }
    }

    private ExceptionMaster mapRow(ResultSet rs) throws SQLException {
        ExceptionMaster e = new ExceptionMaster();
        e.setExceptionId(rs.getLong("exception_id"));
        e.setOwnerUserId(rs.getLong("owner_user_id"));
        long assTo = rs.getLong("assigned_to");
        e.setAssignedTo(rs.wasNull() ? null : assTo);
        long varId = rs.getLong("variance_detail_id");
        e.setVarianceDetailId(rs.wasNull() ? null : varId);
        long reconId = rs.getLong("reconciliation_id");
        e.setReconciliationId(rs.wasNull() ? null : reconId);
        long subId = rs.getLong("submission_id");
        e.setSubmissionId(rs.wasNull() ? null : subId);
        e.setAllowMultipleSources(rs.getBoolean("allow_multiple_sources"));
        e.setRiskId(rs.getLong("risk_id"));
        e.setExceptionType(rs.getString("exception_type"));
        e.setMetricName(rs.getString("metric_name"));
        e.setRiskCategory(rs.getString("risk_category"));
        e.setVariancePercentage(rs.getBigDecimal("variance_percentage"));
        e.setSeverity(rs.getString("severity"));
        e.setStatus(rs.getString("status"));
        e.setInvestigationNotes(rs.getString("investigation_notes"));
        e.setRootCause(rs.getString("root_cause"));
        e.setRemediationPlan(rs.getString("remediation_plan"));
        e.setClosureSummary(rs.getString("closure_summary"));
        e.setDueAt(rs.getObject("due_at", OffsetDateTime.class));
        e.setResolvedAt(rs.getObject("resolved_at", OffsetDateTime.class));
        e.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        long clId = rs.getLong("closure_id");
        e.setClosureId(rs.wasNull() ? null : clId);
        long clApprId = rs.getLong("closure_approval_id");
        e.setClosureApprovalId(rs.wasNull() ? null : clApprId);
        e.setControlsVerified(rs.getString("controls_verified"));
        e.setClosureComments(rs.getString("closure_comments"));
        long clBy = rs.getLong("closed_by");
        e.setClosedBy(rs.wasNull() ? null : clBy);
        e.setClosedAt(rs.getObject("closed_at", OffsetDateTime.class));
        e.setRiskCode(rs.getString("risk_code"));
        e.setOwnerName(rs.getString("owner_name"));
        e.setAssignedToName(rs.getString("assigned_to_name"));
        e.setCurrentValue(rs.getBigDecimal("current_value"));
        e.setPreviousValue(rs.getBigDecimal("previous_value"));
        return e;
    }
}
