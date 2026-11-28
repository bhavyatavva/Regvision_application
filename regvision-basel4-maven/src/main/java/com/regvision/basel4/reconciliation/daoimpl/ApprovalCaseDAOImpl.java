package com.regvision.basel4.reconciliation.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.reconciliation.dao.ApprovalCaseDAO;
import com.regvision.basel4.reconciliation.entity.ApprovalCase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ApprovalCaseDAOImpl implements ApprovalCaseDAO {
    private static final String BASE_SELECT =
        "SELECT ac.approval_id, ac.exception_id, ac.investigation_id, ac.stage_id, ac.stage_name, " +
        "ac.assigned_approver_id, ac.decision, ac.decided_by, ac.decided_at, ac.decision_comments, " +
        "ac.status, ac.owner_user_id, ac.evidence_count, ac.decision_history::text AS decision_history, ac.created_at, " +
        "rmm.risk_code, em.risk_category, em.metric_name, em.variance_percentage, em.status AS exception_status, " +
        "ic.investigation_status, COALESCE(au.full_name, ou.full_name) AS owner_name, appu.full_name AS assigned_approver_name " +
        "FROM APPROVAL_CASE ac " +
        "JOIN EXCEPTION_MASTER em ON em.exception_id = ac.exception_id " +
        "JOIN INVESTIGATION_CASE ic ON ic.investigation_id = ac.investigation_id " +
        "LEFT JOIN RISK_METRIC_MASTER rmm ON rmm.risk_id = em.risk_id " +
        "LEFT JOIN USERS ou ON ou.user_id = ac.owner_user_id " +
        "LEFT JOIN USERS au ON au.user_id = em.assigned_to " +
        "LEFT JOIN USERS appu ON appu.user_id = ac.assigned_approver_id ";

    @Override
    public ApprovalCase create(Connection conn, ApprovalCase ac) {
        String sql = "INSERT INTO APPROVAL_CASE (" +
            "exception_id, investigation_id, stage_id, stage_name, assigned_approver_id, decision, " +
            "decided_by, decided_at, decision_comments, status, owner_user_id, evidence_count, decision_history" +
            ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CAST(? AS jsonb)) RETURNING approval_id, created_at";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, ac.getExceptionId());
            ps.setLong(2, ac.getInvestigationId());
            if (ac.getStageId() != null) ps.setLong(3, ac.getStageId()); else ps.setNull(3, Types.BIGINT);
            ps.setString(4, ac.getStageName());
            if (ac.getAssignedApproverId() != null) ps.setLong(5, ac.getAssignedApproverId()); else ps.setNull(5, Types.BIGINT);
            ps.setNull(6, Types.VARCHAR);
            ps.setNull(7, Types.BIGINT);
            ps.setNull(8, Types.TIMESTAMP_WITH_TIMEZONE);
            ps.setString(9, ac.getDecisionComments());
            ps.setString(10, ac.getStatus());
            ps.setLong(11, ac.getOwnerUserId());
            ps.setInt(12, ac.getEvidenceCount());
            ps.setString(13, ac.getDecisionHistory() == null ? "[]" : ac.getDecisionHistory());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    ac.setApprovalId(rs.getLong("approval_id"));
                    ac.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                }
            }
            return ac;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to insert APPROVAL_CASE: " + e.getMessage(), e);
        }
    }

    @Override
    public List<ApprovalCase> findAll() {
        List<ApprovalCase> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "ORDER BY ac.approval_id DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapRow(rs));
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load APPROVAL_CASE: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<ApprovalCase> findById(long approvalId) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE ac.approval_id = ?")) {
            ps.setLong(1, approvalId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find APPROVAL_CASE: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<ApprovalCase> findByInvestigationId(long investigationId) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE ac.investigation_id = ? ORDER BY ac.approval_id DESC LIMIT 1")) {
            ps.setLong(1, investigationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find APPROVAL_CASE by investigation: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean updateStageAndPendingState(Connection conn, long approvalId, String newStageName, String status,
                                             Long assignedApproverId, String decisionComments, int evidenceCount,
                                             String decisionHistoryJson) {
        // Respect CK_APPROVAL_CASE_DECISION_TRACKING: PENDING/IN_REVIEW must keep decision/decided_by/decided_at NULL
        String sql = "UPDATE APPROVAL_CASE SET stage_name = ?, status = ?, assigned_approver_id = ?, " +
            "decision = NULL, decided_by = NULL, decided_at = NULL, decision_comments = ?, evidence_count = ?, " +
            "decision_history = CAST(? AS jsonb) WHERE approval_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newStageName);
            ps.setString(2, status);
            if (assignedApproverId != null) ps.setLong(3, assignedApproverId); else ps.setNull(3, Types.BIGINT);
            ps.setString(4, decisionComments);
            ps.setInt(5, evidenceCount);
            ps.setString(6, decisionHistoryJson);
            ps.setLong(7, approvalId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update APPROVAL_CASE stage: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean updateTerminalDecision(Connection conn, long approvalId, String status, String decision,
                                          Long assignedApproverId, long decidedBy, String decisionComments,
                                          String decisionHistoryJson) {
        String sql = "UPDATE APPROVAL_CASE SET status = ?, decision = ?, assigned_approver_id = COALESCE(?, assigned_approver_id), " +
            "decided_by = ?, decided_at = GREATEST(CURRENT_TIMESTAMP, created_at), decision_comments = ?, " +
            "decision_history = CAST(? AS jsonb) WHERE approval_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, decision);
            if (assignedApproverId != null) ps.setLong(3, assignedApproverId); else ps.setNull(3, Types.BIGINT);
            ps.setLong(4, decidedBy);
            ps.setString(5, decisionComments);
            ps.setString(6, decisionHistoryJson);
            ps.setLong(7, approvalId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to record terminal APPROVAL_CASE decision: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean appendClosureHistory(Connection conn, long approvalId, String decisionHistoryJson) {
        String sql = "UPDATE APPROVAL_CASE SET decision_history = CAST(? AS jsonb) WHERE approval_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, decisionHistoryJson);
            ps.setLong(2, approvalId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update APPROVAL_CASE closure history: " + e.getMessage(), e);
        }
    }

    private ApprovalCase mapRow(ResultSet rs) throws SQLException {
        ApprovalCase ac = new ApprovalCase();
        ac.setApprovalId(rs.getLong("approval_id"));
        ac.setExceptionId(rs.getLong("exception_id"));
        ac.setInvestigationId(rs.getLong("investigation_id"));
        long stId = rs.getLong("stage_id");
        ac.setStageId(rs.wasNull() ? null : stId);
        ac.setStageName(rs.getString("stage_name"));
        long appId = rs.getLong("assigned_approver_id");
        ac.setAssignedApproverId(rs.wasNull() ? null : appId);
        ac.setDecision(rs.getString("decision"));
        long decBy = rs.getLong("decided_by");
        ac.setDecidedBy(rs.wasNull() ? null : decBy);
        ac.setDecidedAt(rs.getObject("decided_at", OffsetDateTime.class));
        ac.setDecisionComments(rs.getString("decision_comments"));
        ac.setStatus(rs.getString("status"));
        ac.setOwnerUserId(rs.getLong("owner_user_id"));
        ac.setEvidenceCount(rs.getInt("evidence_count"));
        ac.setDecisionHistory(rs.getString("decision_history"));
        ac.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        ac.setRiskCode(rs.getString("risk_code"));
        ac.setRiskCategory(rs.getString("risk_category"));
        ac.setMetricName(rs.getString("metric_name"));
        ac.setVariancePercentage(rs.getBigDecimal("variance_percentage"));
        ac.setExceptionStatus(rs.getString("exception_status"));
        ac.setInvestigationStatus(rs.getString("investigation_status"));
        ac.setOwnerName(rs.getString("owner_name"));
        ac.setAssignedApproverName(rs.getString("assigned_approver_name"));
        return ac;
    }
}
