package com.regvision.basel4.configmgmt.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.configmgmt.dao.BankDAO;
import com.regvision.basel4.configmgmt.entity.Bank;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class BankDAOImpl implements BankDAO {
    private static final String BASE_SELECT =
        "SELECT bank_id, bank_code, bank_name, status, created_at, created_by FROM BANKS ";

    @Override
    public List<Bank> findAllActive() {
        List<Bank> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE status = 'ACTIVE' ORDER BY bank_id ASC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load banks: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Bank> findById(long bankId) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE bank_id = ?")) {
            ps.setLong(1, bankId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load bank by id: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Bank> findByCode(String bankCode) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE bank_code = ?")) {
            ps.setString(1, bankCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load bank by code: " + e.getMessage(), e);
        }
    }

    private Bank mapRow(ResultSet rs) throws SQLException {
        Bank b = new Bank();
        b.setBankId(rs.getLong("bank_id"));
        b.setBankCode(rs.getString("bank_code"));
        b.setBankName(rs.getString("bank_name"));
        b.setStatus(rs.getString("status"));
        b.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        b.setCreatedBy(rs.getString("created_by"));
        return b;
    }
}
