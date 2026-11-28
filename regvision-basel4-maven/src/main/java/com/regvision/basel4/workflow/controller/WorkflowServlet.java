package com.regvision.basel4.workflow.controller;

import com.regvision.basel4.common.dto.ApiResponse;
import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.common.exception.BusinessRuleException;
import com.regvision.basel4.common.exception.ValidationException;
import com.regvision.basel4.common.util.JsonUtil;
import com.regvision.basel4.security.AuthFilter;
import com.regvision.basel4.workflow.service.WorkflowService;
import com.regvision.basel4.workflow.serviceimpl.WorkflowServiceImpl;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

@WebServlet("/api/workflow/*")
public class WorkflowServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final WorkflowService workflowService = new WorkflowServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getPathInfo() == null ? "" : req.getPathInfo();
        try {
            if ("/stages".equals(path)) {
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(workflowService.listStages()));
                return;
            }
            if ("".equals(path) || "/".equals(path) || "/instances".equals(path)) {
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(workflowService.listInstances()));
                return;
            }
            if (path.startsWith("/instances/")) {
                long id = Long.parseLong(path.substring("/instances/".length()));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(workflowService.getInstanceDetail(id)));
                return;
            }
            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("Unknown workflow endpoint."));
        } catch (NumberFormatException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error("Invalid workflow instance ID."));
        } catch (ValidationException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error(e.getMessage()));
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
            if ("/initiate".equals(path)) {
                long reportId = toLong(body.get("reportId"));
                String remarks = str(body.get("remarks"));
                Map<String, Object> res = workflowService.initiateForReport(actor, reportId, remarks, req.getRemoteAddr());
                JsonUtil.writeJson(resp, HttpServletResponse.SC_CREATED, ApiResponse.success("Workflow initiated.", res));
                return;
            }
            if (path.startsWith("/instances/") && path.endsWith("/approve")) {
                long id = extractId(path, "/instances/", "/approve");
                String comments = str(body.get("comments"));
                boolean publish = Boolean.TRUE.equals(body.get("publish"));
                Map<String, Object> res = workflowService.approveStage(actor, id, comments, publish, req.getRemoteAddr());
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Workflow stage approved.", res));
                return;
            }
            if (path.startsWith("/instances/") && path.endsWith("/rework")) {
                long id = extractId(path, "/instances/", "/rework");
                String comments = str(body.get("comments"));
                Map<String, Object> res = workflowService.sendToRework(actor, id, comments, req.getRemoteAddr());
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Report returned for rework.", res));
                return;
            }
            if (path.startsWith("/instances/") && path.endsWith("/reject")) {
                long id = extractId(path, "/instances/", "/reject");
                String comments = str(body.get("comments"));
                Map<String, Object> res = workflowService.rejectWorkflow(actor, id, comments, req.getRemoteAddr());
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Workflow rejected.", res));
                return;
            }
            if (path.startsWith("/instances/") && path.endsWith("/resubmit")) {
                long id = extractId(path, "/instances/", "/resubmit");
                String comments = str(body.get("comments"));
                Map<String, Object> res = workflowService.resubmitWorkflow(actor, id, comments, req.getRemoteAddr());
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Workflow resubmitted.", res));
                return;
            }
            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("Unknown workflow action."));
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

    private long toLong(Object val) {
        if (val instanceof Number) return ((Number) val).longValue();
        if (val != null) return Long.parseLong(String.valueOf(val).trim());
        throw new ValidationException("reportId is required.");
    }

    private String str(Object val) {
        return val == null ? null : String.valueOf(val);
    }
}
