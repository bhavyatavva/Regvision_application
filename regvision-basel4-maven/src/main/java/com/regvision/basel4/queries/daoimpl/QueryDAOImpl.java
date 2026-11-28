package com.regvision.basel4.queries.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.queries.dao.QueryDAO;
import com.regvision.basel4.queries.entity.RegulatoryQuery;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class QueryDAOImpl implements QueryDAO {
    private static final String BASE_SELECT =
        "SELECT q.query_id, q.query_code, q.report_request_id, q.report_id, q.raised_by_user_id, " +
        "q.assigned_to_user_id, q.priority, q.query_description, q.status, q.raised_date, q.due_at, " +
        "q.closed_at, q.resolution_summary, q.created_at, q.updated_at, q.created_by, q.updated_by, " +
        "r.report_code, r.report_name, ru.full_name AS raised_by_name, au.full_name AS assigned_to_name, " +
        "rl.role_name AS assigned_to_role " +
        "FROM QUERIES q " +
        "JOIN REPORTS r ON r.report_id = q.report_id " +
        "JOIN USERS ru ON ru.user_id = q.raised_by_user_id " +
        "JOIN USERS au ON au.user_id = q.assigned_to_user_id " +
        "JOIN ROLES rl ON rl.role_id = au.role_id ";

    @Override
    public RegulatoryQuery create(Connection conn, RegulatoryQuery q) {
        String sql = "INSERT INTO QUERIES (" +
            "query_code, report_request_id, report_id, raised_by_user_id, assigned_to_user_id, " +
            "priority, query_description, status, raised_date, due_at, closed_at, resolution_summary, created_by" +
            ") VALUES (?, ?, ?, ?, ?, ?, ?, 'OPEN', ?, ?, NULL, NULL, ?) " +
            "RETURNING query_id, created_at, updated_at";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, q.getQueryCode());
            ps.setLong(2, q.getReportRequestId());
            ps.setLong(3, q.getReportId());
            ps.setLong(4, q.getRaisedByUserId());
            ps.setLong(5, q.getAssignedToUserId());
            ps.setString(6, q.getPriority());
            ps.setString(7, q.getQueryDescription());
            ps.setDate(8, Date.valueOf(q.getRaisedDate() == null ? LocalDate.now() : q.getRaisedDate()));
            if (q.getDueAt() != null) ps.setObject(9, q.getDueAt()); else ps.setNull(9, Types.TIMESTAMP_WITH_TIMEZONE);
            ps.setString(10, q.getCreatedBy());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    q.setQueryId(rs.getLong("query_id"));
                    q.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                    q.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
                }
            }
            return q;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create QUERIES record: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<RegulatoryQuery> findById(long queryId) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE q.query_id = ?")) {
            ps.setLong(1, queryId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find QUERIES by id: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<RegulatoryQuery> findByCode(String queryCode) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE q.query_code = ?")) {
            ps.setString(1, queryCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find QUERIES by code: " + e.getMessage(), e);
        }
    }

    @Override
    public List<RegulatoryQuery> findAll(String status, String priority, String search) {
        StringBuilder sb = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (status != null && !status.trim().isEmpty() && !"ALL".equalsIgnoreCase(status.trim())) {
            sb.append("AND UPPER(q.status) = UPPER(?) ");
            params.add(status.trim().replace(' ', '_'));
        }
        if (priority != null && !priority.trim().isEmpty() && !"ALL".equalsIgnoreCase(priority.trim())) {
            sb.append("AND UPPER(q.priority) = UPPER(?) ");
            params.add(priority.trim());
        }
        if (search != null && !search.trim().isEmpty()) {
            sb.append("AND (q.query_code ILIKE ? OR r.report_name ILIKE ? OR r.report_code ILIKE ? OR ru.full_name ILIKE ? OR au.full_name ILIKE ? OR q.query_description ILIKE ?) ");
            String p = "%" + search.trim() + "%";
            for (int i = 0; i < 6; i++) params.add(p);
        }
        sb.append("ORDER BY q.query_id DESC");

        List<RegulatoryQuery> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sb.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list QUERIES: " + e.getMessage(), e);
        }
    }

    @Override
    public String generateNextQueryCode() {
        int year = LocalDate.now().getYear();
        String prefix = "QRY-" + year + "-";
        String sql = "SELECT COUNT(*) + 1, COALESCE(MAX(query_id), 0) + 1 FROM QUERIES";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            long seq = 1;
            if (rs.next()) seq = Math.max(rs.getLong(1), rs.getLong(2));
            return prefix + String.format("%03d", seq);
        } catch (SQLException e) {
            return prefix + String.format("%03d", System.currentTimeMillis() % 1000);
        }
    }

    @Override
    public boolean updateStatus(Connection conn, long queryId, String status, String resolutionSummary, Long updatedBy, boolean closeTimestamp) {
        String sql = "UPDATE QUERIES SET status = ?, " +
                     "resolution_summary = COALESCE(?, resolution_summary), " +
                     "closed_at = " + (closeTimestamp ? "GREATEST(CURRENT_TIMESTAMP, CAST(raised_date AS TIMESTAMPTZ))" : "NULL") + ", " +
                     "updated_by = ?, updated_at = CURRENT_TIMESTAMP WHERE query_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, resolutionSummary);
            if (updatedBy != null) ps.setLong(3, updatedBy); else ps.setNull(3, Types.BIGINT);
            ps.setLong(4, queryId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update QUERIES status: " + e.getMessage(), e);
        }
    }

    private RegulatoryQuery mapRow(ResultSet rs) throws SQLException {
        RegulatoryQuery q = new RegulatoryQuery();
        q.setQueryId(rs.getLong("query_id"));
        q.setQueryCode(rs.getString("query_code"));
        q.setReportRequestId(rs.getLong("report_request_id"));
        q.setReportId(rs.getLong("report_id"));
        q.setRaisedByUserId(rs.getLong("raised_by_user_id"));
        q.setAssignedToUserId(rs.getLong("assigned_to_user_id"));
        q.setPriority(rs.getString("priority"));
        q.setQueryDescription(rs.getString("query_description"));
        q.setStatus(rs.getString("status"));
        Date rd = rs.getDate("raised_date");
        q.setRaisedDate(rd == null ? null : rd.toLocalDate());
        q.setDueAt(rs.getObject("due_at", OffsetDateTime.class));
        q.setClosedAt(rs.getObject("closed_at", OffsetDateTime.class));
        q.setResolutionSummary(rs.getString("resolution_summary"));
        q.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        q.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        q.setCreatedBy(rs.getString("created_by"));
        long ub = rs.getLong("updated_by");
        q.setUpdatedBy(rs.wasNull() ? null : ub);
        q.setReportCode(rs.getString("report_code"));
        q.setReportName(rs.getString("report_name"));
        q.setRaisedByName(rs.getString("raised_by_name"));
        q.setAssignedToName(rs.getString("assigned_to_name"));
        q.setAssignedToRole(rs.getString("assigned_to_role"));
        return q;
    }
}
