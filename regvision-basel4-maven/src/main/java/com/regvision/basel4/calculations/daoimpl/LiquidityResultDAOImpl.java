package com.regvision.basel4.calculations.daoimpl;

import com.regvision.basel4.calculations.dao.LiquidityResultDAO;
import com.regvision.basel4.calculations.entity.LiquidityResult;
import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Optional;

public class LiquidityResultDAOImpl implements LiquidityResultDAO {
    private static final String BASE_SELECT =
        "SELECT liquidity_result_id, calculation_id, liquidity_input_id, hqla, total_cash_outflows, " +
        "total_cash_inflows, net_cash_outflows, available_stable_funding, required_stable_funding, " +
        "lcr_ratio, nsfr_ratio, currency_code, created_at FROM LIQUIDITY_RESULTS ";

    @Override
    public LiquidityResult create(Connection conn, LiquidityResult result) {
        String sql = "INSERT INTO LIQUIDITY_RESULTS (" +
            "calculation_id, liquidity_input_id, hqla, total_cash_outflows, total_cash_inflows, " +
            "net_cash_outflows, available_stable_funding, required_stable_funding, lcr_ratio, nsfr_ratio, currency_code" +
            ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING liquidity_result_id, created_at";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, result.getCalculationId());
            ps.setLong(2, result.getLiquidityInputId());
            ps.setBigDecimal(3, result.getHqla());
            ps.setBigDecimal(4, result.getTotalCashOutflows());
            ps.setBigDecimal(5, result.getTotalCashInflows());
            ps.setBigDecimal(6, result.getNetCashOutflows());
            ps.setBigDecimal(7, result.getAvailableStableFunding());
            ps.setBigDecimal(8, result.getRequiredStableFunding());
            ps.setBigDecimal(9, result.getLcrRatio());
            ps.setBigDecimal(10, result.getNsfrRatio());
            ps.setString(11, result.getCurrencyCode());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    result.setLiquidityResultId(rs.getLong("liquidity_result_id"));
                    result.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to insert LIQUIDITY_RESULTS: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<LiquidityResult> findByCalculationId(long calculationId) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE calculation_id = ?")) {
            ps.setLong(1, calculationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find LIQUIDITY_RESULTS: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<LiquidityResult> findLatest() {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "ORDER BY liquidity_result_id DESC LIMIT 1");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find latest LIQUIDITY_RESULTS: " + e.getMessage(), e);
        }
    }

    private LiquidityResult mapRow(ResultSet rs) throws SQLException {
        LiquidityResult r = new LiquidityResult();
        r.setLiquidityResultId(rs.getLong("liquidity_result_id"));
        r.setCalculationId(rs.getLong("calculation_id"));
        r.setLiquidityInputId(rs.getLong("liquidity_input_id"));
        r.setHqla(rs.getBigDecimal("hqla"));
        r.setTotalCashOutflows(rs.getBigDecimal("total_cash_outflows"));
        r.setTotalCashInflows(rs.getBigDecimal("total_cash_inflows"));
        r.setNetCashOutflows(rs.getBigDecimal("net_cash_outflows"));
        r.setAvailableStableFunding(rs.getBigDecimal("available_stable_funding"));
        r.setRequiredStableFunding(rs.getBigDecimal("required_stable_funding"));
        r.setLcrRatio(rs.getBigDecimal("lcr_ratio"));
        r.setNsfrRatio(rs.getBigDecimal("nsfr_ratio"));
        r.setCurrencyCode(rs.getString("currency_code"));
        r.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        return r;
    }
}
