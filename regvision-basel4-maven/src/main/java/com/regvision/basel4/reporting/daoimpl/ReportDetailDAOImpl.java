package com.regvision.basel4.reporting.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.reporting.dao.ReportDetailDAO;
import com.regvision.basel4.reporting.entity.ReportDetail;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

public class ReportDetailDAOImpl implements ReportDetailDAO {
    @Override
    public void insertBatch(Connection conn, List<ReportDetail> details) {
        if (details == null || details.isEmpty()) return;
        String sql = "INSERT INTO REPORT_DETAILS (" +
            "record_type, report_id, calculation_id, report_source_id, source_category, metric_result_id, " +
            "category_name, metric_code, metric_name, metric_value, unit_code, currency_code, " +
            "calculation_version, calculated_at, metric_status, created_by" +
            ") VALUES (?, ?, ?, ?, ?, NULL, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (ReportDetail d : details) {
                ps.setString(1, d.getRecordType() == null ? "METRIC" : d.getRecordType());
                ps.setLong(2, d.getReportId());
                if (d.getCalculationId() != null) ps.setLong(3, d.getCalculationId()); else ps.setNull(3, Types.BIGINT);
                if ("SOURCE".equals(d.getRecordType())) {
                    ps.setLong(4, d.getReportSourceId());
                    ps.setString(5, d.getSourceCategory());
                } else {
                    ps.setNull(4, Types.BIGINT);
                    ps.setNull(5, Types.VARCHAR);
                }
                ps.setString(6, d.getCategoryName());
                ps.setString(7, d.getMetricCode());
                ps.setString(8, d.getMetricName());
                ps.setBigDecimal(9, d.getMetricValue());
                ps.setString(10, d.getUnitCode());
                ps.setString(11, d.getCurrencyCode());
                ps.setString(12, d.getCalculationVersion());
                if (d.getCalculatedAt() != null) ps.setObject(13, d.getCalculatedAt()); else ps.setNull(13, Types.TIMESTAMP_WITH_TIMEZONE);
                ps.setString(14, d.getMetricStatus());
                ps.setString(15, d.getCreatedBy());
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to insert REPORT_DETAILS batch: " + e.getMessage(), e);
        }
    }

    @Override
    public List<ReportDetail> findByReportId(long reportId) {
        String sql = "SELECT report_detail_id, record_type, report_id, calculation_id, report_source_id, source_category, " +
                     "metric_result_id, category_name, metric_code, metric_name, metric_value, unit_code, currency_code, " +
                     "calculation_version, calculated_at, metric_status, created_by, created_at " +
                     "FROM REPORT_DETAILS WHERE report_id = ? ORDER BY report_detail_id ASC";
        List<ReportDetail> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, reportId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ReportDetail d = new ReportDetail();
                    d.setReportDetailId(rs.getLong("report_detail_id"));
                    d.setRecordType(rs.getString("record_type"));
                    d.setReportId(rs.getLong("report_id"));
                    long calcId = rs.getLong("calculation_id");
                    d.setCalculationId(rs.wasNull() ? null : calcId);
                    long srcId = rs.getLong("report_source_id");
                    d.setReportSourceId(rs.wasNull() ? null : srcId);
                    d.setSourceCategory(rs.getString("source_category"));
                    long mrId = rs.getLong("metric_result_id");
                    d.setMetricResultId(rs.wasNull() ? null : mrId);
                    d.setCategoryName(rs.getString("category_name"));
                    d.setMetricCode(rs.getString("metric_code"));
                    d.setMetricName(rs.getString("metric_name"));
                    d.setMetricValue(rs.getBigDecimal("metric_value"));
                    d.setUnitCode(rs.getString("unit_code"));
                    d.setCurrencyCode(rs.getString("currency_code"));
                    d.setCalculationVersion(rs.getString("calculation_version"));
                    d.setCalculatedAt(rs.getObject("calculated_at", OffsetDateTime.class));
                    d.setMetricStatus(rs.getString("metric_status"));
                    d.setCreatedBy(rs.getString("created_by"));
                    d.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                    list.add(d);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load REPORT_DETAILS: " + e.getMessage(), e);
        }
    }
}
