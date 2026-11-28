package com.regvision.basel4.calculations.daoimpl;

import com.regvision.basel4.calculations.dao.CalculationResultDAO;
import com.regvision.basel4.calculations.entity.CalculationResult;
import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.BusinessRuleException;
import com.regvision.basel4.common.exception.DataAccessException;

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

public class CalculationResultDAOImpl implements CalculationResultDAO {
    private static final String BASE_SELECT =
        "SELECT calculation_id, readiness_id, report_id, rwa_result_id, parent_calculation_id, run_seq, " +
        "rerun_reason, calculation_type, methodology_version, engine_version, bank_name, reporting_period, " +
        "business_date, currency_code, execution_timestamp, status, executed_by, error_message, " +
        "execution_history::text AS execution_history, created_at, updated_at FROM CALCULATION_RESULTS ";

    @Override
    public CalculationResult create(Connection conn, CalculationResult calc) {
        String sql = "INSERT INTO CALCULATION_RESULTS (" +
            "readiness_id, report_id, rwa_result_id, parent_calculation_id, run_seq, rerun_reason, " +
            "calculation_type, methodology_version, engine_version, bank_name, reporting_period, " +
            "business_date, currency_code, execution_timestamp, status, executed_by, error_message, execution_history" +
            ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CAST(? AS jsonb)) " +
            "RETURNING calculation_id, execution_timestamp, created_at, updated_at";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, calc.getReadinessId());
            if (calc.getReportId() != null) ps.setLong(2, calc.getReportId()); else ps.setNull(2, Types.BIGINT);
            if (calc.getRwaResultId() != null) ps.setLong(3, calc.getRwaResultId()); else ps.setNull(3, Types.BIGINT);
            if (calc.getParentCalculationId() != null) ps.setLong(4, calc.getParentCalculationId()); else ps.setNull(4, Types.BIGINT);
            ps.setInt(5, calc.getRunSeq());
            ps.setString(6, calc.getRerunReason());
            ps.setString(7, calc.getCalculationType().name());
            ps.setString(8, calc.getMethodologyVersion());
            ps.setString(9, calc.getEngineVersion());
            ps.setString(10, calc.getBankName());
            ps.setString(11, calc.getReportingPeriod());
            ps.setDate(12, Date.valueOf(calc.getBusinessDate()));
            ps.setString(13, calc.getCurrencyCode());
            ps.setObject(14, calc.getExecutionTimestamp() != null ? calc.getExecutionTimestamp() : OffsetDateTime.now());
            ps.setString(15, calc.getStatus().name());
            if (calc.getExecutedBy() != null) ps.setLong(16, calc.getExecutedBy()); else ps.setNull(16, Types.BIGINT);
            ps.setString(17, calc.getErrorMessage());
            ps.setString(18, calc.getExecutionHistory() == null ? "[]" : calc.getExecutionHistory());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    calc.setCalculationId(rs.getLong("calculation_id"));
                    calc.setExecutionTimestamp(rs.getObject("execution_timestamp", OffsetDateTime.class));
                    calc.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                    calc.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
                }
            }
            return calc;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to insert CALCULATION_RESULTS: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<CalculationResult> findById(long calculationId) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE calculation_id = ?")) {
            ps.setLong(1, calculationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find CALCULATION_RESULTS by id: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<CalculationResult> findLatestByReadinessAndType(long readinessId, CalculationResult.CalculationType type) {
        String sql = BASE_SELECT + "WHERE readiness_id = ? AND calculation_type = ? ORDER BY run_seq DESC LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, readinessId);
            ps.setString(2, type.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find latest CALCULATION_RESULTS: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<CalculationResult> findLatestSuccessfulByType(CalculationResult.CalculationType type) {
        String sql = BASE_SELECT + "WHERE calculation_type = ? AND status IN ('COMPLETED', 'SUCCESS') ORDER BY calculation_id DESC LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, type.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find latest successful CALCULATION_RESULTS: " + e.getMessage(), e);
        }
    }

    @Override
    public int findMaxRunSeq(Connection conn, long readinessId, CalculationResult.CalculationType type) {
        String sql = "SELECT COALESCE(MAX(run_seq), 0) FROM CALCULATION_RESULTS WHERE readiness_id = ? AND calculation_type = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, readinessId);
            ps.setString(2, type.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to query max run_seq: " + e.getMessage(), e);
        }
    }

    @Override
    public List<CalculationResult> findAll(String bankName, String type, String period, String status, String search) {
        StringBuilder sb = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (bankName != null && !bankName.trim().isEmpty() && !"All Banks".equalsIgnoreCase(bankName.trim())) {
            sb.append("AND LOWER(bank_name) = LOWER(?) ");
            params.add(bankName.trim());
        }
        if (type != null && !type.trim().isEmpty() && !"All Types".equalsIgnoreCase(type.trim())) {
            sb.append("AND UPPER(calculation_type) = UPPER(?) ");
            params.add(type.trim());
        }
        if (period != null && !period.trim().isEmpty() && !"All Periods".equalsIgnoreCase(period.trim())) {
            sb.append("AND LOWER(reporting_period) = LOWER(?) ");
            params.add(period.trim());
        }
        if (status != null && !status.trim().isEmpty() && !"All Statuses".equalsIgnoreCase(status.trim())) {
            sb.append("AND UPPER(status) = UPPER(?) ");
            params.add(status.trim());
        }
        if (search != null && !search.trim().isEmpty()) {
            sb.append("AND (CAST(calculation_id AS TEXT) ILIKE ? OR bank_name ILIKE ? OR calculation_type ILIKE ? OR reporting_period ILIKE ?) ");
            String pattern = "%" + search.trim() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        sb.append("ORDER BY calculation_id DESC");

        List<CalculationResult> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sb.toString())) {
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
            throw new DataAccessException("Failed to list CALCULATION_RESULTS: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean updateRwaResultId(Connection conn, long calculationId, long rwaResultId) {
        String sql = "UPDATE CALCULATION_RESULTS SET rwa_result_id = ?, updated_at = CURRENT_TIMESTAMP WHERE calculation_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, rwaResultId);
            ps.setLong(2, calculationId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update rwa_result_id on CALCULATION_RESULTS: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean deleteById(Connection conn, long calculationId) {
        String sql = "DELETE FROM CALCULATION_RESULTS WHERE calculation_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, calculationId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            if ("23503".equals(e.getSQLState())) {
                throw new BusinessRuleException("Calculation #" + calculationId + " is referenced by downstream reconciliation, capital/leverage runs, or reports and cannot be deleted.");
            }
            throw new DataAccessException("Failed to delete CALCULATION_RESULTS: " + e.getMessage(), e);
        }
    }

    private CalculationResult mapRow(ResultSet rs) throws SQLException {
        CalculationResult c = new CalculationResult();
        c.setCalculationId(rs.getLong("calculation_id"));
        c.setReadinessId(rs.getLong("readiness_id"));
        long repId = rs.getLong("report_id");
        c.setReportId(rs.wasNull() ? null : repId);
        long rwaResId = rs.getLong("rwa_result_id");
        c.setRwaResultId(rs.wasNull() ? null : rwaResId);
        long parentId = rs.getLong("parent_calculation_id");
        c.setParentCalculationId(rs.wasNull() ? null : parentId);
        c.setRunSeq(rs.getInt("run_seq"));
        c.setRerunReason(rs.getString("rerun_reason"));
        c.setCalculationType(CalculationResult.CalculationType.valueOf(rs.getString("calculation_type")));
        c.setMethodologyVersion(rs.getString("methodology_version"));
        c.setEngineVersion(rs.getString("engine_version"));
        c.setBankName(rs.getString("bank_name"));
        c.setReportingPeriod(rs.getString("reporting_period"));
        Date bd = rs.getDate("business_date");
        c.setBusinessDate(bd == null ? null : bd.toLocalDate());
        c.setCurrencyCode(rs.getString("currency_code"));
        c.setExecutionTimestamp(rs.getObject("execution_timestamp", OffsetDateTime.class));
        c.setStatus(CalculationResult.Status.valueOf(rs.getString("status")));
        long execBy = rs.getLong("executed_by");
        c.setExecutedBy(rs.wasNull() ? null : execBy);
        c.setErrorMessage(rs.getString("error_message"));
        c.setExecutionHistory(rs.getString("execution_history"));
        c.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        c.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        return c;
    }
}
