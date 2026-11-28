package com.regvision.basel4.useraccess.controller;

import com.regvision.basel4.common.dto.ApiResponse;
import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.common.exception.BusinessRuleException;
import com.regvision.basel4.common.exception.ValidationException;
import com.regvision.basel4.common.util.JsonUtil;
import com.regvision.basel4.security.AuthFilter;
import com.regvision.basel4.useraccess.entity.Role;
import com.regvision.basel4.useraccess.service.UserAccessService;
import com.regvision.basel4.useraccess.serviceimpl.UserAccessServiceImpl;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@WebServlet("/api/roles/*")
public class RoleServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final UserAccessService userService = new UserAccessServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            List<Role> roles = userService.listRoles();
            JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(roles));
        } catch (Exception e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ApiResponse.error(e.getMessage()));
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser actor = (SessionUser) req.getSession(false).getAttribute(AuthFilter.SESSION_USER_ATTR);
        String path = req.getPathInfo();
        if (path == null || path.length() <= 1) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error("Role code is required in URL path."));
            return;
        }
        try {
            String roleCode = path.substring(1);
            Map<String, Object> body = JsonUtil.readBodyAsMap(req);
            Role updated = userService.updateRole(
                actor,
                roleCode,
                JsonUtil.getString(body, "description"),
                JsonUtil.getString(body, "status"),
                req.getRemoteAddr()
            );
            JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Role updated successfully.", updated));
        } catch (ValidationException | BusinessRuleException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ApiResponse.error(e.getMessage()));
        }
    }
}
