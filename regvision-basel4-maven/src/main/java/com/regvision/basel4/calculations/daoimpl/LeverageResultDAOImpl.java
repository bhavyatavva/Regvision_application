package com.regvision.basel4.calculations.daoimpl;

import com.regvision.basel4.calculations.dao.LeverageResultDAO;
import com.regvision.basel4.calculations.entity.LeverageResult;
import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Optional;

public class LeverageResultDAOImpl implements LeverageResultDAO {
    private static final String BASE_SELECT =
        "SELECT leverage_result_id, calculation_id, leverage_input_id, capital_result_id, " +
        "cet1_capital, additional_tier1_capital, tier1_capital, on_balance_sheet_exposure, " +
        "off_balance_sheet_exposure, derivative_exposure, sft_exposure, total_exposure_measure, " +
        "leverage_ratio, currency_code, created_at FROM LEVERAGE_RESULTS ";

    @Override
    public LeverageResult create(Connection conn, LeverageResult result) {
        String sql = "INSERT INTO LEVERAGE_RESULTS (" +
            "calculation_id, leverage_input_id, capital_result_id, cet1_capital, additional_tier1_capital, " +
            "tier1_capital, on_balance_sheet_exposure, off_balance_sheet_exposure, derivative_exposure, " +
            "sft_exposure, total_exposure_measure, leverage_ratio, currency_code" +
            ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING leverage_result_id, created_at";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, result.getCalculationId());
            ps.setLong(2, result.getLeverageInputId());
            ps.setLong(3, result.getCapitalResultId());
            ps.setBigDecimal(4, result.getCet1Capital());
            ps.setBigDecimal(5, result.getAdditionalTier1Capital());
            ps.setBigDecimal(6, result.getTier1Capital());
            ps.setBigDecimal(7, result.getOnBalanceSheetExposure());
            ps.setBigDecimal(8, result.getOffBalanceSheetExposure());
            ps.setBigDecimal(9, result.getDerivativeExposure());
            ps.setBigDecimal(10, result.getSftExposure());
            ps.setBigDecimal(11, result.getTotalExposureMeasure());
            ps.setBigDecimal(12, result.getLeverageRatio());
            ps.setString(13, result.getCurrencyCode());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    result.setLeverageResultId(rs.getLong("leverage_result_id"));
                    result.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to insert LEVERAGE_RESULTS: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<LeverageResult> findByCalculationId(long calculationId) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE calculation_id = ?")) {
            ps.setLong(1, calculationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find LEVERAGE_RESULTS: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<LeverageResult> findLatest() {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "ORDER BY leverage_result_id DESC LIMIT 1");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find latest LEVERAGE_RESULTS: " + e.getMessage(), e);
        }
    }

    private LeverageResult mapRow(ResultSet rs) throws SQLException {
        LeverageResult r = new LeverageResult();
        r.setLeverageResultId(rs.getLong("leverage_result_id"));
        r.setCalculationId(rs.getLong("calculation_id"));
        r.setLeverageInputId(rs.getLong("leverage_input_id"));
        r.setCapitalResultId(rs.getLong("capital_result_id"));
        r.setCet1Capital(rs.getBigDecimal("cet1_capital"));
        r.setAdditionalTier1Capital(rs.getBigDecimal("additional_tier1_capital"));
        r.setTier1Capital(rs.getBigDecimal("tier1_capital"));
        r.setOnBalanceSheetExposure(rs.getBigDecimal("on_balance_sheet_exposure"));
        r.setOffBalanceSheetExposure(rs.getBigDecimal("off_balance_sheet_exposure"));
        r.setDerivativeExposure(rs.getBigDecimal("derivative_exposure"));
        r.setSftExposure(rs.getBigDecimal("sft_exposure"));
        r.setTotalExposureMeasure(rs.getBigDecimal("total_exposure_measure"));
        r.setLeverageRatio(rs.getBigDecimal("leverage_ratio"));
        r.setCurrencyCode(rs.getString("currency_code"));
        r.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        return r;
    }
}
