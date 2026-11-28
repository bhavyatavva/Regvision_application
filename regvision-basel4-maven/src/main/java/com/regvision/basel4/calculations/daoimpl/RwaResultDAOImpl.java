package com.regvision.basel4.calculations.daoimpl;

import com.regvision.basel4.calculations.dao.RwaResultDAO;
import com.regvision.basel4.calculations.entity.RwaExposureDetail;
import com.regvision.basel4.calculations.entity.RwaResult;
import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class RwaResultDAOImpl implements RwaResultDAO {
    private static final String BASE_SELECT =
        "SELECT rwa_result_id, calculation_id, credit_risk_rwa, market_risk_rwa, operational_risk_rwa, " +
        "total_rwa, currency_code, created_at FROM RWA_RESULTS ";

    @Override
    public RwaResult create(Connection conn, RwaResult result) {
        String sql = "INSERT INTO RWA_RESULTS (calculation_id, credit_risk_rwa, market_risk_rwa, operational_risk_rwa, total_rwa, currency_code) " +
            "VALUES (?, ?, ?, ?, ?, ?) RETURNING rwa_result_id, created_at";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, result.getCalculationId());
            ps.setBigDecimal(2, result.getCreditRiskRwa());
            ps.setBigDecimal(3, result.getMarketRiskRwa());
            ps.setBigDecimal(4, result.getOperationalRiskRwa());
            ps.setBigDecimal(5, result.getTotalRwa());
            ps.setString(6, result.getCurrencyCode());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    result.setRwaResultId(rs.getLong("rwa_result_id"));
                    result.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to insert RWA_RESULTS: " + e.getMessage(), e);
        }
    }

    @Override
    public void insertDetails(Connection conn, List<RwaExposureDetail> details) {
        if (details == null || details.isEmpty()) return;
        String sql = "INSERT INTO RWA_EXPOSURE_DETAILS (" +
            "rwa_result_id, rwa_input_id, exposure_id, risk_category, exposure_type, " +
            "exposure_amount, risk_weight, calculated_rwa, currency_code" +
            ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING rwa_detail_id, created_at";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (RwaExposureDetail d : details) {
                ps.setLong(1, d.getRwaResultId());
                ps.setLong(2, d.getRwaInputId());
                ps.setLong(3, d.getExposureId());
                ps.setString(4, d.getRiskCategory());
                ps.setString(5, d.getExposureType());
                ps.setBigDecimal(6, d.getExposureAmount());
                ps.setBigDecimal(7, d.getRiskWeight());
                ps.setBigDecimal(8, d.getCalculatedRwa());
                ps.setString(9, d.getCurrencyCode());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        d.setRwaDetailId(rs.getLong("rwa_detail_id"));
                        d.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                    }
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to insert RWA_EXPOSURE_DETAILS: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<RwaResult> findByCalculationId(long calculationId) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE calculation_id = ?")) {
            ps.setLong(1, calculationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find RWA_RESULTS: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<RwaResult> findLatest() {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "ORDER BY rwa_result_id DESC LIMIT 1");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find latest RWA_RESULTS: " + e.getMessage(), e);
        }
    }

    @Override
    public List<RwaExposureDetail> findDetailsByRwaResultId(long rwaResultId) {
        String sql = "SELECT rwa_detail_id, rwa_result_id, rwa_input_id, exposure_id, risk_category, " +
            "exposure_type, exposure_amount, risk_weight, calculated_rwa, currency_code, created_at " +
            "FROM RWA_EXPOSURE_DETAILS WHERE rwa_result_id = ? ORDER BY rwa_detail_id ASC";
        List<RwaExposureDetail> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, rwaResultId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    RwaExposureDetail d = new RwaExposureDetail();
                    d.setRwaDetailId(rs.getLong("rwa_detail_id"));
                    d.setRwaResultId(rs.getLong("rwa_result_id"));
                    d.setRwaInputId(rs.getLong("rwa_input_id"));
                    d.setExposureId(rs.getLong("exposure_id"));
                    d.setRiskCategory(rs.getString("risk_category"));
                    d.setExposureType(rs.getString("exposure_type"));
                    d.setExposureAmount(rs.getBigDecimal("exposure_amount"));
                    d.setRiskWeight(rs.getBigDecimal("risk_weight"));
                    d.setCalculatedRwa(rs.getBigDecimal("calculated_rwa"));
                    d.setCurrencyCode(rs.getString("currency_code"));
                    d.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                    list.add(d);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load RWA_EXPOSURE_DETAILS: " + e.getMessage(), e);
        }
    }

    private RwaResult mapRow(ResultSet rs) throws SQLException {
        RwaResult r = new RwaResult();
        r.setRwaResultId(rs.getLong("rwa_result_id"));
        r.setCalculationId(rs.getLong("calculation_id"));
        r.setCreditRiskRwa(rs.getBigDecimal("credit_risk_rwa"));
        r.setMarketRiskRwa(rs.getBigDecimal("market_risk_rwa"));
        r.setOperationalRiskRwa(rs.getBigDecimal("operational_risk_rwa"));
        r.setTotalRwa(rs.getBigDecimal("total_rwa"));
        r.setCurrencyCode(rs.getString("currency_code"));
        r.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        return r;
    }
}
