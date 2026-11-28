package com.regvision.basel4.workflow.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.workflow.dao.WorkflowTransitionHistoryDAO;
import com.regvision.basel4.workflow.entity.WorkflowTransitionHistory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

public class WorkflowTransitionHistoryDAOImpl implements WorkflowTransitionHistoryDAO {
    private static final String BASE_SELECT =
        "SELECT wth.transition_id, wth.workflow_instance_id, wth.report_request_id, wth.from_stage_id, " +
        "wth.to_stage_id, wth.from_status, wth.to_status, wth.transition_type, wth.decision, " +
        "wth.action_by, wth.remarks, wth.transitioned_at, " +
        "fs.stage_name AS from_stage_name, ts.stage_name AS to_stage_name, u.full_name AS action_by_name " +
        "FROM WORKFLOW_TRANSITION_HISTORY wth " +
        "LEFT JOIN WORKFLOW_STAGE_MASTER fs ON fs.stage_id = wth.from_stage_id " +
        "LEFT JOIN WORKFLOW_STAGE_MASTER ts ON ts.stage_id = wth.to_stage_id " +
        "JOIN USERS u ON u.user_id = wth.action_by ";

    @Override
    public List<WorkflowTransitionHistory> findByInstanceId(long workflowInstanceId) {
        return query(BASE_SELECT + "WHERE wth.workflow_instance_id = ? ORDER BY wth.transitioned_at DESC, wth.transition_id DESC", workflowInstanceId);
    }

    @Override
    public List<WorkflowTransitionHistory> findByRequestId(long reportRequestId) {
        return query(BASE_SELECT + "WHERE wth.report_request_id = ? ORDER BY wth.transitioned_at DESC, wth.transition_id DESC", reportRequestId);
    }

    private List<WorkflowTransitionHistory> query(String sql, long idParam) {
        List<WorkflowTransitionHistory> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, idParam);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    WorkflowTransitionHistory h = new WorkflowTransitionHistory();
                    h.setTransitionId(rs.getLong("transition_id"));
                    h.setWorkflowInstanceId(rs.getLong("workflow_instance_id"));
                    h.setReportRequestId(rs.getLong("report_request_id"));
                    long fs = rs.getLong("from_stage_id");
                    h.setFromStageId(rs.wasNull() ? null : fs);
                    long ts = rs.getLong("to_stage_id");
                    h.setToStageId(rs.wasNull() ? null : ts);
                    h.setFromStatus(rs.getString("from_status"));
                    h.setToStatus(rs.getString("to_status"));
                    h.setTransitionType(rs.getString("transition_type"));
                    h.setDecision(rs.getString("decision"));
                    h.setActionBy(rs.getLong("action_by"));
                    h.setRemarks(rs.getString("remarks"));
                    h.setTransitionedAt(rs.getObject("transitioned_at", OffsetDateTime.class));
                    h.setFromStageName(rs.getString("from_stage_name"));
                    h.setToStageName(rs.getString("to_stage_name"));
                    h.setActionByName(rs.getString("action_by_name"));
                    list.add(h);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load WORKFLOW_TRANSITION_HISTORY: " + e.getMessage(), e);
        }
    }
}
