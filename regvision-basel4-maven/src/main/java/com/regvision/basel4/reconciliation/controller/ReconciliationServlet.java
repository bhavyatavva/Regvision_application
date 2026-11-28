package com.regvision.basel4.reconciliation.controller;

import com.regvision.basel4.common.dto.ApiResponse;
import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.common.exception.BusinessRuleException;
import com.regvision.basel4.common.exception.ValidationException;
import com.regvision.basel4.common.util.JsonUtil;
import com.regvision.basel4.reconciliation.service.ReconciliationService;
import com.regvision.basel4.reconciliation.serviceimpl.ReconciliationServiceImpl;
import com.regvision.basel4.security.AuthFilter;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.util.Map;

@WebServlet("/api/reconciliation/*")
@MultipartConfig(fileSizeThreshold = 1024 * 1024, maxFileSize = 25 * 1024 * 1024, maxRequestSize = 30 * 1024 * 1024)
public class ReconciliationServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final ReconciliationService service = new ReconciliationServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getPathInfo() == null ? "/" : req.getPathInfo();
        try {
            if ("/risk".equals(path)) {
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success(service.listLatestReconciliations(req.getParameter("riskCategory"), req.getParameter("reportingPeriod"))));
                return;
            }
            if ("/variance".equals(path)) {
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success(service.listVariances(req.getParameter("riskType"))));
                return;
            }
            if ("/exceptions".equals(path)) {
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(service.listExceptions()));
                return;
            }
            if ("/root-causes".equals(path)) {
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(service.listRootCauses()));
                return;
            }
            if ("/investigations".equals(path)) {
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(service.listInvestigations()));
                return;
            }
            if ("/evidence".equals(path)) {
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success(service.listEvidence(req.getParameter("status"), req.getParameter("search"))));
                return;
            }
            if (path.startsWith("/evidence/") && path.endsWith("/download")) {
                long id = parsePathId(path, "/evidence/", "/download");
                ReconciliationService.EvidenceDownload dl = service.getEvidenceDownload(id);
                resp.setContentType(dl.getMimeType() != null ? dl.getMimeType() : "application/octet-stream");
                resp.setHeader("Content-Disposition", "attachment; filename=\"" + dl.getFileName().replace("\"", "") + "\"");
                Files.copy(dl.getFilePath(), resp.getOutputStream());
                return;
            }
            if ("/approvals".equals(path)) {
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(service.listApprovalCases()));
                return;
            }
            if ("/users".equals(path)) {
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(service.listAssignableUsers()));
                return;
            }
            if ("/audit-logs".equals(path)) {
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success(service.listAuditLogs(req.getParameter("module"), req.getParameter("type"), req.getParameter("search"))));
                return;
            }
            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("Unknown reconciliation endpoint."));
        } catch (NumberFormatException | ValidationException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ApiResponse.error(e.getMessage()));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException, ServletException {
        SessionUser actor = (SessionUser) req.getSession(false).getAttribute(AuthFilter.SESSION_USER_ATTR);
        String path = req.getPathInfo() == null ? "/" : req.getPathInfo();
        String ip = req.getRemoteAddr();
        try {
            if ("/evidence".equals(path)) {
                Part filePart = req.getPart("file");
                if (filePart == null || filePart.getSize() < 0) {
                    throw new ValidationException("Evidence file part is required.");
                }
                long invId = parseFlexibleId(req.getParameter("investigationId"));
                String docName = req.getParameter("documentName");
                if (docName == null || docName.trim().isEmpty()) {
                    docName = filePart.getSubmittedFileName();
                }
                String docType = req.getParameter("documentType");
                String description = req.getParameter("description");
                try (InputStream in = filePart.getInputStream()) {
                    Map<String, Object> saved = service.uploadEvidence(
                        actor, invId, docName, docType, description, filePart.getContentType(), filePart.getSize(), in, ip
                    );
                    JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Evidence document uploaded.", saved));
                }
                return;
            }

            Map<String, Object> body = JsonUtil.readBodyAsMap(req);
            if ("/risk/run".equals(path)) {
                String period = JsonUtil.getString(body, "reportingPeriod");
                String riskType = JsonUtil.getString(body, "riskCategory");
                BigDecimal tol = parseDecimal(body.get("tolerancePct"), new BigDecimal("0.5"));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success("Risk reconciliation completed.", service.runRiskReconciliation(actor, period, riskType, tol, ip)));
                return;
            }
            if ("/risk/reset".equals(path)) {
                service.resetReconciliations(actor, ip);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Reconciliation results reset.", true));
                return;
            }
            if ("/variance/run".equals(path)) {
                String period = JsonUtil.getString(body, "reportingPeriod");
                String riskType = JsonUtil.getString(body, "riskType");
                BigDecimal threshold = parseDecimal(body.get("threshold"), new BigDecimal("5"));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success("Variance analysis completed.", service.runVarianceAnalysis(actor, period, riskType, threshold, ip)));
                return;
            }
            if ("/exceptions/import".equals(path)) {
                Map<String, Object> res = service.importExceptionsFromVariance(actor, ip);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success("Imported " + res.get("importedCount") + " breach(es).", res));
                return;
            }
            if (path.startsWith("/exceptions/") && path.endsWith("/assign")) {
                long exId = parsePathId(path, "/exceptions/", "/assign");
                String owner = JsonUtil.getString(body, "owner");
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success("Exception owner assigned.", service.assignException(actor, exId, owner, ip)));
                return;
            }
            if ("/investigations/import".equals(path)) {
                Map<String, Object> res = service.importInvestigationsFromAssigned(actor, ip);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success("Imported " + res.get("importedCount") + " investigation case(s).", res));
                return;
            }
            if (path.startsWith("/investigations/") && path.endsWith("/root-cause")) {
                long invId = parsePathId(path, "/investigations/", "/root-cause");
                Long rcId = parseNullableLong(body.get("rootCauseId"));
                String rcType = JsonUtil.getString(body, "rootCauseType");
                String rcDesc = JsonUtil.getString(body, "rootCause");
                String correctiveAction = JsonUtil.getString(body, "correctiveAction");
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success("Investigation root cause saved.",
                        service.saveRootCause(actor, invId, rcId, rcType, rcDesc, correctiveAction, ip)));
                return;
            }
            if (path.startsWith("/investigations/") && path.endsWith("/submit")) {
                long invId = parsePathId(path, "/investigations/", "/submit");
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success("Investigation submitted for verification.",
                        service.submitInvestigationForVerification(actor, invId, ip)));
                return;
            }
            if (path.startsWith("/evidence/") && path.endsWith("/verify")) {
                long evId = parsePathId(path, "/evidence/", "/verify");
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success("Evidence verified.", service.verifyEvidence(actor, evId, ip)));
                return;
            }
            if (path.startsWith("/evidence/") && path.endsWith("/reject")) {
                long evId = parsePathId(path, "/evidence/", "/reject");
                String reason = JsonUtil.getString(body, "reason");
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success("Evidence rejected.", service.rejectEvidence(actor, evId, reason, ip)));
                return;
            }
            if ("/approvals/refresh".equals(path)) {
                Map<String, Object> res = service.refreshApprovalCases(actor, ip);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success("Approval queue refreshed (" + res.get("importedCount") + " added).", res));
                return;
            }
            if (path.startsWith("/approvals/") && path.endsWith("/decision")) {
                long appId = parsePathId(path, "/approvals/", "/decision");
                String stage = JsonUtil.getString(body, "stage");
                String decision = JsonUtil.getString(body, "decision");
                String approver = JsonUtil.getString(body, "approver");
                String comments = JsonUtil.getString(body, "comments");
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success("Approval decision recorded.",
                        service.recordApprovalDecision(actor, appId, stage, decision, approver, comments, ip)));
                return;
            }
            if (path.startsWith("/approvals/") && path.endsWith("/close")) {
                long appId = parsePathId(path, "/approvals/", "/close");
                boolean verified = body.get("controlsVerified") != null && Boolean.parseBoolean(String.valueOf(body.get("controlsVerified")));
                String comments = JsonUtil.getString(body, "comments");
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success("Exception closed successfully.",
                        service.confirmExceptionClosure(actor, appId, verified, comments, ip)));
                return;
            }
            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("Unknown reconciliation endpoint."));
        } catch (NumberFormatException | ValidationException | BusinessRuleException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ApiResponse.error(e.getMessage()));
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser actor = (SessionUser) req.getSession(false).getAttribute(AuthFilter.SESSION_USER_ATTR);
        String path = req.getPathInfo() == null ? "/" : req.getPathInfo();
        String ip = req.getRemoteAddr();
        try {
            if (path.startsWith("/exceptions/")) {
                long exId = Long.parseLong(path.substring("/exceptions/".length()).replaceAll("[^0-9]", ""));
                service.deleteException(actor, exId, ip);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Exception deleted.", exId));
                return;
            }
            if (path.startsWith("/evidence/")) {
                long evId = Long.parseLong(path.substring("/evidence/".length()).replaceAll("[^0-9]", ""));
                service.deleteEvidence(actor, evId, ip);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Evidence document deleted.", evId));
                return;
            }
            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("Unknown delete endpoint."));
        } catch (NumberFormatException | ValidationException | BusinessRuleException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ApiResponse.error(e.getMessage()));
        }
    }

    private long parsePathId(String path, String prefix, String suffix) {
        String sub = path.substring(prefix.length(), path.length() - suffix.length());
        return parseFlexibleId(sub);
    }

    private long parseFlexibleId(String raw) {
        if (raw == null) throw new ValidationException("ID is required.");
        String digits = raw.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) throw new ValidationException("Invalid ID: " + raw);
        return Long.parseLong(digits);
    }

    private Long parseNullableLong(Object raw) {
        if (raw == null) return null;
        String digits = String.valueOf(raw).replaceAll("[^0-9]", "");
        return digits.isEmpty() ? null : Long.parseLong(digits);
    }

    private BigDecimal parseDecimal(Object raw, BigDecimal fallback) {
        if (raw == null || String.valueOf(raw).trim().isEmpty()) return fallback;
        return new BigDecimal(String.valueOf(raw).trim());
    }
}
