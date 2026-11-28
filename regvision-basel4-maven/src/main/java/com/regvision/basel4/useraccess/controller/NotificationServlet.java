package com.regvision.basel4.useraccess.controller;

import com.regvision.basel4.common.dto.ApiResponse;
import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.common.util.JsonUtil;
import com.regvision.basel4.security.AuthFilter;
import com.regvision.basel4.useraccess.entity.UserNotification;
import com.regvision.basel4.useraccess.service.UserAccessService;
import com.regvision.basel4.useraccess.serviceimpl.UserAccessServiceImpl;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

@WebServlet("/api/notifications/*")
public class NotificationServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final UserAccessService userService = new UserAccessServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser actor = (SessionUser) req.getSession(false).getAttribute(AuthFilter.SESSION_USER_ATTR);
        try {
            List<UserNotification> items = userService.listNotifications(actor.getUserId());
            JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(items));
        } catch (Exception e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ApiResponse.error(e.getMessage()));
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser actor = (SessionUser) req.getSession(false).getAttribute(AuthFilter.SESSION_USER_ATTR);
        String path = req.getPathInfo();
        if (path == null || !path.endsWith("/read")) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error("Expected /api/notifications/{id}/read"));
            return;
        }
        try {
            String idPart = path.substring(1, path.length() - "/read".length());
            long notificationId = Long.parseLong(idPart);
            boolean updated = userService.markNotificationRead(actor.getUserId(), notificationId);
            JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(updated));
        } catch (NumberFormatException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error("Invalid notification ID."));
        } catch (Exception e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ApiResponse.error(e.getMessage()));
        }
    }
}
