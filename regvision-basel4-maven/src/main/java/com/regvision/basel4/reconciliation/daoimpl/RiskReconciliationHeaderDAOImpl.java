package com.regvision.basel4.reconciliation.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.reconciliation.dao.RiskReconciliationHeaderDAO;
import com.regvision.basel4.reconciliation.entity.RiskReconciliationHeader;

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

public class RiskReconciliationHeaderDAOImpl implements RiskReconciliationHeaderDAO {
    private static final String BASE_SELECT =
        "SELECT h.reconciliation_id, h.calculation_id, h.report_id, h.reconciliation_version, h.is_latest, " +
        "h.reporting_period, h.period_start, h.period_end, h.business_date, h.currency_code, h.risk_category, " +
        "h.match_tolerance, h.source_total, h.report_total, h.variance_amount, h.total_records, " +
        "h.matched_records, h.unmatched_records, h.match_rate, h.status, h.run_by, h.run_datetime, " +
        "h.finalized_at, h.finalized_by, h.risk_input_id, h.calculation_result_id, h.risk_id, h.metric_name, " +
        "h.source_record_key, h.report_record_key, h.calculated_value, h.source_value, h.difference_amount, " +
        "h.variance_percentage, h.reconciliation_status, rmm.risk_code " +
        "FROM RISK_RECONCILIATION_HEADER h " +
        "LEFT JOIN RISK_METRIC_MASTER rmm ON rmm.risk_id = h.risk_id ";

