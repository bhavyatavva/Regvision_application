package com.regvision.basel4.calculations.daoimpl;

import com.regvision.basel4.calculations.dao.CapitalResultDAO;
import com.regvision.basel4.calculations.entity.CapitalResult;
import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.Optional;

public class CapitalResultDAOImpl implements CapitalResultDAO {
    private static final String BASE_SELECT =
        "SELECT capital_result_id, calculation_id, capital_input_id, rwa_result_id, rwa_calculation_id, " +
        "cet1_capital, additional_tier1_capital, tier1_capital, tier2_capital, total_capital, total_rwa, " +
        "cet1_ratio, tier1_ratio, capital_adequacy_ratio, currency_code, created_at FROM CAPITAL_RESULTS ";

    @Override
    public CapitalResult create(Connection conn, CapitalResult result) {
        String sql = "INSERT INTO CAPITAL_RESULTS (" +
            "calculation_id, capital_input_id, rwa_result_id, rwa_calculation_id, cet1_capital, " +
            "additional_tier1_capital, tier1_capital, tier2_capital, total_capital, total_rwa, " +
            "cet1_ratio, tier1_ratio, capital_adequacy_ratio, currency_code" +
            ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING capital_result_id, created_at";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, result.getCalculationId());
            ps.setLong(2, result.getCapitalInputId());
            ps.setLong(3, result.getRwaResultId());
            if (result.getRwaCalculationId() != null) ps.setLong(4, result.getRwaCalculationId()); else ps.setNull(4, Types.BIGINT);
            ps.setBigDecimal(5, result.getCet1Capital());
            ps.setBigDecimal(6, result.getAdditionalTier1Capital());
            ps.setBigDecimal(7, result.getTier1Capital());
            ps.setBigDecimal(8, result.getTier2Capital());
            ps.setBigDecimal(9, result.getTotalCapital());
            ps.setBigDecimal(10, result.getTotalRwa());
            ps.setBigDecimal(11, result.getCet1Ratio());
            ps.setBigDecimal(12, result.getTier1Ratio());
            ps.setBigDecimal(13, result.getCapitalAdequacyRatio());
            ps.setString(14, result.getCurrencyCode());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    result.setCapitalResultId(rs.getLong("capital_result_id"));
                    result.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to insert CAPITAL_RESULTS: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<CapitalResult> findByCalculationId(long calculationId) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE calculation_id = ?")) {
            ps.setLong(1, calculationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find CAPITAL_RESULTS: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<CapitalResult> findLatest() {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "ORDER BY capital_result_id DESC LIMIT 1");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find latest CAPITAL_RESULTS: " + e.getMessage(), e);
        }
    }

    private CapitalResult mapRow(ResultSet rs) throws SQLException {
        CapitalResult r = new CapitalResult();
        r.setCapitalResultId(rs.getLong("capital_result_id"));
        r.setCalculationId(rs.getLong("calculation_id"));
        r.setCapitalInputId(rs.getLong("capital_input_id"));
        r.setRwaResultId(rs.getLong("rwa_result_id"));
        long rwaCalcId = rs.getLong("rwa_calculation_id");
        r.setRwaCalculationId(rs.wasNull() ? null : rwaCalcId);
        r.setCet1Capital(rs.getBigDecimal("cet1_capital"));
        r.setAdditionalTier1Capital(rs.getBigDecimal("additional_tier1_capital"));
        r.setTier1Capital(rs.getBigDecimal("tier1_capital"));
        r.setTier2Capital(rs.getBigDecimal("tier2_capital"));
        r.setTotalCapital(rs.getBigDecimal("total_capital"));
        r.setTotalRwa(rs.getBigDecimal("total_rwa"));
        r.setCet1Ratio(rs.getBigDecimal("cet1_ratio"));
        r.setTier1Ratio(rs.getBigDecimal("tier1_ratio"));
        r.setCapitalAdequacyRatio(rs.getBigDecimal("capital_adequacy_ratio"));
        r.setCurrencyCode(rs.getString("currency_code"));
        r.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        return r;
    }
}
