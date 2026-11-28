package com.regvision.basel4.configmgmt.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.configmgmt.dao.CodeMasterDAO;
import com.regvision.basel4.configmgmt.entity.CodeMaster;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

public class CodeMasterDAOImpl implements CodeMasterDAO {
    private static final String BASE_SELECT =
        "SELECT code_master_id, code_master_type, code_master_code, code_master_value, status, " +
        "created_by, created_date, updated_by, updated_date FROM CODE_MASTER ";

    @Override
    public List<CodeMaster> findAllActive() {
        List<CodeMaster> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE status = 'ACTIVE' ORDER BY code_master_type, code_master_code");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load code master records: " + e.getMessage(), e);
        }
    }

    @Override
    public List<CodeMaster> findByType(String codeMasterType) {
        List<CodeMaster> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE code_master_type = ? AND status = 'ACTIVE' ORDER BY code_master_code")) {
            ps.setString(1, codeMasterType);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load code master by type: " + e.getMessage(), e);
        }
    }

    private CodeMaster mapRow(ResultSet rs) throws SQLException {
        CodeMaster c = new CodeMaster();
        c.setCodeMasterId(rs.getLong("code_master_id"));
        c.setCodeMasterType(rs.getString("code_master_type"));
        c.setCodeMasterCode(rs.getString("code_master_code"));
        c.setCodeMasterValue(rs.getString("code_master_value"));
        c.setStatus(rs.getString("status"));
        c.setCreatedBy(rs.getString("created_by"));
        c.setCreatedDate(rs.getObject("created_date", OffsetDateTime.class));
        c.setUpdatedBy(rs.getString("updated_by"));
        c.setUpdatedDate(rs.getObject("updated_date", OffsetDateTime.class));
        return c;
    }
}
