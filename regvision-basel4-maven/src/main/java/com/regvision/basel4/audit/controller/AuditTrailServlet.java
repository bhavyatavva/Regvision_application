package com.regvision.basel4.audit.controller;

import com.regvision.basel4.audit.entity.AuditTrail;
import com.regvision.basel4.audit.service.AuditService;
import com.regvision.basel4.audit.serviceimpl.AuditServiceImpl;
import com.regvision.basel4.common.dto.ApiResponse;
import com.regvision.basel4.common.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

@WebServlet("/api/audit")
public class AuditTrailServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final AuditService auditService = new AuditServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            String moduleCode = req.getParameter("module");
            String action = req.getParameter("action");
            String search = req.getParameter("search");
            int limit = 200;
            String limitParam = req.getParameter("limit");
            if (limitParam != null && !limitParam.isBlank()) {
                limit = Integer.parseInt(limitParam.trim());
            }
            List<AuditTrail> logs = auditService.searchLogs(moduleCode, action, search, limit);
            JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(logs));
        } catch (Exception e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                ApiResponse.error("Unable to load audit trail: " + e.getMessage()));
        }
    }
}
