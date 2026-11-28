package com.regvision.basel4.useraccess.controller;

import com.regvision.basel4.common.dto.ApiResponse;
import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.common.exception.BusinessRuleException;
import com.regvision.basel4.common.exception.DuplicateRecordException;
import com.regvision.basel4.common.exception.ValidationException;
import com.regvision.basel4.common.util.JsonUtil;
import com.regvision.basel4.security.AuthFilter;
import com.regvision.basel4.useraccess.entity.User;
import com.regvision.basel4.useraccess.service.UserAccessService;
import com.regvision.basel4.useraccess.serviceimpl.UserAccessServiceImpl;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@WebServlet("/api/users/*")
public class UserServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final UserAccessService userService = new UserAccessServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            List<User> users = userService.listUsers();
            JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(users));
        } catch (Exception e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ApiResponse.error(e.getMessage()));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser actor = (SessionUser) req.getSession(false).getAttribute(AuthFilter.SESSION_USER_ATTR);
        try {
            Map<String, Object> body = JsonUtil.readBodyAsMap(req);
            User created = userService.createUser(
                actor,
                JsonUtil.getString(body, "username"),
                JsonUtil.getString(body, "fullName"),
                JsonUtil.getString(body, "role"),
                JsonUtil.getString(body, "status"),
                req.getRemoteAddr()
            );
            JsonUtil.writeJson(resp, HttpServletResponse.SC_CREATED, ApiResponse.success("User added successfully.", created));
        } catch (ValidationException e) {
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
        String path = req.getPathInfo();
        if (path == null || path.length() <= 1) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error("User ID is required in URL path."));
            return;
        }
        try {
            long userId = Long.parseLong(path.substring(1));
            Map<String, Object> body = JsonUtil.readBodyAsMap(req);
            User updated = userService.updateUser(
                actor,
                userId,
                JsonUtil.getString(body, "fullName"),
                JsonUtil.getString(body, "status"),
                req.getRemoteAddr()
            );
            JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("User updated successfully.", updated));
        } catch (NumberFormatException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error("Invalid user ID."));
        } catch (ValidationException | BusinessRuleException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ApiResponse.error(e.getMessage()));
        }
    }
}
