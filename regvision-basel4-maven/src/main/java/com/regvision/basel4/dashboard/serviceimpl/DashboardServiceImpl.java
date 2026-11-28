package com.regvision.basel4.dashboard.serviceimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.dashboard.service.DashboardService;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DashboardServiceImpl implements DashboardService {
    private static final DateTimeFormatter ACTIVITY_TS = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    @Override
    public Map<String, Object> getSummary(SessionUser actor) {
        Map<String, Object> summary = new LinkedHashMap<>();
        try (Connection conn = DBConnection.getConnection()) {
            boolean isRr = actor != null && "rr".equalsIgnoreCase(actor.getRoleCode());

            long totalReports = queryLong(conn, isRr
                ? "SELECT COUNT(*) FROM REPORTS WHERE report_status = 'PUBLISHED'"
                : "SELECT COUNT(*) FROM REPORTS");
            long pendingReviews = queryLong(conn,
                "SELECT COUNT(*) FROM WORKFLOW_INSTANCE WHERE workflow_status IN ('INITIATED', 'IN_PROGRESS', 'PENDING_APPROVAL', 'REWORK_REQUIRED')");
            long approvedReports = queryLong(conn,
                "SELECT COUNT(*) FROM REPORTS WHERE report_status IN ('APPROVED', 'PUBLISHED')");
            long openExceptions = queryLong(conn,
                "SELECT COUNT(*) FROM EXCEPTION_MASTER WHERE status IN ('OPEN', 'IN_PROGRESS', 'UNDER_INVESTIGATION', 'PENDING_APPROVAL')");
            long openQueries = queryLong(conn,
                "SELECT COUNT(*) FROM QUERIES WHERE status NOT IN ('CLOSED', 'RESOLVED')");
            long activeCalculations = queryLong(conn,
                "SELECT COUNT(*) FROM CALCULATION_RESULTS WHERE status IN ('COMPLETED', 'SUCCESS')");
            long recentSubmissions = queryLong(conn,
                "SELECT COUNT(*) FROM DATA_SUBMISSIONS");
            long failedValidations = queryLong(conn,
                "SELECT COUNT(*) FROM DQ_VALIDATION_ISSUES WHERE status IN ('OPEN', 'IN_PROGRESS')");

            Map<String, Object> kpis = new LinkedHashMap<>();
            kpis.put("totalReports", totalReports);
            kpis.put("pendingReviews", pendingReviews);
            kpis.put("approvedReports", approvedReports);
            kpis.put("openExceptions", openExceptions);
            kpis.put("openQueries", openQueries);
            kpis.put("completedCalculations", activeCalculations);
            kpis.put("totalSubmissions", recentSubmissions);
            kpis.put("openDqIssues", failedValidations);
            summary.put("kpis", kpis);

            summary.put("recentActivities", loadRecentActivities(conn));
            summary.put("upcomingDeadlines", loadUpcomingDeadlines(conn));
            return summary;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load executive dashboard summary: " + e.getMessage(), e);
        }
    }

    private List<Map<String, Object>> loadRecentActivities(Connection conn) throws SQLException {
        String sql = "SELECT module_code, action_type, entity_type, entity_id, new_value, action_status, remarks, action_timestamp " +
                     "FROM AUDIT_TRAIL ORDER BY audit_id DESC LIMIT 6";
        List<Map<String, Object>> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                String mod = rs.getString("module_code");
                String act = rs.getString("action_type");
                String ent = rs.getString("entity_type");
                String entId = rs.getString("entity_id");
                String st = rs.getString("action_status");
                String rem = rs.getString("remarks");
                OffsetDateTime ts = rs.getObject("action_timestamp", OffsetDateTime.class);

                row.put("title", rem != null && !rem.trim().isEmpty() ? rem : (act + " · " + ent));
                row.put("subtitle", mod);
                row.put("reference", ent + "#" + (entId != null ? entId : "-"));
                row.put("status", st);
                row.put("updatedAt", ts != null ? ts.format(ACTIVITY_TS) : "-");
                list.add(row);
            }
        }
        return list;
    }

    private List<Map<String, Object>> loadUpcomingDeadlines(Connection conn) throws SQLException {
        String sql = "SELECT report_request_id, report_code, report_name, reporting_period, due_date, bank_status, regulator_status " +
                     "FROM REPORT_REQUESTS ORDER BY due_date ASC LIMIT 5";
        List<Map<String, Object>> list = new ArrayList<>();
        LocalDate today = LocalDate.now();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Date d = rs.getDate("due_date");
                LocalDate due = d == null ? today.plusDays(2) : d.toLocalDate();
                long days = ChronoUnit.DAYS.between(today, due);
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("reportRequestId", rs.getLong("report_request_id"));
                item.put("reportCode", rs.getString("report_code"));
                item.put("reportName", rs.getString("report_name"));
                item.put("reportingPeriod", rs.getString("reporting_period"));
                item.put("dueDate", due.toString());
                item.put("day", String.format("%02d", due.getDayOfMonth()));
                item.put("month", due.getMonth().name().substring(0, 3));
                item.put("daysRemaining", days);
                item.put("dueLabel", days < 0 ? ("Overdue " + Math.abs(days) + "d")
                    : (days == 0 ? "Today" : (days == 1 ? "Tomorrow" : "In " + days + " days")));
                item.put("bankStatus", rs.getString("bank_status"));
                item.put("regulatorStatus", rs.getString("regulator_status"));
                list.add(item);
            }
        }
        return list;
    }

    private long queryLong(Connection conn, String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        }
    }
}
