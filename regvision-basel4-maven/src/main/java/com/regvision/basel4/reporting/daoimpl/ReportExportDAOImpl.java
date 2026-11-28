package com.regvision.basel4.reporting.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.reporting.dao.ReportExportDAO;
import com.regvision.basel4.reporting.entity.ReportExport;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

public class ReportExportDAOImpl implements ReportExportDAO {
    @Override
    public ReportExport create(Connection conn, ReportExport e) {
        String sql = "INSERT INTO REPORT_EXPORTS (" +
            "report_id, export_type, export_format, file_checksum, storage_key, file_size_bytes, " +
            "exported_by, export_status, file_name, created_by" +
            ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING export_id, exported_at, created_at";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, e.getReportId());
            ps.setString(2, e.getExportType());
            ps.setString(3, e.getExportFormat());
            ps.setString(4, e.getFileChecksum());
            ps.setString(5, e.getStorageKey());
            if (e.getFileSizeBytes() != null) ps.setLong(6, e.getFileSizeBytes()); else ps.setNull(6, Types.BIGINT);
            ps.setLong(7, e.getExportedBy());
            ps.setString(8, e.getExportStatus());
            ps.setString(9, e.getFileName());
            ps.setString(10, e.getCreatedBy());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    e.setExportId(rs.getLong("export_id"));
                    e.setExportedAt(rs.getObject("exported_at", OffsetDateTime.class));
                    e.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                }
            }
            return e;
        } catch (SQLException ex) {
            throw new DataAccessException("Failed to create REPORT_EXPORTS record: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<ReportExport> findByReportId(long reportId) {
        String sql = "SELECT re.export_id, re.report_id, re.export_type, re.export_format, re.file_checksum, " +
                     "re.storage_key, re.file_size_bytes, re.exported_by, re.exported_at, re.export_status, " +
                     "re.file_name, re.created_by, re.created_at, u.full_name AS exported_by_name " +
                     "FROM REPORT_EXPORTS re " +
                     "JOIN USERS u ON u.user_id = re.exported_by " +
                     "WHERE re.report_id = ? ORDER BY re.exported_at DESC";
        List<ReportExport> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, reportId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ReportExport e = new ReportExport();
                    e.setExportId(rs.getLong("export_id"));
                    e.setReportId(rs.getLong("report_id"));
                    e.setExportType(rs.getString("export_type"));
                    e.setExportFormat(rs.getString("export_format"));
                    e.setFileChecksum(rs.getString("file_checksum"));
                    e.setStorageKey(rs.getString("storage_key"));
                    long fz = rs.getLong("file_size_bytes");
                    e.setFileSizeBytes(rs.wasNull() ? null : fz);
                    e.setExportedBy(rs.getLong("exported_by"));
                    e.setExportedAt(rs.getObject("exported_at", OffsetDateTime.class));
                    e.setExportStatus(rs.getString("export_status"));
                    e.setFileName(rs.getString("file_name"));
                    e.setCreatedBy(rs.getString("created_by"));
                    e.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                    e.setExportedByName(rs.getString("exported_by_name"));
                    list.add(e);
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Failed to load REPORT_EXPORTS: " + ex.getMessage(), ex);
        }
    }
}
