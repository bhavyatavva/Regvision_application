package com.regvision.basel4.validation.controller;

import com.regvision.basel4.common.dto.ApiResponse;
import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.common.exception.BusinessRuleException;
import com.regvision.basel4.common.exception.ValidationException;
import com.regvision.basel4.common.util.JsonUtil;
import com.regvision.basel4.security.AuthFilter;
import com.regvision.basel4.validation.entity.DqFile;
import com.regvision.basel4.validation.entity.DqReportingReadiness;
import com.regvision.basel4.validation.entity.DqRevalidation;
import com.regvision.basel4.validation.entity.DqValidationIssue;
import com.regvision.basel4.validation.entity.DqValidationRun;
import com.regvision.basel4.validation.service.DataValidationService;
import com.regvision.basel4.validation.serviceimpl.DataValidationServiceImpl;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/api/dq/*")
public class DataValidationServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final DataValidationService validationService = new DataValidationServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getPathInfo() == null ? "/" : req.getPathInfo();
        try {
            if ("/operations-center".equals(path)) {
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success(validationService.getOperationsCenterSummary()));
                return;
            }
            if ("/files".equals(path)) {
                List<DqFile> files = validationService.listAllFiles();
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(files));
                return;
            }
            if ("/rules".equals(path)) {
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success(validationService.listActiveRules()));
                return;
            }
            if ("/runs".equals(path)) {
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("runs", validationService.listRecentRuns(50));
                payload.put("files", validationService.listAllFiles());
                payload.put("revalidations", validationService.listRevalidations(50));
                payload.put("issues", validationService.listAllIssues());
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(payload));
                return;
            }
            if (path.startsWith("/runs/") && path.endsWith("/results")) {
                long runId = Long.parseLong(path.substring("/runs/".length(), path.length() - "/results".length()));
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("results", validationService.listRunResults(runId));
                payload.put("failures", validationService.listRunFailures(runId));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(payload));
                return;
            }
            if ("/issues".equals(path)) {
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("issues", validationService.listAllIssues());
                payload.put("files", validationService.listAllFiles());
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(payload));
                return;
            }
            if ("/revalidations".equals(path)) {
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("issues", validationService.listAllIssues());
                payload.put("revalidations", validationService.listRevalidations(100));
                payload.put("files", validationService.listAllFiles());
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(payload));
                return;
            }
            if ("/readiness".equals(path)) {
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("readiness", validationService.listAllLatestReadiness());
                payload.put("files", validationService.listAllFiles());
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(payload));
                return;
            }
            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("Unknown DQ endpoint."));
        } catch (NumberFormatException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error("Invalid numeric ID."));
        } catch (Exception e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ApiResponse.error(e.getMessage()));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser actor = (SessionUser) req.getSession(false).getAttribute(AuthFilter.SESSION_USER_ATTR);
        String path = req.getPathInfo() == null ? "/" : req.getPathInfo();
        try {
            Map<String, Object> body = JsonUtil.readBodyAsMap(req);
            if (path.startsWith("/files/") && path.endsWith("/validate")) {
                long fileId = Long.parseLong(path.substring("/files/".length(), path.length() - "/validate".length()));
                Map<String, Object> result = validationService.executeAutomatedValidation(actor, fileId, req.getRemoteAddr());
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success("Validation completed for file #" + fileId, result));
                return;
            }
            if (path.startsWith("/issues/") && path.endsWith("/correct")) {
                long issueId = Long.parseLong(path.substring("/issues/".length(), path.length() - "/correct".length()));
                long resultId = parseLong(body.get("resultId"), 0L);
                String afterValue = JsonUtil.getString(body, "afterValue");
                String notes = JsonUtil.getString(body, "correctionNotes");
                boolean ok = validationService.applyCorrectionAndResolveIssue(
                    resultId, issueId, afterValue, actor.getUserId(), notes
                );
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success(ok ? "Correction saved and issue moved to review." : "No matching result updated.", ok));
                return;
            }
            if ("/revalidations".equals(path)) {
                long issueId = parseLong(body.get("issueId"), 0L);
                boolean passed = body.get("passed") == null || Boolean.parseBoolean(String.valueOf(body.get("passed")));
                String notes = JsonUtil.getString(body, "correctionNotes");
                DqRevalidation reval = validationService.processRevalidation(actor, issueId, passed, notes, req.getRemoteAddr());
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success("Revalidation attempt #" + reval.getAttemptNo() + " recorded as " + reval.getValidationResult(), reval));
                return;
            }
            if (path.startsWith("/readiness/") && path.endsWith("/decision")) {
                long readinessId = Long.parseLong(path.substring("/readiness/".length(), path.length() - "/decision".length()));
                String decision = JsonUtil.getString(body, "decision");
                String comments = JsonUtil.getString(body, "comments");
                DqReportingReadiness updated = validationService.decideReadiness(
                    actor, readinessId, decision, comments, req.getRemoteAddr()
                );
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success("Readiness decision recorded: " + updated.getReadinessStatus(), updated));
                return;
            }
            if (path.startsWith("/readiness/") && path.endsWith("/handoff")) {
                long readinessId = Long.parseLong(path.substring("/readiness/".length(), path.length() - "/handoff".length()));
                Map<String, Object> res = validationService.handoffReadinessToReconciliation(actor, readinessId, req.getRemoteAddr());
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success("File sent to Reconciliation & Basel Calculation Engine.", res));
                return;
            }
            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("Unknown DQ endpoint."));
        } catch (NumberFormatException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error("Invalid numeric ID."));
        } catch (ValidationException | BusinessRuleException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ApiResponse.error(e.getMessage()));
        }
    }

    private long parseLong(Object raw, long fallback) {
        if (raw == null) return fallback;
        try {
            return Long.parseLong(String.valueOf(raw).replaceAll("\\.0$", ""));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
