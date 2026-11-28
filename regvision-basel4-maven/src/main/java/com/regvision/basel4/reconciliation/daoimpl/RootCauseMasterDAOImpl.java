package com.regvision.basel4.reconciliation.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.reconciliation.dao.RootCauseMasterDAO;
import com.regvision.basel4.reconciliation.entity.RootCauseMaster;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class RootCauseMasterDAOImpl implements RootCauseMasterDAO {
    private static final String BASE_SELECT =
        "SELECT root_cause_id, root_cause_code, root_cause_type, root_cause_name, description, status, " +
        "created_by, created_at, updated_by, updated_at FROM ROOT_CAUSE_MASTER ";

    @Override
    public List<RootCauseMaster> findAllActive() {
        List<RootCauseMaster> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE status = 'ACTIVE' ORDER BY root_cause_name ASC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapRow(rs));
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load ROOT_CAUSE_MASTER: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<RootCauseMaster> findById(long rootCauseId) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE root_cause_id = ?")) {
            ps.setLong(1, rootCauseId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find ROOT_CAUSE_MASTER: " + e.getMessage(), e);
        }
    }

    private RootCauseMaster mapRow(ResultSet rs) throws SQLException {
        RootCauseMaster r = new RootCauseMaster();
        r.setRootCauseId(rs.getLong("root_cause_id"));
        r.setRootCauseCode(rs.getString("root_cause_code"));
        r.setRootCauseType(rs.getString("root_cause_type"));
        r.setRootCauseName(rs.getString("root_cause_name"));
        r.setDescription(rs.getString("description"));
        r.setStatus(rs.getString("status"));
        r.setCreatedBy(rs.getString("created_by"));
        r.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        long ub = rs.getLong("updated_by");
        r.setUpdatedBy(rs.wasNull() ? null : ub);
        r.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        return r;
    }
}
