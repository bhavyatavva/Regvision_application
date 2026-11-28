package com.regvision.basel4.security;

import com.regvision.basel4.common.dto.ApiResponse;
import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.common.util.JsonUtil;
import com.regvision.basel4.useraccess.service.AuthService;
import com.regvision.basel4.useraccess.serviceimpl.AuthServiceImpl;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

@WebFilter("/api/*")
public class AuthFilter implements Filter {
    public static final String SESSION_USER_ATTR = "REGVISION_SESSION_USER";

    private final AuthService authService = new AuthServiceImpl();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String path = req.getServletPath() + (req.getPathInfo() == null ? "" : req.getPathInfo());
        if ("/api/auth/login".equals(path) || "/api/auth/session".equals(path) || "/api/auth/logout".equals(path)) {
            chain.doFilter(request, response);
            return;
        }

        HttpSession httpSession = req.getSession(false);
        SessionUser user = httpSession == null ? null : (SessionUser) httpSession.getAttribute(SESSION_USER_ATTR);

        if (user == null) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_UNAUTHORIZED,
                ApiResponse.error("Authentication required. Please sign in."));
            return;
        }

        if (!authService.validateAndTouchSession(user.getDbSessionId())) {
            httpSession.invalidate();
            JsonUtil.writeJson(resp, HttpServletResponse.SC_UNAUTHORIZED,
                ApiResponse.error("Your session expired. Please sign in again."));
            return;
        }

        PermissionMatrix.Action requiredAction = resolveAction(req.getMethod());
        if (!isAuthorized(user.getRoleCode(), path, req.getMethod(), requiredAction)) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_FORBIDDEN,
                ApiResponse.error("You do not have permission to perform this action."));
            return;
        }

        chain.doFilter(request, response);
    }

    private boolean isAuthorized(String roleCode, String fullPath, String method, PermissionMatrix.Action requiredAction) {
        if (fullPath == null) return true;
        if (fullPath.startsWith("/api/dashboard") || fullPath.startsWith("/api/notifications")) {
            return true;
        }
        if (fullPath.startsWith("/api/reports")) {
            if ("GET".equalsIgnoreCase(method)) {
                return hasAny(roleCode, PermissionMatrix.Action.READ,
                    "generate-report", "manage-reports", "reporting-dashboard", "view-reports", "raise-query");
            }
            if ("/api/reports/generate".equals(fullPath)) {
                return PermissionMatrix.hasPermission(roleCode, "generate-report", PermissionMatrix.Action.CREATE);
            }
            if (fullPath.endsWith("/submit")) {
                return hasAny(roleCode, PermissionMatrix.Action.UPDATE, "generate-report", "manage-reports");
            }
            return PermissionMatrix.hasPermission(roleCode, "manage-reports", PermissionMatrix.Action.UPDATE);
        }
        if (fullPath.startsWith("/api/workflow")) {
            if ("GET".equalsIgnoreCase(method)) {
                return hasAny(roleCode, PermissionMatrix.Action.READ,
                    "reporting-dashboard", "manage-reports", "generate-report");
            }
            if ("/api/workflow/initiate".equals(fullPath) || fullPath.endsWith("/resubmit")) {
                return hasAny(roleCode, PermissionMatrix.Action.UPDATE, "generate-report", "manage-reports");
            }
            return PermissionMatrix.hasPermission(roleCode, "manage-reports", PermissionMatrix.Action.UPDATE);
        }
        if (fullPath.startsWith("/api/queries")) {
            if ("GET".equalsIgnoreCase(method)) {
                return hasAny(roleCode, PermissionMatrix.Action.READ, "raise-query", "manage-query");
            }
            if ("/api/queries".equals(fullPath) || "/api/queries/".equals(fullPath)) {
                return PermissionMatrix.hasPermission(roleCode, "raise-query", PermissionMatrix.Action.CREATE)
                    || PermissionMatrix.hasPermission(roleCode, "manage-query", PermissionMatrix.Action.UPDATE);
            }
            return hasAny(roleCode, PermissionMatrix.Action.UPDATE, "manage-query", "raise-query");
        }

        String resource = resolveResource(fullPath);
        return resource == null || PermissionMatrix.hasPermission(roleCode, resource, requiredAction);
    }

    private boolean hasAny(String roleCode, PermissionMatrix.Action action, String... resources) {
        for (String res : resources) {
            if (PermissionMatrix.hasPermission(roleCode, res, action)) {
                return true;
            }
        }
        return false;
    }

    private PermissionMatrix.Action resolveAction(String method) {
        if ("POST".equalsIgnoreCase(method)) return PermissionMatrix.Action.CREATE;
        if ("PUT".equalsIgnoreCase(method) || "PATCH".equalsIgnoreCase(method) || "DELETE".equalsIgnoreCase(method)) {
            return PermissionMatrix.Action.UPDATE;
        }
        return PermissionMatrix.Action.READ;
    }

    private String resolveResource(String fullPath) {
        if (fullPath == null) return null;
        if (fullPath.startsWith("/api/users")) return "manage-user";
        if (fullPath.startsWith("/api/roles")) return "manage-role";
        if (fullPath.startsWith("/api/audit")) return "audit-trail";

        if (fullPath.startsWith("/api/config/modules")) return "module";
        if (fullPath.startsWith("/api/config/settings")) return "system-configuration";
        if (fullPath.startsWith("/api/config/templates")) return "report-templates";
        if (fullPath.startsWith("/api/config/calendar")) return "reporting-calendar";
        if (fullPath.startsWith("/api/config/")) return null; // banks, codes, risk-metrics readable by authenticated users

        if (fullPath.startsWith("/api/ingestion/sources")) return "data-ingestion";
        if (fullPath.startsWith("/api/ingestion/feeds") && fullPath.endsWith("/run")) return "feed-monitoring";
        if (fullPath.startsWith("/api/ingestion/feeds")) return "feed-management";
        if (fullPath.startsWith("/api/ingestion/schedules")) return "scheduled-ingestion";
        if (fullPath.startsWith("/api/ingestion/upload")) return "file-upload";
        if (fullPath.startsWith("/api/ingestion/runs") || fullPath.startsWith("/api/ingestion/submissions")) return "feed-monitoring";
        if (fullPath.startsWith("/api/ingestion/dashboard")) return "feed-dashboard";

        if (fullPath.startsWith("/api/dq/operations-center")) return "operations-center";
        if (fullPath.startsWith("/api/dq/files")) return "file-intake-center";
        if (fullPath.startsWith("/api/dq/rules") || fullPath.startsWith("/api/dq/runs")) return "validation-results";
        if (fullPath.startsWith("/api/dq/issues")) return "issue-workbench";
        if (fullPath.startsWith("/api/dq/revalidations")) return "revalidation-center";
        if (fullPath.startsWith("/api/dq/readiness")) return "reporting-readiness";

        if (fullPath.startsWith("/api/calc/rwa")) return "rwa-calculation";
        if (fullPath.startsWith("/api/calc/liquidity")) return "liquidity-calculation";
        if (fullPath.startsWith("/api/calc/capital")) return "capital-calculation";
        if (fullPath.startsWith("/api/calc/leverage")) return "leverage-calculation";
        if (fullPath.startsWith("/api/calc/readiness")) return "rwa-calculation";
        if (fullPath.startsWith("/api/calc")) return "calculation-repository";

        if (fullPath.startsWith("/api/reconciliation/risk")) return "risk-reconciliation";
        if (fullPath.startsWith("/api/reconciliation/variance")) return "variance-analysis";
        if (fullPath.startsWith("/api/reconciliation/exceptions")) return "exception-management";
        if (fullPath.startsWith("/api/reconciliation/investigations") || fullPath.startsWith("/api/reconciliation/root-causes")) return "investigation";
        if (fullPath.startsWith("/api/reconciliation/evidence")) return "evidence-repository";
        if (fullPath.startsWith("/api/reconciliation/approvals")) return "approval-closure";
        if (fullPath.startsWith("/api/reconciliation/audit-logs")) return "reconciliation-audit-logs";
        if (fullPath.startsWith("/api/reconciliation/users")) return "exception-management";

        return null; // /api/auth/*, /api/notifications/* open to authenticated user
    }
}