    @Override
    public RiskReconciliationHeader createLatest(Connection conn, RiskReconciliationHeader h) {
        try {
            int nextVer = 1;
            try (PreparedStatement psMax = conn.prepareStatement(
                "SELECT COALESCE(MAX(reconciliation_version), 0) FROM RISK_RECONCILIATION_HEADER WHERE calculation_id = ? AND risk_category = ?")) {
                psMax.setLong(1, h.getCalculationId());
                psMax.setString(2, h.getRiskCategory());
                try (ResultSet rs = psMax.executeQuery()) {
                    if (rs.next()) nextVer = rs.getInt(1) + 1;
                }
            }
            try (PreparedStatement psUnset = conn.prepareStatement(
                "UPDATE RISK_RECONCILIATION_HEADER SET is_latest = FALSE WHERE calculation_id = ? AND risk_category = ? AND is_latest = TRUE")) {
                psUnset.setLong(1, h.getCalculationId());
                psUnset.setString(2, h.getRiskCategory());
                psUnset.executeUpdate();
            }

            h.setReconciliationVersion(nextVer);
            h.setLatest(true);

            String sql = "INSERT INTO RISK_RECONCILIATION_HEADER (" +
                "calculation_id, report_id, reconciliation_version, is_latest, reporting_period, period_start, period_end, " +
                "business_date, currency_code, risk_category, match_tolerance, source_total, report_total, variance_amount, " +
                "total_records, matched_records, unmatched_records, match_rate, status, run_by, finalized_at, finalized_by, " +
                "risk_input_id, calculation_result_id, risk_id, metric_name, source_record_key, report_record_key, " +
                "calculated_value, source_value, difference_amount, variance_percentage, reconciliation_status" +
                ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                "RETURNING reconciliation_id, run_datetime";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, h.getCalculationId());
                if (h.getReportId() != null) ps.setLong(2, h.getReportId()); else ps.setNull(2, Types.BIGINT);
                ps.setInt(3, h.getReconciliationVersion());
                ps.setBoolean(4, h.isLatest());
                ps.setString(5, h.getReportingPeriod());
                if (h.getPeriodStart() != null) ps.setDate(6, Date.valueOf(h.getPeriodStart())); else ps.setNull(6, Types.DATE);
                if (h.getPeriodEnd() != null) ps.setDate(7, Date.valueOf(h.getPeriodEnd())); else ps.setNull(7, Types.DATE);
                if (h.getBusinessDate() != null) ps.setDate(8, Date.valueOf(h.getBusinessDate())); else ps.setNull(8, Types.DATE);
                ps.setString(9, h.getCurrencyCode());
                ps.setString(10, h.getRiskCategory());
                ps.setBigDecimal(11, h.getMatchTolerance());
                ps.setBigDecimal(12, h.getSourceTotal());
                ps.setBigDecimal(13, h.getReportTotal());
                ps.setBigDecimal(14, h.getVarianceAmount());
                ps.setInt(15, h.getTotalRecords());
                ps.setInt(16, h.getMatchedRecords());
                ps.setInt(17, h.getUnmatchedRecords());
                ps.setBigDecimal(18, h.getMatchRate());
                ps.setString(19, h.getStatus());
                ps.setLong(20, h.getRunBy());
                if (h.getFinalizedAt() != null && h.getFinalizedBy() != null) {
                    ps.setObject(21, h.getFinalizedAt());
                    ps.setLong(22, h.getFinalizedBy());
                } else {
                    ps.setNull(21, Types.TIMESTAMP_WITH_TIMEZONE);
                    ps.setNull(22, Types.BIGINT);
                }
                if (h.getRiskInputId() != null) ps.setLong(23, h.getRiskInputId()); else ps.setNull(23, Types.BIGINT);
                if (h.getCalculationResultId() != null) ps.setLong(24, h.getCalculationResultId()); else ps.setNull(24, Types.BIGINT);
                if (h.getRiskId() != null) ps.setLong(25, h.getRiskId()); else ps.setNull(25, Types.BIGINT);
                ps.setString(26, h.getMetricName());
                ps.setString(27, h.getSourceRecordKey() == null ? "" : h.getSourceRecordKey());
                ps.setString(28, h.getReportRecordKey() == null ? "" : h.getReportRecordKey());
                ps.setBigDecimal(29, h.getCalculatedValue());
                ps.setBigDecimal(30, h.getSourceValue());
                ps.setBigDecimal(31, h.getDifferenceAmount());
                ps.setBigDecimal(32, h.getVariancePercentage());
                ps.setString(33, h.getReconciliationStatus());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        h.setReconciliationId(rs.getLong("reconciliation_id"));
                        h.setRunDatetime(rs.getObject("run_datetime", OffsetDateTime.class));
                    }
                }
            }
            return h;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to insert RISK_RECONCILIATION_HEADER: " + e.getMessage(), e);
        }
    }

    @Override
    public List<RiskReconciliationHeader> findLatestAll(String riskCategory, String reportingPeriod) {
        StringBuilder sb = new StringBuilder(BASE_SELECT).append("WHERE h.is_latest = TRUE ");
        List<Object> params = new ArrayList<>();
        if (riskCategory != null && !riskCategory.trim().isEmpty() && !"ALL".equalsIgnoreCase(riskCategory.trim())) {
            sb.append("AND UPPER(h.risk_category) = UPPER(?) ");
            params.add(riskCategory.trim());
        }
        if (reportingPeriod != null && !reportingPeriod.trim().isEmpty()) {
            sb.append("AND LOWER(h.reporting_period) = LOWER(?) ");
            params.add(reportingPeriod.trim());
        }
        sb.append("ORDER BY h.reconciliation_id DESC");

        List<RiskReconciliationHeader> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sb.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load RISK_RECONCILIATION_HEADER: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<RiskReconciliationHeader> findById(long reconciliationId) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE h.reconciliation_id = ?")) {
            ps.setLong(1, reconciliationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find RISK_RECONCILIATION_HEADER: " + e.getMessage(), e);
        }
    }

    @Override
    public int resetLatestForAll(Connection conn) {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE RISK_RECONCILIATION_HEADER SET is_latest = FALSE WHERE is_latest = TRUE")) {
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to reset latest reconciliation rows: " + e.getMessage(), e);
        }
    }

    private RiskReconciliationHeader mapRow(ResultSet rs) throws SQLException {
        RiskReconciliationHeader h = new RiskReconciliationHeader();
        h.setReconciliationId(rs.getLong("reconciliation_id"));
        h.setCalculationId(rs.getLong("calculation_id"));
        long repId = rs.getLong("report_id");
        h.setReportId(rs.wasNull() ? null : repId);
        h.setReconciliationVersion(rs.getInt("reconciliation_version"));
        h.setLatest(rs.getBoolean("is_latest"));
        h.setReportingPeriod(rs.getString("reporting_period"));
        Date psDate = rs.getDate("period_start");
        h.setPeriodStart(psDate == null ? null : psDate.toLocalDate());
        Date peDate = rs.getDate("period_end");
        h.setPeriodEnd(peDate == null ? null : peDate.toLocalDate());
        Date bDate = rs.getDate("business_date");
        h.setBusinessDate(bDate == null ? null : bDate.toLocalDate());
        h.setCurrencyCode(rs.getString("currency_code"));
        h.setRiskCategory(rs.getString("risk_category"));
        h.setMatchTolerance(rs.getBigDecimal("match_tolerance"));
        h.setSourceTotal(rs.getBigDecimal("source_total"));
        h.setReportTotal(rs.getBigDecimal("report_total"));
        h.setVarianceAmount(rs.getBigDecimal("variance_amount"));
        h.setTotalRecords(rs.getInt("total_records"));
        h.setMatchedRecords(rs.getInt("matched_records"));
        h.setUnmatchedRecords(rs.getInt("unmatched_records"));
        h.setMatchRate(rs.getBigDecimal("match_rate"));
        h.setStatus(rs.getString("status"));
        h.setRunBy(rs.getLong("run_by"));
        h.setRunDatetime(rs.getObject("run_datetime", OffsetDateTime.class));
        h.setFinalizedAt(rs.getObject("finalized_at", OffsetDateTime.class));
        long finBy = rs.getLong("finalized_by");
        h.setFinalizedBy(rs.wasNull() ? null : finBy);
        long riId = rs.getLong("risk_input_id");
        h.setRiskInputId(rs.wasNull() ? null : riId);
        long crId = rs.getLong("calculation_result_id");
        h.setCalculationResultId(rs.wasNull() ? null : crId);
        long riskId = rs.getLong("risk_id");
        h.setRiskId(rs.wasNull() ? null : riskId);
        h.setMetricName(rs.getString("metric_name"));
        h.setSourceRecordKey(rs.getString("source_record_key"));
        h.setReportRecordKey(rs.getString("report_record_key"));
        h.setCalculatedValue(rs.getBigDecimal("calculated_value"));
        h.setSourceValue(rs.getBigDecimal("source_value"));
        h.setDifferenceAmount(rs.getBigDecimal("difference_amount"));
        h.setVariancePercentage(rs.getBigDecimal("variance_percentage"));
        h.setReconciliationStatus(rs.getString("reconciliation_status"));
        h.setRiskCode(rs.getString("risk_code"));
        return h;
    }
}
