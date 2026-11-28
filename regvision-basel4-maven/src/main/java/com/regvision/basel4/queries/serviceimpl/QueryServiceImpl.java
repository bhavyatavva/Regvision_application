package com.regvision.basel4.queries.serviceimpl;

import com.regvision.basel4.audit.service.AuditService;
import com.regvision.basel4.audit.serviceimpl.AuditServiceImpl;
import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.common.exception.BusinessRuleException;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.common.exception.ValidationException;
import com.regvision.basel4.common.util.ChecksumUtil;
import com.regvision.basel4.queries.dao.QueryDAO;
import com.regvision.basel4.queries.dao.QueryResponseDAO;
import com.regvision.basel4.queries.daoimpl.QueryDAOImpl;
import com.regvision.basel4.queries.daoimpl.QueryResponseDAOImpl;
import com.regvision.basel4.queries.entity.QueryResponse;
import com.regvision.basel4.queries.entity.RegulatoryQuery;
import com.regvision.basel4.queries.service.QueryService;
import com.regvision.basel4.reconciliation.dao.EvidenceDocumentDAO;
import com.regvision.basel4.reconciliation.daoimpl.EvidenceDocumentDAOImpl;
import com.regvision.basel4.reconciliation.entity.EvidenceDocument;
import com.regvision.basel4.reporting.dao.ReportDAO;
import com.regvision.basel4.reporting.daoimpl.ReportDAOImpl;
import com.regvision.basel4.reporting.entity.Report;
import com.regvision.basel4.useraccess.dao.UserDAO;
import com.regvision.basel4.useraccess.dao.UserNotificationDAO;
import com.regvision.basel4.useraccess.daoimpl.UserDAOImpl;
import com.regvision.basel4.useraccess.daoimpl.UserNotificationDAOImpl;
import com.regvision.basel4.useraccess.entity.User;
import com.regvision.basel4.useraccess.entity.UserNotification;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class QueryServiceImpl implements QueryService {
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm");
    private static final Path QUERY_ATTACHMENT_DIR = Path.of(System.getProperty("java.io.tmpdir"), "regvision-basel4-query-attachments");

    private final QueryDAO queryDAO = new QueryDAOImpl();
    private final QueryResponseDAO responseDAO = new QueryResponseDAOImpl();
    private final EvidenceDocumentDAO evidenceDAO = new EvidenceDocumentDAOImpl();
    private final ReportDAO reportDAO = new ReportDAOImpl();
    private final UserDAO userDAO = new UserDAOImpl();
    private final UserNotificationDAO notificationDAO = new UserNotificationDAOImpl();
    private final AuditService auditService = new AuditServiceImpl();

    @Override
    public Map<String, Object> getOptions(SessionUser actor) {
        List<Report> reports = reportDAO.findAll(null, null, null, null, false);
        List<Map<String, Object>> reportOptions = new ArrayList<>();
        for (Report r : reports) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("reportId", r.getReportId());
            item.put("reportRequestId", r.getReportRequestId());
            item.put("reportCode", r.getReportCode());
            item.put("reportName", r.getReportName());
            item.put("reportStatus", r.getReportStatus());
            item.put("reportingPeriod", r.getReportingPeriod());
            item.put("label", r.getReportCode() + " - " + r.getReportName() + " (" + r.getReportStatus() + ")");
            reportOptions.add(item);
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("nextQueryCode", queryDAO.generateNextQueryCode());
        out.put("reports", reportOptions);
        out.put("assignableUsers", listAssignableUsers());
        out.put("priorities", Arrays.asList("LOW", "MEDIUM", "HIGH", "URGENT", "CRITICAL"));
        return out;
    }

    @Override
    public List<Map<String, Object>> listAssignableUsers() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (User u : userDAO.findAll()) {
            if (!"ACTIVE".equalsIgnoreCase(u.getStatus())) continue;
            String rc = u.getRoleCode() == null ? "" : u.getRoleCode().toLowerCase();
            if ("manager".equals(rc) || "finance".equals(rc) || "compliance".equals(rc)
                || "risk".equals(rc) || "rra".equals(rc) || "regulatoryadmin".equals(rc) || "auditor".equals(rc)) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("userId", u.getUserId());
                m.put("employeeCode", u.getEmployeeCode());
                m.put("fullName", u.getFullName());
                m.put("roleCode", u.getRoleCode());
                m.put("roleName", u.getRoleName());
                m.put("label", u.getFullName() + " (" + u.getRoleName() + ")");
                list.add(m);
            }
        }
        return list;
    }

    @Override
    public Map<String, Object> listQueries(String status, String priority, String search) {
        List<RegulatoryQuery> queries = queryDAO.findAll(status, priority, search);
        List<Map<String, Object>> dtos = new ArrayList<>(queries.size());
        int openCount = 0;
        int assignedCount = 0;
        int closedCount = 0;

        for (RegulatoryQuery q : queries) {
            dtos.add(toQueryDto(q, false));
            String st = q.getStatus();
            if ("CLOSED".equals(st) || "RESOLVED".equals(st)) {
                closedCount++;
            } else {
                openCount++;
                if (q.getAssignedToUserId() > 0) assignedCount++;
            }
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("total", queries.size());
        summary.put("open", openCount);
        summary.put("assigned", assignedCount);
        summary.put("closed", closedCount);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("queries", dtos);
        out.put("summary", summary);
        return out;
    }

    @Override
    public Map<String, Object> getQueryDetail(long queryId) {
        RegulatoryQuery q = queryDAO.findById(queryId)
            .orElseThrow(() -> new ValidationException("Query #" + queryId + " not found."));
        return toQueryDto(q, true);
    }

    @Override
    public Map<String, Object> createQuery(SessionUser actor, Long reportId, String reportName,
                                           Long assignedToUserId, String assignedToTeam,
                                           String priority, String description,
                                           String attachmentName, String mimeType,
                                           long attachmentSize, InputStream attachmentStream, String ip) {
        if (description == null || description.trim().isEmpty()) {
            throw new ValidationException("Query description is required.");
        }

        Report targetReport = resolveReport(reportId, reportName);
        User assignee = resolveAssignee(assignedToUserId, assignedToTeam, actor);
        String normPriority = normalizePriority(priority);
        String queryCode = queryDAO.generateNextQueryCode();
        LocalDate raisedDate = LocalDate.now();
        OffsetDateTime dueAt = OffsetDateTime.now().plusDays(
            "CRITICAL".equals(normPriority) || "URGENT".equals(normPriority) ? 1 : ("HIGH".equals(normPriority) ? 2 : 5)
        );

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                RegulatoryQuery q = new RegulatoryQuery();
                q.setQueryCode(queryCode);
                q.setReportRequestId(targetReport.getReportRequestId());
                q.setReportId(targetReport.getReportId());
                q.setRaisedByUserId(actor.getUserId());
                q.setAssignedToUserId(assignee.getUserId());
                q.setPriority(normPriority);
                q.setQueryDescription(description.trim());
                q.setStatus("OPEN");
                q.setRaisedDate(raisedDate);
                q.setDueAt(dueAt);
                q.setCreatedBy(actor.getEmployeeId());

                RegulatoryQuery saved = queryDAO.create(conn, q);

                if (attachmentStream != null && attachmentName != null && !attachmentName.trim().isEmpty()) {
                    storeQueryAttachment(conn, actor, saved.getQueryId(), attachmentName, mimeType, attachmentSize, attachmentStream);
                }

                auditService.logInTransaction(
                    conn, actor, "QUERY", "RAISE_QUERY", "QUERIES",
                    String.valueOf(saved.getQueryId()), null,
                    "{\"queryCode\":\"" + saved.getQueryCode() + "\",\"reportId\":" + targetReport.getReportId() + ",\"priority\":\"" + normPriority + "\"}",
                    "SUCCESS", "Raised query " + saved.getQueryCode() + " against " + targetReport.getReportCode(), ip
                );
                conn.commit();

                notifyUser(
                    assignee.getUserId(), targetReport.getReportRequestId(),
                    "New Regulatory Query: " + saved.getQueryCode(),
                    actor.getFullName() + " raised a " + normPriority + " query on " + targetReport.getReportName() + ".",
                    normPriority, saved.getQueryId()
                );

                return getQueryDetail(saved.getQueryId());
            } catch (Exception e) {
                conn.rollback();
                if (e instanceof BusinessRuleException) throw (BusinessRuleException) e;
                if (e instanceof ValidationException) throw (ValidationException) e;
                throw new DataAccessException("Failed to create regulatory query: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error creating query: " + e.getMessage(), e);
        }
    }

    @Override
    public Map<String, Object> addResponse(SessionUser actor, long queryId, String responseText,
                                           String responseType, String decision, String targetStatus,
                                           String attachmentName, String mimeType,
                                           long attachmentSize, InputStream attachmentStream, String ip) {
        if (responseText == null || responseText.trim().isEmpty()) {
            throw new ValidationException("Response text is required.");
        }
        RegulatoryQuery q = queryDAO.findById(queryId)
            .orElseThrow(() -> new ValidationException("Query #" + queryId + " not found."));
        if ("CLOSED".equals(q.getStatus())) {
            throw new BusinessRuleException("Closed queries cannot receive new responses unless reopened.");
        }

        String nextStatus = normalizeStatus(targetStatus, "ANSWERED");
        boolean closeTs = "CLOSED".equals(nextStatus) || "RESOLVED".equals(nextStatus);

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                QueryResponse resp = new QueryResponse();
                resp.setQueryId(queryId);
                resp.setResponseType(responseType != null && !responseType.trim().isEmpty() ? responseType.trim().toUpperCase() : "CLARIFICATION");
                resp.setResponseText(responseText.trim());
                resp.setDecision(decision != null && !decision.trim().isEmpty() ? decision.trim().toUpperCase() : null);
                resp.setSubmittedBy(actor.getUserId());
                responseDAO.createForQuery(conn, resp);

                if (attachmentStream != null && attachmentName != null && !attachmentName.trim().isEmpty()) {
                    storeQueryAttachment(conn, actor, queryId, attachmentName, mimeType, attachmentSize, attachmentStream);
                }

                queryDAO.updateStatus(conn, queryId, nextStatus, closeTs ? responseText.trim() : null, actor.getUserId(), closeTs);

                auditService.logInTransaction(
                    conn, actor, "QUERY", "RESPOND_QUERY", "QUERY_RESPONSES",
                    String.valueOf(queryId), q.getStatus(), nextStatus,
                    "SUCCESS", "Responded to query " + q.getQueryCode() + " (status -> " + nextStatus + ")", ip
                );
                conn.commit();

                long notifyTarget = actor.getUserId() == q.getRaisedByUserId() ? q.getAssignedToUserId() : q.getRaisedByUserId();
                notifyUser(
                    notifyTarget, q.getReportRequestId(),
                    "Query Updated: " + q.getQueryCode(),
                    actor.getFullName() + " added a response (" + nextStatus + ").",
                    q.getPriority(), queryId
                );

                return getQueryDetail(queryId);
            } catch (Exception e) {
                conn.rollback();
                if (e instanceof BusinessRuleException) throw (BusinessRuleException) e;
                throw new DataAccessException("Failed to record query response: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error saving query response: " + e.getMessage(), e);
        }
    }

    @Override
    public Map<String, Object> updateStatus(SessionUser actor, long queryId, String newStatus, String resolutionSummary, String ip) {
        RegulatoryQuery q = queryDAO.findById(queryId)
            .orElseThrow(() -> new ValidationException("Query #" + queryId + " not found."));
        String target = normalizeStatus(newStatus, "IN_PROGRESS");

        if ("CLOSED".equals(q.getStatus()) && !"REOPENED".equals(target)) {
            throw new BusinessRuleException("Closed queries cannot be modified except by reopening.");
        }
        boolean closeTs = "CLOSED".equals(target) || "RESOLVED".equals(target);

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                queryDAO.updateStatus(conn, queryId, target, resolutionSummary, actor.getUserId(), closeTs);
                auditService.logInTransaction(
                    conn, actor, "QUERY", "UPDATE_QUERY_STATUS", "QUERIES",
                    String.valueOf(queryId), q.getStatus(), target,
                    "SUCCESS", "Changed query " + q.getQueryCode() + " status from " + q.getStatus() + " to " + target, ip
                );
                conn.commit();
                return getQueryDetail(queryId);
            } catch (Exception e) {
                conn.rollback();
                throw new DataAccessException("Failed to update query status: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error updating query status: " + e.getMessage(), e);
        }
    }

    @Override
    public EvidenceDocument getAttachmentForDownload(long evidenceId) {
        EvidenceDocument doc = evidenceDAO.findById(evidenceId)
            .orElseThrow(() -> new ValidationException("Attachment #" + evidenceId + " not found."));
        if (doc.getQueryId() == null) {
            throw new BusinessRuleException("Document #" + evidenceId + " is not a query attachment.");
        }
        return doc;
    }

    private void storeQueryAttachment(Connection conn, SessionUser actor, long queryId,
                                      String fileName, String mimeType, long fileSize, InputStream stream) throws IOException {
        String safeName = Path.of(fileName.trim()).getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
        Files.createDirectories(QUERY_ATTACHMENT_DIR);
        Path target = QUERY_ATTACHMENT_DIR.resolve(UUID.randomUUID() + "_" + safeName);
        Files.copy(stream, target, StandardCopyOption.REPLACE_EXISTING);

        EvidenceDocument doc = new EvidenceDocument();
        doc.setDocumentPurpose("REGULATORY_SUPPORTING");
        doc.setQueryId(queryId);
        doc.setDocumentName(fileName.trim());
        doc.setDocumentType("QUERY_ATTACHMENT");
        doc.setChecksum(ChecksumUtil.sha256Hex(target));
        doc.setMimeType(mimeType != null && !mimeType.trim().isEmpty() ? mimeType : "application/octet-stream");
        long actualSize = Files.size(target);
        doc.setFileSize(actualSize > 0 ? actualSize : Math.max(0L, fileSize));
        doc.setAccessClassification("RESTRICTED_INTERNAL");
        doc.setStorageBucket("regvision-query-attachments");
        doc.setFilePath(target.toAbsolutePath().toString());
        doc.setStorageKey("queries/q_" + queryId + "/" + target.getFileName());
        doc.setUploadedBy(actor.getUserId());
        doc.setCreatedBy(actor.getEmployeeId());
        evidenceDAO.createForQuery(conn, doc);
    }

    private Report resolveReport(Long reportId, String reportName) {
        if (reportId != null && reportId > 0) {
            return reportDAO.findById(reportId)
                .orElseThrow(() -> new ValidationException("Selected report #" + reportId + " not found."));
        }
        List<Report> all = reportDAO.findAll(null, null, null, null, false);
        if (all.isEmpty()) {
            throw new BusinessRuleException("No generated regulatory reports exist yet. Please generate a report before raising a query.");
        }
        if (reportName != null && !reportName.trim().isEmpty()) {
            String needle = reportName.trim().toLowerCase();
            for (Report r : all) {
                if ((r.getReportName() != null && r.getReportName().toLowerCase().contains(needle))
                    || (r.getReportCode() != null && r.getReportCode().toLowerCase().equals(needle))) {
                    return r;
                }
            }
        }
        return all.get(0);
    }

    private User resolveAssignee(Long userId, String teamOrName, SessionUser fallback) {
        List<User> users = userDAO.findAll();
        if (userId != null && userId > 0) {
            for (User u : users) {
                if (u.getUserId() == userId) return u;
            }
            throw new ValidationException("Assigned user #" + userId + " not found.");
        }
        String needle = teamOrName == null ? "" : teamOrName.trim().toLowerCase();
        String targetRole = null;
        if (needle.contains("finance")) targetRole = "finance";
        else if (needle.contains("risk")) targetRole = "risk";
        else if (needle.contains("compliance")) targetRole = "compliance";
        else if (needle.contains("audit")) targetRole = "auditor";
        else if (needle.contains("senior") || needle.contains("manager")) targetRole = "manager";
        else if (needle.contains("head") || needle.contains("regulatory")) targetRole = "rra";

        for (User u : users) {
            if (!"ACTIVE".equalsIgnoreCase(u.getStatus())) continue;
            if (u.getFullName().equalsIgnoreCase(needle) || u.getEmployeeCode().equalsIgnoreCase(needle)) {
                return u;
            }
            if (targetRole != null && targetRole.equalsIgnoreCase(u.getRoleCode())) {
                return u;
            }
        }
        for (User u : users) {
            if ("ACTIVE".equalsIgnoreCase(u.getStatus()) && "manager".equalsIgnoreCase(u.getRoleCode())) {
                return u;
            }
        }
        return users.stream().filter(u -> u.getUserId() == fallback.getUserId()).findFirst().orElse(users.get(0));
    }

    private String normalizePriority(String p) {
        if (p == null) return "MEDIUM";
        String up = p.trim().toUpperCase();
        if ("LOW".equals(up) || "MEDIUM".equals(up) || "HIGH".equals(up) || "URGENT".equals(up) || "CRITICAL".equals(up)) {
            return up;
        }
        return "MEDIUM";
    }

    private String normalizeStatus(String s, String fallback) {
        if (s == null || s.trim().isEmpty()) return fallback;
        String up = s.trim().toUpperCase().replace(' ', '_');
        if ("OPEN".equals(up) || "IN_PROGRESS".equals(up) || "ANSWERED".equals(up)
            || "RESOLVED".equals(up) || "CLOSED".equals(up) || "REOPENED".equals(up)) {
            return up;
        }
        throw new ValidationException("Unsupported query status: " + s);
    }

    private void notifyUser(long userId, long reportRequestId, String title, String msg, String priority, long queryId) {
        try {
            UserNotification n = new UserNotification();
            n.setUserId(userId);
            n.setReportRequestId(reportRequestId);
            n.setNotificationType("QUERY_RAISED");
            n.setNotificationTitle(title);
            n.setNotificationMessage(msg);
            n.setPriority("CRITICAL".equals(priority) || "URGENT".equals(priority) || "HIGH".equals(priority) ? "HIGH" : "MEDIUM");
            n.setRelatedEntityType("QUERIES");
            n.setRelatedEntityId(queryId);
            notificationDAO.create(n);
        } catch (Exception ignored) {
        }
    }

    private Map<String, Object> toQueryDto(RegulatoryQuery q, boolean includeChildren) {
        Map<String, Object> dto = new LinkedHashMap<>();
        dto.put("id", q.getQueryId());
        dto.put("dbQueryId", q.getQueryId());
        dto.put("queryId", q.getQueryCode());
        dto.put("queryCode", q.getQueryCode());
        dto.put("reportRequestId", q.getReportRequestId());
        dto.put("reportId", q.getReportId());
        dto.put("reportCode", q.getReportCode());
        dto.put("reportName", q.getReportName());
        dto.put("raisedBy", q.getRaisedByName());
        dto.put("raisedByUserId", q.getRaisedByUserId());
        dto.put("assignedTo", q.getAssignedToName() + " (" + q.getAssignedToRole() + ")");
        dto.put("assignedToUserId", q.getAssignedToUserId());
        dto.put("assignedToName", q.getAssignedToName());
        dto.put("assignedToRole", q.getAssignedToRole());
        dto.put("priority", capitalize(q.getPriority()));
        dto.put("priorityCode", q.getPriority());
        dto.put("description", q.getQueryDescription());
        dto.put("status", formatStatusDisplay(q.getStatus()));
        dto.put("statusCode", q.getStatus());
        dto.put("date", q.getRaisedDate() != null ? q.getRaisedDate().toString() : "");
        dto.put("dueAt", q.getDueAt() != null ? q.getDueAt().format(TS_FMT) : null);
        dto.put("closedAt", q.getClosedAt() != null ? q.getClosedAt().format(TS_FMT) : null);
        dto.put("resolutionSummary", q.getResolutionSummary());

        if (includeChildren) {
            dto.put("responses", responseDAO.findByQueryId(q.getQueryId()));
            dto.put("attachments", evidenceDAO.findActiveByQueryId(q.getQueryId()));
        }
        return dto;
    }

    private String formatStatusDisplay(String st) {
        if (st == null) return "Open";
        switch (st) {
            case "IN_PROGRESS": return "In Progress";
            case "ANSWERED": return "Answered";
            case "RESOLVED": return "Resolved";
            case "CLOSED": return "Closed";
            case "REOPENED": return "Reopened";
            default: return "Open";
        }
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return "Medium";
        return s.substring(0, 1).toUpperCase() + s.substring(1).toLowerCase();
    }
}
