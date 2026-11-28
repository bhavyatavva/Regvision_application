package com.regvision.basel4.workflow.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.workflow.dao.WorkflowApprovalDAO;
import com.regvision.basel4.workflow.entity.WorkflowApproval;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class WorkflowApprovalDAOImpl implements WorkflowApprovalDAO {
    private static final String BASE_SELECT =
        "SELECT wa.approval_id, wa.workflow_instance_id, wa.report_request_id, wa.stage_id, wa.sequence_no, " +
        "wa.assigned_to, wa.decision, wa.decided_by, wa.decided_at, wa.comments, wa.status, " +
        "wa.created_by, wa.created_at, wa.updated_by, wa.updated_at, " +
        "wsm.stage_name, wsm.stage_order, rl.role_code, rl.role_name, du.full_name AS decided_by_name " +
        "FROM WORKFLOW_APPROVALS wa " +
        "JOIN WORKFLOW_STAGE_MASTER wsm ON wsm.stage_id = wa.stage_id " +
        "JOIN ROLES rl ON rl.role_id = wsm.role_id " +
        "LEFT JOIN USERS du ON du.user_id = wa.decided_by ";

    @Override
    public WorkflowApproval create(Connection conn, WorkflowApproval a) {
        String sql = "INSERT INTO WORKFLOW_APPROVALS (" +
            "workflow_instance_id, report_request_id, stage_id, sequence_no, assigned_to, " +
            "decision, decided_by, decided_at, comments, status, created_by, updated_by" +
            ") VALUES (?, ?, ?, ?, ?, NULL, NULL, NULL, ?, 'PENDING', ?, ?) " +
            "RETURNING approval_id, created_at, updated_at";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, a.getWorkflowInstanceId());
            ps.setLong(2, a.getReportRequestId());
            ps.setLong(3, a.getStageId());
            ps.setInt(4, a.getSequenceNo());
            if (a.getAssignedTo() != null) ps.setLong(5, a.getAssignedTo()); else ps.setNull(5, Types.BIGINT);
            ps.setString(6, a.getComments());
            ps.setLong(7, a.getCreatedBy());
            ps.setLong(8, a.getUpdatedBy());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    a.setApprovalId(rs.getLong("approval_id"));
                    a.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                    a.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
                }
            }
            return a;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create WORKFLOW_APPROVALS row: " + e.getMessage(), e);
        }
    }

    @Override
    public int findMaxSequenceForRequest(Connection conn, long reportRequestId) {
        String sql = "SELECT COALESCE(MAX(sequence_no), 0) FROM WORKFLOW_APPROVALS WHERE report_request_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, reportRequestId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to query max approval sequence: " + e.getMessage(), e);
        }
    }

    @Override
    public List<WorkflowApproval> findByInstanceId(long workflowInstanceId) {
        String sql = BASE_SELECT + "WHERE wa.workflow_instance_id = ? ORDER BY wa.sequence_no ASC";
        List<WorkflowApproval> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, workflowInstanceId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load WORKFLOW_APPROVALS: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<WorkflowApproval> findByInstanceAndStage(Connection conn, long workflowInstanceId, long stageId) {
        String sql = BASE_SELECT + "WHERE wa.workflow_instance_id = ? AND wa.stage_id = ? ORDER BY wa.sequence_no DESC LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, workflowInstanceId);
            ps.setLong(2, stageId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find WORKFLOW_APPROVALS for stage: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean recordDecision(Connection conn, long approvalId, String status, String decision, long decidedBy, String comments) {
        String sql = "UPDATE WORKFLOW_APPROVALS SET status = ?, decision = ?, decided_by = ?, " +
                     "decided_at = GREATEST(CURRENT_TIMESTAMP, created_at), comments = ?, " +
                     "updated_by = ?, updated_at = CURRENT_TIMESTAMP WHERE approval_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, decision);
            ps.setLong(3, decidedBy);
            ps.setString(4, comments);
            ps.setLong(5, decidedBy);
            ps.setLong(6, approvalId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to record WORKFLOW_APPROVALS decision: " + e.getMessage(), e);
        }
    }

    @Override
    public void resetAllToPending(Connection conn, long workflowInstanceId, long updatedBy) {
        String sql = "UPDATE WORKFLOW_APPROVALS SET status = 'PENDING', decision = NULL, decided_by = NULL, " +
                     "decided_at = NULL, comments = NULL, updated_by = ?, updated_at = CURRENT_TIMESTAMP " +
                     "WHERE workflow_instance_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, updatedBy);
            ps.setLong(2, workflowInstanceId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to reset WORKFLOW_APPROVALS to PENDING: " + e.getMessage(), e);
        }
    }

    @Override
    public void cancelPendingForInstance(Connection conn, long workflowInstanceId, long updatedBy) {
        String sql = "UPDATE WORKFLOW_APPROVALS SET status = 'CANCELLED', updated_by = ?, updated_at = CURRENT_TIMESTAMP " +
                     "WHERE workflow_instance_id = ? AND status = 'PENDING'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, updatedBy);
            ps.setLong(2, workflowInstanceId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to cancel pending WORKFLOW_APPROVALS: " + e.getMessage(), e);
        }
    }

    private WorkflowApproval mapRow(ResultSet rs) throws SQLException {
        WorkflowApproval a = new WorkflowApproval();
        a.setApprovalId(rs.getLong("approval_id"));
        a.setWorkflowInstanceId(rs.getLong("workflow_instance_id"));
        a.setReportRequestId(rs.getLong("report_request_id"));
        a.setStageId(rs.getLong("stage_id"));
        a.setSequenceNo(rs.getInt("sequence_no"));
        long atId = rs.getLong("assigned_to");
        a.setAssignedTo(rs.wasNull() ? null : atId);
        a.setDecision(rs.getString("decision"));
        long dbId = rs.getLong("decided_by");
        a.setDecidedBy(rs.wasNull() ? null : dbId);
        a.setDecidedAt(rs.getObject("decided_at", OffsetDateTime.class));
        a.setComments(rs.getString("comments"));
        a.setStatus(rs.getString("status"));
        a.setCreatedBy(rs.getLong("created_by"));
        a.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        a.setUpdatedBy(rs.getLong("updated_by"));
        a.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        a.setStageName(rs.getString("stage_name"));
        a.setStageOrder(rs.getInt("stage_order"));
        a.setRoleCode(rs.getString("role_code"));
        a.setRoleName(rs.getString("role_name"));
        a.setDecidedByName(rs.getString("decided_by_name"));
        return a;
    }
}
