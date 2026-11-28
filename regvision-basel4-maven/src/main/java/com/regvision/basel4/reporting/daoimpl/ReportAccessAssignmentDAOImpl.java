package com.regvision.basel4.reporting.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.reporting.dao.ReportAccessAssignmentDAO;
import com.regvision.basel4.reporting.entity.ReportAccessAssignment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

public class ReportAccessAssignmentDAOImpl implements ReportAccessAssignmentDAO {
    @Override
    public ReportAccessAssignment upsert(Connection conn, ReportAccessAssignment a) {
        String sql = "INSERT INTO REPORT_ACCESS_ASSIGNMENTS (" +
            "report_id, access_scope, precedence_rank, permission_type, assigned_user_id, assignment_status, assigned_by" +
            ") VALUES (?, 'USER', ?, ?, ?, ?, ?) " +
            "ON CONFLICT (report_id, assigned_user_id, permission_type) DO UPDATE SET " +
            "assignment_status = EXCLUDED.assignment_status, " +
            "assigned_by = EXCLUDED.assigned_by, " +
            "assigned_at = CURRENT_TIMESTAMP " +
            "RETURNING assignment_id, assigned_at";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, a.getReportId());
            ps.setInt(2, Math.max(1, a.getPrecedenceRank()));
            ps.setString(3, a.getPermissionType() == null ? "VIEW" : a.getPermissionType());
            ps.setLong(4, a.getAssignedUserId());
            ps.setString(5, a.getAssignmentStatus() == null ? "ACTIVE" : a.getAssignmentStatus());
            ps.setLong(6, a.getAssignedBy());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    a.setAssignmentId(rs.getLong("assignment_id"));
                    a.setAssignedAt(rs.getObject("assigned_at", OffsetDateTime.class));
                }
            }
            return a;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to upsert REPORT_ACCESS_ASSIGNMENTS: " + e.getMessage(), e);
        }
    }

    @Override
    public List<ReportAccessAssignment> findByReportId(long reportId) {
        String sql = "SELECT raa.assignment_id, raa.report_id, raa.access_scope, raa.precedence_rank, " +
                     "raa.permission_type, raa.assigned_user_id, raa.assignment_status, raa.assigned_by, raa.assigned_at, " +
                     "au.full_name AS assigned_user_name, au.employee_code AS assigned_employee_code, ab.full_name AS assigned_by_name " +
                     "FROM REPORT_ACCESS_ASSIGNMENTS raa " +
                     "JOIN USERS au ON au.user_id = raa.assigned_user_id " +
                     "JOIN USERS ab ON ab.user_id = raa.assigned_by " +
                     "WHERE raa.report_id = ? ORDER BY raa.precedence_rank ASC, raa.assignment_id DESC";
        List<ReportAccessAssignment> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, reportId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ReportAccessAssignment a = new ReportAccessAssignment();
                    a.setAssignmentId(rs.getLong("assignment_id"));
                    a.setReportId(rs.getLong("report_id"));
                    a.setAccessScope(rs.getString("access_scope"));
                    a.setPrecedenceRank(rs.getInt("precedence_rank"));
                    a.setPermissionType(rs.getString("permission_type"));
                    a.setAssignedUserId(rs.getLong("assigned_user_id"));
                    a.setAssignmentStatus(rs.getString("assignment_status"));
                    a.setAssignedBy(rs.getLong("assigned_by"));
                    a.setAssignedAt(rs.getObject("assigned_at", OffsetDateTime.class));
                    a.setAssignedUserName(rs.getString("assigned_user_name"));
                    a.setAssignedEmployeeCode(rs.getString("assigned_employee_code"));
                    a.setAssignedByName(rs.getString("assigned_by_name"));
                    list.add(a);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load REPORT_ACCESS_ASSIGNMENTS: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean hasActiveAccess(long reportId, long userId) {
        String sql = "SELECT COUNT(*) FROM REPORT_ACCESS_ASSIGNMENTS " +
                     "WHERE report_id = ? AND assigned_user_id = ? AND assignment_status = 'ACTIVE'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, reportId);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to check REPORT_ACCESS_ASSIGNMENTS: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean updateStatus(Connection conn, long assignmentId, String status) {
        String sql = "UPDATE REPORT_ACCESS_ASSIGNMENTS SET assignment_status = ? WHERE assignment_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setLong(2, assignmentId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update REPORT_ACCESS_ASSIGNMENTS status: " + e.getMessage(), e);
        }
    }
}
