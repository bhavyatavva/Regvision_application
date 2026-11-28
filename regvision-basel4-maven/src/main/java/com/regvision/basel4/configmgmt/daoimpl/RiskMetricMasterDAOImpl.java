package com.regvision.basel4.configmgmt.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.configmgmt.dao.RiskMetricMasterDAO;
import com.regvision.basel4.configmgmt.entity.RiskMetricMaster;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

public class RiskMetricMasterDAOImpl implements RiskMetricMasterDAO {
    @Override
    public List<RiskMetricMaster> findAllActive() {
        String sql = "SELECT risk_id, risk_code, risk_category, metric_code, metric_name, description, " +
                     "status, created_by, created_at, updated_by, updated_at " +
                     "FROM RISK_METRIC_MASTER WHERE status = 'ACTIVE' ORDER BY risk_id ASC";
        List<RiskMetricMaster> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                RiskMetricMaster r = new RiskMetricMaster();
                r.setRiskId(rs.getLong("risk_id"));
                r.setRiskCode(rs.getString("risk_code"));
                r.setRiskCategory(rs.getString("risk_category"));
                r.setMetricCode(rs.getString("metric_code"));
                r.setMetricName(rs.getString("metric_name"));
                r.setDescription(rs.getString("description"));
                r.setStatus(rs.getString("status"));
                r.setCreatedBy(rs.getString("created_by"));
                r.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                long ub = rs.getLong("updated_by");
                r.setUpdatedBy(rs.wasNull() ? null : ub);
                r.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
                list.add(r);
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load risk metrics: " + e.getMessage(), e);
        }
    }
}
