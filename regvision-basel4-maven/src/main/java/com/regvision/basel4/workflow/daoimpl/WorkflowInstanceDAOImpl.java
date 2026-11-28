package com.regvision.basel4.workflow.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.workflow.dao.WorkflowInstanceDAO;
import com.regvision.basel4.workflow.entity.WorkflowInstance;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class WorkflowInstanceDAOImpl implements WorkflowInstanceDAO {
    private static final String BASE_SELECT =
        "SELECT wi.workflow_instance_id, wi.report_request_id, wi.workflow_definition_code, wi.workflow_version, " +
        "wi.workflow_status, wi.current_stage_id, wi.assigned_role_id, wi.assigned_user_id, wi.due_date, " +
        "wi.remarks, wi.created_by, wi.created_at, wi.updated_by, wi.updated_at, " +
        "rr.report_code AS report_request_code, rr.report_name, " +
        "rep.report_id AS latest_report_id, rep.report_code AS latest_report_code, rep.report_status AS latest_report_status, " +
        "wsm.stage_name AS current_stage_name, wsm.stage_order AS current_stage_order, " +
        "rl.role_code AS assigned_role_code, rl.role_name AS assigned_role_name, " +
        "au.full_name AS assigned_user_name " +
        "FROM WORKFLOW_INSTANCE wi " +
        "JOIN REPORT_REQUESTS rr ON rr.report_request_id = wi.report_request_id " +
        "JOIN WORKFLOW_STAGE_MASTER wsm ON wsm.stage_id = wi.current_stage_id " +
        "JOIN ROLES rl ON rl.role_id = wi.assigned_role_id " +
        "LEFT JOIN USERS au ON au.user_id = wi.assigned_user_id " +
        "LEFT JOIN LATERAL (" +
        "  SELECT r2.report_id, r2.report_code, r2.report_status " +
        "  FROM REPORTS r2 WHERE r2.report_request_id = wi.report_request_id " +
        "  ORDER BY r2.is_latest_version DESC, r2.report_id DESC LIMIT 1" +
        ") rep ON TRUE ";

    @Override
    public WorkflowInstance create(Connection conn, WorkflowInstance w) {
        String sql = "INSERT INTO WORKFLOW_INSTANCE (" +
            "report_request_id, workflow_definition_code, workflow_version, workflow_status, " +
            "current_stage_id, assigned_role_id, assigned_user_id, due_date, remarks, created_by, updated_by" +
            ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING workflow_instance_id, created_at, updated_at";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, w.getReportRequestId());
            ps.setString(2, w.getWorkflowDefinitionCode());
            ps.setInt(3, w.getWorkflowVersion());
            ps.setString(4, w.getWorkflowStatus());
            ps.setLong(5, w.getCurrentStageId());
            ps.setLong(6, w.getAssignedRoleId());
            if (w.getAssignedUserId() != null) ps.setLong(7, w.getAssignedUserId()); else ps.setNull(7, Types.BIGINT);
            if (w.getDueDate() != null) ps.setDate(8, Date.valueOf(w.getDueDate())); else ps.setNull(8, Types.DATE);
            ps.setString(9, w.getRemarks());
            ps.setLong(10, w.getCreatedBy());
            ps.setLong(11, w.getUpdatedBy());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    w.setWorkflowInstanceId(rs.getLong("workflow_instance_id"));
                    w.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                    w.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
                }
            }
            return w;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create WORKFLOW_INSTANCE: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<WorkflowInstance> findById(long workflowInstanceId) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE wi.workflow_instance_id = ?")) {
            ps.setLong(1, workflowInstanceId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find WORKFLOW_INSTANCE by id: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<WorkflowInstance> findActiveByRequestId(Connection conn, long reportRequestId) {
        String sql = BASE_SELECT +
            "WHERE wi.report_request_id = ? AND wi.workflow_status IN ('INITIATED', 'IN_PROGRESS', 'PENDING_APPROVAL', 'REWORK_REQUIRED') " +
            "ORDER BY wi.workflow_instance_id DESC LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, reportRequestId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find active WORKFLOW_INSTANCE: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<WorkflowInstance> findLatestByRequestId(long reportRequestId) {
        String sql = BASE_SELECT + "WHERE wi.report_request_id = ? ORDER BY wi.workflow_version DESC, wi.workflow_instance_id DESC LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, reportRequestId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find latest WORKFLOW_INSTANCE: " + e.getMessage(), e);
        }
    }

    @Override
    public int findMaxVersionByRequestId(Connection conn, long reportRequestId) {
        String sql = "SELECT COALESCE(MAX(workflow_version), 0) FROM WORKFLOW_INSTANCE WHERE report_request_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, reportRequestId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to query max workflow version: " + e.getMessage(), e);
        }
    }

    @Override
    public List<WorkflowInstance> findAll() {
        List<WorkflowInstance> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "ORDER BY wi.updated_at DESC, wi.workflow_instance_id DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapRow(rs));
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list WORKFLOW_INSTANCE: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean updateState(Connection conn, long workflowInstanceId, String workflowStatus, long currentStageId,
                               long assignedRoleId, Long assignedUserId, String remarks, long updatedBy) {
        String sql = "UPDATE WORKFLOW_INSTANCE SET workflow_status = ?, current_stage_id = ?, assigned_role_id = ?, " +
                     "assigned_user_id = ?, remarks = ?, updated_by = ?, updated_at = CURRENT_TIMESTAMP " +
                     "WHERE workflow_instance_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, workflowStatus);
            ps.setLong(2, currentStageId);
            ps.setLong(3, assignedRoleId);
            if (assignedUserId != null) ps.setLong(4, assignedUserId); else ps.setNull(4, Types.BIGINT);
            ps.setString(5, remarks);
            ps.setLong(6, updatedBy);
            ps.setLong(7, workflowInstanceId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update WORKFLOW_INSTANCE state: " + e.getMessage(), e);
        }
    }

    private WorkflowInstance mapRow(ResultSet rs) throws SQLException {
        WorkflowInstance w = new WorkflowInstance();
        w.setWorkflowInstanceId(rs.getLong("workflow_instance_id"));
        w.setReportRequestId(rs.getLong("report_request_id"));
        w.setWorkflowDefinitionCode(rs.getString("workflow_definition_code"));
        w.setWorkflowVersion(rs.getInt("workflow_version"));
        w.setWorkflowStatus(rs.getString("workflow_status"));
        w.setCurrentStageId(rs.getLong("current_stage_id"));
        w.setAssignedRoleId(rs.getLong("assigned_role_id"));
        long auId = rs.getLong("assigned_user_id");
        w.setAssignedUserId(rs.wasNull() ? null : auId);
        Date due = rs.getDate("due_date");
        w.setDueDate(due == null ? null : due.toLocalDate());
        w.setRemarks(rs.getString("remarks"));
        w.setCreatedBy(rs.getLong("created_by"));
        w.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        w.setUpdatedBy(rs.getLong("updated_by"));
        w.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        w.setReportRequestCode(rs.getString("report_request_code"));
        w.setReportName(rs.getString("report_name"));
        long lRepId = rs.getLong("latest_report_id");
        w.setLatestReportId(rs.wasNull() ? null : lRepId);
        w.setLatestReportCode(rs.getString("latest_report_code"));
        w.setLatestReportStatus(rs.getString("latest_report_status"));
        w.setCurrentStageName(rs.getString("current_stage_name"));
        w.setCurrentStageOrder(rs.getInt("current_stage_order"));
        w.setAssignedRoleCode(rs.getString("assigned_role_code"));
        w.setAssignedRoleName(rs.getString("assigned_role_name"));
        w.setAssignedUserName(rs.getString("assigned_user_name"));
        return w;
    }
}
