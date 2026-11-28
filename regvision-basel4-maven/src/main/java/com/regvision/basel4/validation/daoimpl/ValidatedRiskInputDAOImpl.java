package com.regvision.basel4.validation.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.validation.dao.ValidatedRiskInputDAO;
import com.regvision.basel4.validation.entity.ValidatedRiskInput;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

public class ValidatedRiskInputDAOImpl implements ValidatedRiskInputDAO {
    private static final String BASE_SELECT =
        "SELECT risk_input_id, risk_domain, readiness_id, ingestion_id, readiness_status, validation_run_id, " +
        "exposure_id, risk_category, exposure_type, exposure_class, exposure_amount, credit_rating, " +
        "counterparty_type, collateral_amount, risk_weight, hqla, total_cash_outflows, total_cash_inflows, " +
        "available_stable_funding, required_stable_funding, cet1_capital, additional_tier1_capital, tier2_capital, " +
        "on_balance_sheet_exposure, off_balance_sheet_exposure, derivative_exposure, sft_exposure, " +
        "currency_code, business_date, created_at FROM VALIDATED_RISK_INPUTS ";

    @Override
    public ValidatedRiskInput upsert(Connection conn, ValidatedRiskInput input) {
        String sql = "INSERT INTO VALIDATED_RISK_INPUTS (" +
            "risk_domain, readiness_id, ingestion_id, readiness_status, validation_run_id, " +
            "exposure_id, risk_category, exposure_type, exposure_class, exposure_amount, credit_rating, " +
            "counterparty_type, collateral_amount, risk_weight, hqla, total_cash_outflows, total_cash_inflows, " +
            "available_stable_funding, required_stable_funding, cet1_capital, additional_tier1_capital, tier2_capital, " +
            "on_balance_sheet_exposure, off_balance_sheet_exposure, derivative_exposure, sft_exposure, " +
            "currency_code, business_date) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) " +
            "ON CONFLICT (risk_domain, ingestion_id, validation_run_id) DO UPDATE SET " +
            "readiness_id = EXCLUDED.readiness_id, readiness_status = EXCLUDED.readiness_status, " +
            "exposure_amount = EXCLUDED.exposure_amount, risk_weight = EXCLUDED.risk_weight, " +
            "hqla = EXCLUDED.hqla, total_cash_outflows = EXCLUDED.total_cash_outflows, " +
            "total_cash_inflows = EXCLUDED.total_cash_inflows, available_stable_funding = EXCLUDED.available_stable_funding, " +
            "required_stable_funding = EXCLUDED.required_stable_funding, cet1_capital = EXCLUDED.cet1_capital, " +
            "additional_tier1_capital = EXCLUDED.additional_tier1_capital, tier2_capital = EXCLUDED.tier2_capital, " +
            "on_balance_sheet_exposure = EXCLUDED.on_balance_sheet_exposure, " +
            "off_balance_sheet_exposure = EXCLUDED.off_balance_sheet_exposure, " +
            "derivative_exposure = EXCLUDED.derivative_exposure, sft_exposure = EXCLUDED.sft_exposure " +
            "RETURNING risk_input_id, created_at";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, input.getRiskDomain().name());
            ps.setLong(2, input.getReadinessId());
            ps.setLong(3, input.getIngestionId());
            ps.setString(4, input.getReadinessStatus());
            ps.setLong(5, input.getValidationRunId());
            if (input.getExposureId() != null) ps.setLong(6, input.getExposureId()); else ps.setNull(6, Types.BIGINT);
            ps.setString(7, input.getRiskCategory());
            ps.setString(8, input.getExposureType());
            ps.setString(9, input.getExposureClass());
            ps.setBigDecimal(10, input.getExposureAmount());
            ps.setString(11, input.getCreditRating());
            ps.setString(12, input.getCounterpartyType());
            ps.setBigDecimal(13, input.getCollateralAmount());
            ps.setBigDecimal(14, input.getRiskWeight());
            ps.setBigDecimal(15, input.getHqla());
            ps.setBigDecimal(16, input.getTotalCashOutflows());
            ps.setBigDecimal(17, input.getTotalCashInflows());
            ps.setBigDecimal(18, input.getAvailableStableFunding());
            ps.setBigDecimal(19, input.getRequiredStableFunding());
            ps.setBigDecimal(20, input.getCet1Capital());
            ps.setBigDecimal(21, input.getAdditionalTier1Capital());
            ps.setBigDecimal(22, input.getTier2Capital());
            ps.setBigDecimal(23, input.getOnBalanceSheetExposure());
            ps.setBigDecimal(24, input.getOffBalanceSheetExposure());
            ps.setBigDecimal(25, input.getDerivativeExposure());
            ps.setBigDecimal(26, input.getSftExposure());
            ps.setString(27, input.getCurrencyCode());
            ps.setObject(28, input.getBusinessDate());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    input.setRiskInputId(rs.getLong("risk_input_id"));
                    input.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                }
            }
            return input;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to upsert VALIDATED_RISK_INPUTS: " + e.getMessage(), e);
        }
    }

    @Override
    public List<ValidatedRiskInput> findByReadinessId(long readinessId) {
        List<ValidatedRiskInput> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE readiness_id = ? ORDER BY risk_input_id ASC")) {
            ps.setLong(1, readinessId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load validated risk inputs by readiness: " + e.getMessage(), e);
        }
    }

    @Override
    public List<ValidatedRiskInput> findByDomain(ValidatedRiskInput.RiskDomain domain) {
        List<ValidatedRiskInput> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE risk_domain = ? ORDER BY risk_input_id DESC")) {
            ps.setString(1, domain.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load validated risk inputs by domain: " + e.getMessage(), e);
        }
    }

    private ValidatedRiskInput mapRow(ResultSet rs) throws SQLException {
        ValidatedRiskInput v = new ValidatedRiskInput();
        v.setRiskInputId(rs.getLong("risk_input_id"));
        v.setRiskDomain(ValidatedRiskInput.RiskDomain.valueOf(rs.getString("risk_domain")));
        v.setReadinessId(rs.getLong("readiness_id"));
        v.setIngestionId(rs.getLong("ingestion_id"));
        v.setReadinessStatus(rs.getString("readiness_status"));
        v.setValidationRunId(rs.getLong("validation_run_id"));
        long expId = rs.getLong("exposure_id");
        v.setExposureId(rs.wasNull() ? null : expId);
        v.setRiskCategory(rs.getString("risk_category"));
        v.setExposureType(rs.getString("exposure_type"));
        v.setExposureClass(rs.getString("exposure_class"));
        v.setExposureAmount(rs.getBigDecimal("exposure_amount"));
        v.setCreditRating(rs.getString("credit_rating"));
        v.setCounterpartyType(rs.getString("counterparty_type"));
        v.setCollateralAmount(rs.getBigDecimal("collateral_amount"));
        v.setRiskWeight(rs.getBigDecimal("risk_weight"));
        v.setHqla(rs.getBigDecimal("hqla"));
        v.setTotalCashOutflows(rs.getBigDecimal("total_cash_outflows"));
        v.setTotalCashInflows(rs.getBigDecimal("total_cash_inflows"));
        v.setAvailableStableFunding(rs.getBigDecimal("available_stable_funding"));
        v.setRequiredStableFunding(rs.getBigDecimal("required_stable_funding"));
        v.setCet1Capital(rs.getBigDecimal("cet1_capital"));
        v.setAdditionalTier1Capital(rs.getBigDecimal("additional_tier1_capital"));
        v.setTier2Capital(rs.getBigDecimal("tier2_capital"));
        v.setOnBalanceSheetExposure(rs.getBigDecimal("on_balance_sheet_exposure"));
        v.setOffBalanceSheetExposure(rs.getBigDecimal("off_balance_sheet_exposure"));
        v.setDerivativeExposure(rs.getBigDecimal("derivative_exposure"));
        v.setSftExposure(rs.getBigDecimal("sft_exposure"));
        v.setCurrencyCode(rs.getString("currency_code"));
        Date bDate = rs.getDate("business_date");
        v.setBusinessDate(bDate == null ? null : bDate.toLocalDate());
        v.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        return v;
    }
}
