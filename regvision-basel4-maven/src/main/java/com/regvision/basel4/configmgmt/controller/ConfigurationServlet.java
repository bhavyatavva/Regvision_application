package com.regvision.basel4.configmgmt.controller;

import com.regvision.basel4.common.dto.ApiResponse;
import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.common.exception.BusinessRuleException;
import com.regvision.basel4.common.exception.DuplicateRecordException;
import com.regvision.basel4.common.exception.ValidationException;
import com.regvision.basel4.common.util.JsonUtil;
import com.regvision.basel4.configmgmt.entity.PlatformModule;
import com.regvision.basel4.configmgmt.entity.ReportRequest;
import com.regvision.basel4.configmgmt.entity.ReportTemplate;
import com.regvision.basel4.configmgmt.entity.SystemConfiguration;
import com.regvision.basel4.configmgmt.service.ConfigurationService;
import com.regvision.basel4.configmgmt.serviceimpl.ConfigurationServiceImpl;
import com.regvision.basel4.security.AuthFilter;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

@WebServlet("/api/config/*")
public class ConfigurationServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final ConfigurationService configService = new ConfigurationServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getPathInfo() == null ? "/" : req.getPathInfo();
        try {
            if ("/modules".equals(path)) {
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(configService.listModules()));
                return;
            }
            if ("/settings".equals(path)) {
                String moduleCode = req.getParameter("moduleCode");
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(configService.listConfigurations(moduleCode)));
                return;
            }
            if ("/banks".equals(path)) {
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(configService.listBanks()));
                return;
            }
            if ("/codes".equals(path)) {
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(configService.listCodes(req.getParameter("type"))));
                return;
            }
            if ("/risk-metrics".equals(path)) {
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(configService.listRiskMetrics()));
                return;
            }
            if ("/templates".equals(path)) {
                boolean activeOnly = "true".equalsIgnoreCase(req.getParameter("activeOnly"));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(configService.listTemplates(activeOnly)));
                return;
            }
            if (path.startsWith("/templates/") && path.endsWith("/versions")) {
                String code = path.substring("/templates/".length(), path.length() - "/versions".length());
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(configService.listTemplateVersions(code)));
                return;
            }
            if ("/calendar".equals(path)) {
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("requests", configService.listReportRequests());
                payload.put("templates", configService.listTemplates(true));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(payload));
                return;
            }
            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("Unknown configuration endpoint."));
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
            if ("/settings".equals(path)) {
                SystemConfiguration created = configService.createConfiguration(
                    actor,
                    JsonUtil.getString(body, "moduleCode"),
                    JsonUtil.getString(body, "configKey"),
                    JsonUtil.getString(body, "configDescription"),
                    JsonUtil.getString(body, "configValue"),
                    JsonUtil.getString(body, "status"),
                    req.getRemoteAddr()
                );
                JsonUtil.writeJson(resp, HttpServletResponse.SC_CREATED, ApiResponse.success("Configuration added successfully.", created));
                return;
            }
            if ("/templates".equals(path)) {
                ReportTemplate created = configService.createTemplate(
                    actor,
                    JsonUtil.getString(body, "templateCode"),
                    JsonUtil.getString(body, "templateName"),
                    JsonUtil.getString(body, "description"),
                    JsonUtil.getString(body, "templateContent"),
                    JsonUtil.getString(body, "status"),
                    req.getRemoteAddr()
                );
                JsonUtil.writeJson(resp, HttpServletResponse.SC_CREATED, ApiResponse.success("Report template created successfully.", created));
                return;
            }
            if ("/calendar".equals(path)) {
                ReportRequest created = configService.createReportRequest(
                    actor,
                    parseLong(body.get("bankId"), 0L),
                    JsonUtil.getString(body, "reportCode"),
                    JsonUtil.getString(body, "reportName"),
                    JsonUtil.getString(body, "description"),
                    JsonUtil.getString(body, "templateCode"),
                    JsonUtil.getString(body, "templateVersion"),
                    JsonUtil.getString(body, "reportingPeriod"),
                    JsonUtil.getString(body, "frequency"),
                    parseDate(JsonUtil.getString(body, "periodStart")),
                    parseDate(JsonUtil.getString(body, "periodEnd")),
                    parseDate(JsonUtil.getString(body, "dueDate")),
                    JsonUtil.getString(body, "priority"),
                    JsonUtil.getString(body, "instructions"),
                    JsonUtil.getString(body, "statusAction"),
                    req.getRemoteAddr()
                );
                JsonUtil.writeJson(resp, HttpServletResponse.SC_CREATED, ApiResponse.success("Report request saved successfully.", created));
                return;
            }
            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("Unknown configuration endpoint."));
        } catch (ValidationException | BusinessRuleException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error(e.getMessage()));
        } catch (DuplicateRecordException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_CONFLICT, ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ApiResponse.error(e.getMessage()));
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser actor = (SessionUser) req.getSession(false).getAttribute(AuthFilter.SESSION_USER_ATTR);
        String path = req.getPathInfo() == null ? "/" : req.getPathInfo();
        try {
            Map<String, Object> body = JsonUtil.readBodyAsMap(req);
            if (path.startsWith("/modules/")) {
                long id = Long.parseLong(path.substring("/modules/".length()));
                PlatformModule updated = configService.updateModuleStatus(
                    actor, id, JsonUtil.getString(body, "status"), req.getRemoteAddr()
                );
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Module status updated successfully.", updated));
                return;
            }
            if (path.startsWith("/settings/")) {
                long id = Long.parseLong(path.substring("/settings/".length()));
                SystemConfiguration updated = configService.updateConfiguration(
                    actor, id,
                    JsonUtil.getString(body, "moduleCode"),
                    JsonUtil.getString(body, "configDescription"),
                    JsonUtil.getString(body, "configValue"),
                    JsonUtil.getString(body, "status"),
                    req.getRemoteAddr()
                );
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Configuration updated successfully.", updated));
                return;
            }
            if (path.startsWith("/templates/")) {
                long id = Long.parseLong(path.substring("/templates/".length()));
                ReportTemplate updated = configService.updateTemplate(
                    actor, id,
                    JsonUtil.getString(body, "templateName"),
                    JsonUtil.getString(body, "description"),
                    JsonUtil.getString(body, "templateContent"),
                    JsonUtil.getString(body, "status"),
                    req.getRemoteAddr()
                );
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Report template updated successfully.", updated));
                return;
            }
            if (path.startsWith("/calendar/")) {
                long id = Long.parseLong(path.substring("/calendar/".length()));
                ReportRequest updated = configService.updateReportRequest(
                    actor, id,
                    JsonUtil.getString(body, "reportName"),
                    JsonUtil.getString(body, "description"),
                    JsonUtil.getString(body, "templateCode"),
                    JsonUtil.getString(body, "templateVersion"),
                    JsonUtil.getString(body, "reportingPeriod"),
                    JsonUtil.getString(body, "frequency"),
                    parseDate(JsonUtil.getString(body, "periodStart")),
                    parseDate(JsonUtil.getString(body, "periodEnd")),
                    parseDate(JsonUtil.getString(body, "dueDate")),
                    JsonUtil.getString(body, "priority"),
                    JsonUtil.getString(body, "instructions"),
                    JsonUtil.getString(body, "statusAction"),
                    req.getRemoteAddr()
                );
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Report request updated successfully.", updated));
                return;
            }
            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("Unknown configuration endpoint."));
        } catch (NumberFormatException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error("Invalid numeric resource ID."));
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

    private LocalDate parseDate(String raw) {
        if (raw == null || raw.trim().isEmpty()) return null;
        return LocalDate.parse(raw.trim());
    }
}
