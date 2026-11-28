package com.regvision.basel4.workflow.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.workflow.dao.WorkflowStageMasterDAO;
import com.regvision.basel4.workflow.entity.WorkflowStageMaster;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class WorkflowStageMasterDAOImpl implements WorkflowStageMasterDAO {
    private static final String BASE_SELECT =
        "SELECT w.stage_id, w.workflow_definition_code, w.stage_name, w.stage_order, w.role_id, " +
        "w.status, w.created_by, w.created_at, w.updated_by, w.updated_at, " +
        "r.role_code, r.role_name " +
        "FROM WORKFLOW_STAGE_MASTER w " +
        "JOIN ROLES r ON r.role_id = w.role_id ";

    @Override
    public List<WorkflowStageMaster> findActiveByDefinition(String definitionCode) {
        String sql = BASE_SELECT +
            "WHERE w.workflow_definition_code = ? AND w.status = 'ACTIVE' ORDER BY w.stage_order ASC";
        List<WorkflowStageMaster> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, definitionCode);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load WORKFLOW_STAGE_MASTER: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<WorkflowStageMaster> findById(long stageId) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE w.stage_id = ?")) {
            ps.setLong(1, stageId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find WORKFLOW_STAGE_MASTER by id: " + e.getMessage(), e);
        }
    }

    private WorkflowStageMaster mapRow(ResultSet rs) throws SQLException {
        WorkflowStageMaster s = new WorkflowStageMaster();
        s.setStageId(rs.getLong("stage_id"));
        s.setWorkflowDefinitionCode(rs.getString("workflow_definition_code"));
        s.setStageName(rs.getString("stage_name"));
        s.setStageOrder(rs.getInt("stage_order"));
        s.setRoleId(rs.getLong("role_id"));
        s.setStatus(rs.getString("status"));
        s.setCreatedBy(rs.getLong("created_by"));
        s.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        s.setUpdatedBy(rs.getLong("updated_by"));
        s.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        s.setRoleCode(rs.getString("role_code"));
        s.setRoleName(rs.getString("role_name"));
        return s;
    }
}
