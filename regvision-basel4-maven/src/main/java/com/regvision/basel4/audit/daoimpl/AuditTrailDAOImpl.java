package com.regvision.basel4.audit.daoimpl;

import com.regvision.basel4.audit.dao.AuditTrailDAO;
import com.regvision.basel4.audit.entity.AuditTrail;
import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

public class AuditTrailDAOImpl implements AuditTrailDAO {
    private static final String INSERT_SQL =
        "INSERT INTO AUDIT_TRAIL (module_code, reference_id, actor_user_id, target_entity_type, " +
        "target_entity_id, bank_id, correlation_id, ip_address, action_type, old_value, new_value, " +
        "action_by, status, remarks) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    @Override
    public long insert(AuditTrail entry) {
        try (Connection conn = DBConnection.getConnection()) {
            return insert(conn, entry);
        } catch (SQLException e) {
            throw new DataAccessException("Error inserting AUDIT_TRAIL entry: " + e.getMessage(), e);
        }
    }

    @Override
    public long insert(Connection conn, AuditTrail entry) {
        try (PreparedStatement ps = conn.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, entry.getModuleCode());
            ps.setString(2, entry.getReferenceId());
            if (entry.getActorUserId() != null) ps.setLong(3, entry.getActorUserId());
            else ps.setNull(3, Types.BIGINT);
            ps.setString(4, entry.getTargetEntityType());
            ps.setString(5, entry.getTargetEntityId());
            if (entry.getBankId() != null) ps.setLong(6, entry.getBankId());
            else ps.setNull(6, Types.BIGINT);
            ps.setString(7, entry.getCorrelationId());
            ps.setString(8, entry.getIpAddress());
            ps.setString(9, entry.getActionType());
            ps.setString(10, entry.getOldValue());
            ps.setString(11, entry.getNewValue());
            ps.setString(12, entry.getActionBy());
            ps.setString(13, entry.getStatus() == null ? "SUCCESS" : entry.getStatus());
            ps.setString(14, entry.getRemarks());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    long id = keys.getLong(1);
                    entry.setAuditId(id);
                    return id;
                }
            }
            return 0L;
        } catch (SQLException e) {
            throw new DataAccessException("Error inserting AUDIT_TRAIL entry: " + e.getMessage(), e);
        }
    }

    @Override
    public List<AuditTrail> findAll(String moduleCode, String actionType, String search, int limit) {
        StringBuilder sql = new StringBuilder(
            "SELECT audit_id, module_code, reference_id, actor_user_id, target_entity_type, " +
            "target_entity_id, bank_id, correlation_id, ip_address, action_type, old_value, " +
            "new_value, action_by, action_timestamp, status, remarks FROM AUDIT_TRAIL WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();
        if (moduleCode != null && !moduleCode.isBlank() && !"All".equalsIgnoreCase(moduleCode)) {
            sql.append(" AND UPPER(module_code) = UPPER(?)");
            params.add(moduleCode.trim());
        }
        if (actionType != null && !actionType.isBlank() && !"All".equalsIgnoreCase(actionType)) {
            sql.append(" AND UPPER(action_type) = UPPER(?)");
            params.add(actionType.trim());
        }
        if (search != null && !search.isBlank()) {
            sql.append(" AND (LOWER(COALESCE(remarks, '')) LIKE ? OR LOWER(action_by) LIKE ? OR LOWER(module_code) LIKE ? OR LOWER(COALESCE(reference_id, '')) LIKE ?)");
            String like = "%" + search.trim().toLowerCase() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
        sql.append(" ORDER BY action_timestamp DESC, audit_id DESC LIMIT ?");
        params.add(limit > 0 && limit <= 1000 ? limit : 200);

        List<AuditTrail> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Error querying AUDIT_TRAIL: " + e.getMessage(), e);
        }
    }

    private AuditTrail mapRow(ResultSet rs) throws SQLException {
        AuditTrail a = new AuditTrail();
        a.setAuditId(rs.getLong("audit_id"));
        a.setModuleCode(rs.getString("module_code"));
        a.setReferenceId(rs.getString("reference_id"));
        long actor = rs.getLong("actor_user_id");
        a.setActorUserId(rs.wasNull() ? null : actor);
        a.setTargetEntityType(rs.getString("target_entity_type"));
        a.setTargetEntityId(rs.getString("target_entity_id"));
        long bankId = rs.getLong("bank_id");
        a.setBankId(rs.wasNull() ? null : bankId);
        a.setCorrelationId(rs.getString("correlation_id"));
        a.setIpAddress(rs.getString("ip_address"));
        a.setActionType(rs.getString("action_type"));
        a.setOldValue(rs.getString("old_value"));
        a.setNewValue(rs.getString("new_value"));
        a.setActionBy(rs.getString("action_by"));
        a.setActionTimestamp(rs.getObject("action_timestamp", OffsetDateTime.class));
        a.setStatus(rs.getString("status"));
        a.setRemarks(rs.getString("remarks"));
        return a;
    }
}
