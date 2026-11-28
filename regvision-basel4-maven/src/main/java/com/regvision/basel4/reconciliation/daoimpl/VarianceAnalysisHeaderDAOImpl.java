package com.regvision.basel4.reconciliation.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.reconciliation.dao.VarianceAnalysisHeaderDAO;
import com.regvision.basel4.reconciliation.entity.VarianceAnalysisHeader;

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

public class VarianceAnalysisHeaderDAOImpl implements VarianceAnalysisHeaderDAO {
    private static final String BASE_SELECT =
        "SELECT v.variance_run_id, v.reconciliation_id, v.calculation_id, v.reporting_period, " +
        "v.period_start, v.period_end, v.business_date, v.threshold_percentage, v.risk_type, " +
        "v.total_metrics, v.critical_count, v.high_count, v.medium_count, v.low_count, v.info_count, " +
        "v.breach_count, v.created_by, v.created_at, v.risk_id, v.metric_name, v.current_value, " +
        "v.previous_value, v.variance_percentage, v.severity, v.breach_flag, rmm.risk_code " +
        "FROM VARIANCE_ANALYSIS_HEADER v " +
        "LEFT JOIN RISK_METRIC_MASTER rmm ON rmm.risk_id = v.risk_id ";

    @Override
    public VarianceAnalysisHeader create(Connection conn, VarianceAnalysisHeader v) {
        String sql = "INSERT INTO VARIANCE_ANALYSIS_HEADER (" +
            "reconciliation_id, calculation_id, reporting_period, period_start, period_end, business_date, " +
            "threshold_percentage, risk_type, total_metrics, critical_count, high_count, medium_count, " +
            "low_count, info_count, breach_count, created_by, risk_id, metric_name, current_value, " +
            "previous_value, variance_percentage, severity, breach_flag" +
            ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) " +
            "RETURNING variance_run_id, created_at";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (v.getReconciliationId() != null) ps.setLong(1, v.getReconciliationId()); else ps.setNull(1, Types.BIGINT);
            if (v.getCalculationId() != null) ps.setLong(2, v.getCalculationId()); else ps.setNull(2, Types.BIGINT);
            ps.setString(3, v.getReportingPeriod());
            if (v.getPeriodStart() != null) ps.setDate(4, Date.valueOf(v.getPeriodStart())); else ps.setNull(4, Types.DATE);
            if (v.getPeriodEnd() != null) ps.setDate(5, Date.valueOf(v.getPeriodEnd())); else ps.setNull(5, Types.DATE);
            ps.setDate(6, Date.valueOf(v.getBusinessDate()));
            ps.setBigDecimal(7, v.getThresholdPercentage());
            ps.setString(8, v.getRiskType());
            ps.setInt(9, v.getTotalMetrics());
            ps.setInt(10, v.getCriticalCount());
            ps.setInt(11, v.getHighCount());
            ps.setInt(12, v.getMediumCount());
            ps.setInt(13, v.getLowCount());
            ps.setInt(14, v.getInfoCount());
            ps.setInt(15, v.getBreachCount());
            ps.setString(16, v.getCreatedBy());
            if (v.getRiskId() != null) ps.setLong(17, v.getRiskId()); else ps.setNull(17, Types.BIGINT);
            ps.setString(18, v.getMetricName());
            ps.setBigDecimal(19, v.getCurrentValue());
            ps.setBigDecimal(20, v.getPreviousValue());
            ps.setBigDecimal(21, v.getVariancePercentage());
            ps.setString(22, v.getSeverity());
            ps.setString(23, v.getBreachFlag());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    v.setVarianceRunId(rs.getLong("variance_run_id"));
                    v.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                }
            }
            return v;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to insert VARIANCE_ANALYSIS_HEADER: " + e.getMessage(), e);
        }
    }

    @Override
    public List<VarianceAnalysisHeader> findLatestByRunOrAll(String riskType) {
        StringBuilder sb = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (riskType != null && !riskType.trim().isEmpty() && !"ALL".equalsIgnoreCase(riskType.trim())) {
            sb.append("AND UPPER(v.risk_type) = UPPER(?) ");
            params.add(riskType.trim());
        }
        sb.append("ORDER BY v.variance_run_id DESC LIMIT 50");
        List<VarianceAnalysisHeader> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sb.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load VARIANCE_ANALYSIS_HEADER: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<VarianceAnalysisHeader> findById(long varianceRunId) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE v.variance_run_id = ?")) {
            ps.setLong(1, varianceRunId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find VARIANCE_ANALYSIS_HEADER: " + e.getMessage(), e);
        }
    }

    private VarianceAnalysisHeader mapRow(ResultSet rs) throws SQLException {
        VarianceAnalysisHeader v = new VarianceAnalysisHeader();
        v.setVarianceRunId(rs.getLong("variance_run_id"));
        long reconId = rs.getLong("reconciliation_id");
        v.setReconciliationId(rs.wasNull() ? null : reconId);
        long calcId = rs.getLong("calculation_id");
        v.setCalculationId(rs.wasNull() ? null : calcId);
        v.setReportingPeriod(rs.getString("reporting_period"));
        Date pStart = rs.getDate("period_start");
        v.setPeriodStart(pStart == null ? null : pStart.toLocalDate());
        Date pEnd = rs.getDate("period_end");
        v.setPeriodEnd(pEnd == null ? null : pEnd.toLocalDate());
        Date bDate = rs.getDate("business_date");
        v.setBusinessDate(bDate == null ? null : bDate.toLocalDate());
        v.setThresholdPercentage(rs.getBigDecimal("threshold_percentage"));
        v.setRiskType(rs.getString("risk_type"));
        v.setTotalMetrics(rs.getInt("total_metrics"));
        v.setCriticalCount(rs.getInt("critical_count"));
        v.setHighCount(rs.getInt("high_count"));
        v.setMediumCount(rs.getInt("medium_count"));
        v.setLowCount(rs.getInt("low_count"));
        v.setInfoCount(rs.getInt("info_count"));
        v.setBreachCount(rs.getInt("breach_count"));
        v.setCreatedBy(rs.getString("created_by"));
        v.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        long rId = rs.getLong("risk_id");
        v.setRiskId(rs.wasNull() ? null : rId);
        v.setMetricName(rs.getString("metric_name"));
        v.setCurrentValue(rs.getBigDecimal("current_value"));
        v.setPreviousValue(rs.getBigDecimal("previous_value"));
        v.setVariancePercentage(rs.getBigDecimal("variance_percentage"));
        v.setSeverity(rs.getString("severity"));
        v.setBreachFlag(rs.getString("breach_flag"));
        v.setRiskCode(rs.getString("risk_code"));
        return v;
    }
}
