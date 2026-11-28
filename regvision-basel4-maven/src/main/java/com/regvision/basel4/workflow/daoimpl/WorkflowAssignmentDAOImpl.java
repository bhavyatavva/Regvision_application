package com.regvision.basel4.workflow.daoimpl;

import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.workflow.dao.WorkflowAssignmentDAO;
import com.regvision.basel4.workflow.entity.WorkflowAssignment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;

public class WorkflowAssignmentDAOImpl implements WorkflowAssignmentDAO {
    @Override
    public WorkflowAssignment create(Connection conn, WorkflowAssignment a) {
        String sql = "INSERT INTO WORKFLOW_ASSIGNMENT (" +
            "workflow_instance_id, assigned_role_id, assigned_user_id, assignment_status, " +
            "reassigned_from_assignment_id, reassignment_reason, completed_at, created_by, updated_by" +
            ") VALUES (?, ?, ?, 'ASSIGNED', ?, ?, NULL, ?, ?) RETURNING assignment_id, assigned_at, created_at";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, a.getWorkflowInstanceId());
            ps.setLong(2, a.getAssignedRoleId());
            ps.setLong(3, a.getAssignedUserId());
            if (a.getReassignedFromAssignmentId() != null) ps.setLong(4, a.getReassignedFromAssignmentId()); else ps.setNull(4, Types.BIGINT);
            ps.setString(5, a.getReassignmentReason());
            ps.setLong(6, a.getCreatedBy());
            ps.setLong(7, a.getUpdatedBy());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    a.setAssignmentId(rs.getLong("assignment_id"));
                    a.setAssignedAt(rs.getObject("assigned_at", OffsetDateTime.class));
                    a.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                }
            }
            return a;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create WORKFLOW_ASSIGNMENT: " + e.getMessage(), e);
        }
    }

    @Override
    public void closeActiveAssignments(Connection conn, long workflowInstanceId, String terminalStatus, String reason, long updatedBy) {
        String sql = "UPDATE WORKFLOW_ASSIGNMENT SET assignment_status = ?, " +
                     "reassignment_reason = COALESCE(?, reassignment_reason), " +
                     "completed_at = GREATEST(CURRENT_TIMESTAMP, assigned_at), " +
                     "updated_by = ?, updated_at = CURRENT_TIMESTAMP " +
                     "WHERE workflow_instance_id = ? AND assignment_status IN ('ASSIGNED', 'IN_PROGRESS')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, terminalStatus);
            ps.setString(2, reason);
            ps.setLong(3, updatedBy);
            ps.setLong(4, workflowInstanceId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to close active WORKFLOW_ASSIGNMENT rows: " + e.getMessage(), e);
        }
    }
}
