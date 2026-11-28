package com.regvision.basel4.reporting.controller;

import com.regvision.basel4.common.dto.ApiResponse;
import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.common.exception.BusinessRuleException;
import com.regvision.basel4.common.exception.ValidationException;
import com.regvision.basel4.common.util.JsonUtil;
import com.regvision.basel4.reporting.service.ReportService;
import com.regvision.basel4.reporting.serviceimpl.ReportServiceImpl;
import com.regvision.basel4.security.AuthFilter;
import com.regvision.basel4.workflow.service.WorkflowService;
import com.regvision.basel4.workflow.serviceimpl.WorkflowServiceImpl;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@WebServlet("/api/reports/*")
public class ReportManagementServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final ReportService reportService = new ReportServiceImpl();
    private final WorkflowService workflowService = new WorkflowServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser actor = (SessionUser) req.getSession(false).getAttribute(AuthFilter.SESSION_USER_ATTR);
        String path = req.getPathInfo() == null ? "" : req.getPathInfo();
        try {
            if ("/requests".equals(path) || "/options".equals(path)) {
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(reportService.getGenerationOptions(actor)));
                return;
            }
            if ("".equals(path) || "/".equals(path)) {
                boolean viewOnly = Boolean.parseBoolean(req.getParameter("viewOnly"));
                Map<String, Object> data = reportService.listReports(
                    actor,
                    req.getParameter("status"),
                    req.getParameter("bankName"),
                    req.getParameter("period"),
                    req.getParameter("search"),
                    viewOnly
                );
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(data));
                return;
            }
            if (path.matches("^/\\d+/export$")) {
                long reportId = extractId(path, "/", "/export");
                String format = req.getParameter("format");
                ReportService.ExportPayload payload = reportService.exportReport(actor, reportId, format, req.getRemoteAddr());
                resp.setStatus(HttpServletResponse.SC_OK);
                resp.setContentType(payload.getContentType());
                resp.setHeader("Content-Disposition", "attachment; filename=\"" + payload.getFileName() + "\"");
                resp.setHeader("X-Report-Export-Id", String.valueOf(payload.getExportId()));
                resp.setContentLength(payload.getContent().length);
                resp.getOutputStream().write(payload.getContent());
                resp.getOutputStream().flush();
                return;
            }
            if (path.matches("^/\\d+$")) {
                long reportId = Long.parseLong(path.substring(1));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(reportService.getReportDetail(actor, reportId)));
                return;
            }
            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("Unknown report endpoint."));
        } catch (ValidationException | NumberFormatException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error(e.getMessage()));
        } catch (BusinessRuleException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_FORBIDDEN, ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ApiResponse.error(e.getMessage()));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser actor = (SessionUser) req.getSession(false).getAttribute(AuthFilter.SESSION_USER_ATTR);
        String path = req.getPathInfo() == null ? "" : req.getPathInfo();
        try {
            Map<String, Object> body = JsonUtil.fromJsonMap(req.getReader());
            if ("/generate".equals(path)) {
                List<Long> calcIds = toLongList(body.get("calculationIds"));
                Long reqId = toOptionalLong(body.get("reportRequestId"));
                String bankName = str(body.get("bankName"));
                String reportName = str(body.get("reportName"));
                String reportType = str(body.get("reportType"));
                String period = str(body.get("reportingPeriod"));
                LocalDate bizDate = toLocalDate(body.get("businessDate"));
                String reason = str(body.get("regenerationReason"));
                boolean submitWf = Boolean.TRUE.equals(body.get("submitWorkflow"));
                Map<String, Object> res = reportService.generateReport(
                    actor, calcIds, reqId, bankName, reportName, reportType, period, bizDate, reason, submitWf, req.getRemoteAddr()
                );
                JsonUtil.writeJson(resp, HttpServletResponse.SC_CREATED, ApiResponse.success("Report generated successfully.", res));
                return;
            }
            if (path.matches("^/\\d+/submit$")) {
                long reportId = extractId(path, "/", "/submit");
                String remarks = str(body.get("remarks"));
                Map<String, Object> wi = workflowService.initiateForReport(actor, reportId, remarks, req.getRemoteAddr());
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Report submitted to approval workflow.", wi));
                return;
            }
            if (path.matches("^/\\d+/publish$")) {
                long reportId = extractId(path, "/", "/publish");
                String comments = str(body.get("comments"));
                Map<String, Object> res = reportService.publishReport(actor, reportId, comments, req.getRemoteAddr());
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Report published for supervisory access.", res));
                return;
            }
            if (path.matches("^/\\d+/archive$")) {
                long reportId = extractId(path, "/", "/archive");
                Map<String, Object> res = reportService.archiveReport(actor, reportId, req.getRemoteAddr());
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Report archived.", res));
                return;
            }
            if (path.matches("^/\\d+/access$")) {
                long reportId = extractId(path, "/", "/access");
                Long assignedUserId = toOptionalLong(body.get("assignedUserId"));
                if (assignedUserId == null) throw new ValidationException("assignedUserId is required.");
                String perm = str(body.get("permissionType"));
                String st = str(body.get("assignmentStatus"));
                Map<String, Object> res = reportService.updateAccessAssignment(actor, reportId, assignedUserId, perm, st, req.getRemoteAddr());
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Report access assignment updated.", res));
                return;
            }
            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("Unknown report action."));
        } catch (ValidationException | NumberFormatException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error(e.getMessage()));
        } catch (BusinessRuleException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_CONFLICT, ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ApiResponse.error(e.getMessage()));
        }
    }

    private long extractId(String path, String prefix, String suffix) {
        return Long.parseLong(path.substring(prefix.length(), path.length() - suffix.length()));
    }

    private List<Long> toLongList(Object raw) {
        List<Long> ids = new ArrayList<>();
        if (raw instanceof List<?>) {
            for (Object item : (List<?>) raw) {
                Long v = toOptionalLong(item);
                if (v != null) ids.add(v);
            }
        }
        return ids;
    }

    private Long toOptionalLong(Object val) {
        if (val == null) return null;
        if (val instanceof Number) return ((Number) val).longValue();
        String s = String.valueOf(val).trim();
        if (s.isEmpty()) return null;
        return Long.parseLong(s);
    }

    private LocalDate toLocalDate(Object val) {
        if (val == null) return null;
        String s = String.valueOf(val).trim();
        return s.isEmpty() ? null : LocalDate.parse(s);
    }

    private String str(Object val) {
        return val == null ? null : String.valueOf(val);
    }
}
