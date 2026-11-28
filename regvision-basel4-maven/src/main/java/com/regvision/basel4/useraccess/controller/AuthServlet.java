package com.regvision.basel4.useraccess.controller;

import com.regvision.basel4.common.dto.ApiResponse;
import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.common.exception.BusinessRuleException;
import com.regvision.basel4.common.exception.UnauthorizedException;
import com.regvision.basel4.common.exception.ValidationException;
import com.regvision.basel4.common.util.JsonUtil;
import com.regvision.basel4.security.AuthFilter;
import com.regvision.basel4.useraccess.service.AuthService;
import com.regvision.basel4.useraccess.serviceimpl.AuthServiceImpl;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Map;

@WebServlet("/api/auth/*")
public class AuthServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final AuthService authService = new AuthServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getPathInfo();
        if ("/session".equals(path)) {
            HttpSession sess = req.getSession(false);
            SessionUser user = sess == null ? null : (SessionUser) sess.getAttribute(AuthFilter.SESSION_USER_ATTR);
            if (user == null || !authService.validateAndTouchSession(user.getDbSessionId())) {
                if (sess != null) sess.invalidate();
                JsonUtil.writeJson(resp, HttpServletResponse.SC_UNAUTHORIZED, ApiResponse.error("No active session."));
                return;
            }
            JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(user));
            return;
        }
        JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("Unknown auth endpoint."));
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getPathInfo();
        String ip = req.getRemoteAddr();
        try {
            if ("/login".equals(path)) {
                Map<String, Object> body = JsonUtil.readBodyAsMap(req);
                String employeeId = JsonUtil.getString(body, "employeeId");
                String password = JsonUtil.getString(body, "password");
                SessionUser user = authService.login(employeeId, password, ip, req.getHeader("User-Agent"));

                HttpSession oldSession = req.getSession(false);
                if (oldSession != null) oldSession.invalidate();
                HttpSession newSession = req.getSession(true);
                newSession.setMaxInactiveInterval(user.getSessionTimeoutMinutes() * 60);
                newSession.setAttribute(AuthFilter.SESSION_USER_ATTR, user);

                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Login successful.", user));
                return;
            }
            if ("/logout".equals(path)) {
                HttpSession sess = req.getSession(false);
                SessionUser user = sess == null ? null : (SessionUser) sess.getAttribute(AuthFilter.SESSION_USER_ATTR);
                if (user != null) {
                    authService.logout(user, ip);
                }
                if (sess != null) sess.invalidate();
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Signed out.", null));
                return;
            }
            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("Unknown auth endpoint."));
        } catch (ValidationException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error(e.getMessage()));
        } catch (UnauthorizedException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_UNAUTHORIZED, ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ApiResponse.error("Authentication error: " + e.getMessage()));
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getPathInfo();
        HttpSession sess = req.getSession(false);
        SessionUser actor = sess == null ? null : (SessionUser) sess.getAttribute(AuthFilter.SESSION_USER_ATTR);
        if (actor == null) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_UNAUTHORIZED, ApiResponse.error("Authentication required."));
            return;
        }
        String ip = req.getRemoteAddr();
        try {
            Map<String, Object> body = JsonUtil.readBodyAsMap(req);
            if ("/profile".equals(path)) {
                SessionUser updated = authService.updateProfile(
                    actor,
                    JsonUtil.getString(body, "name"),
                    JsonUtil.getString(body, "phone"),
                    JsonUtil.getString(body, "photo"),
                    ip
                );
                sess.setAttribute(AuthFilter.SESSION_USER_ATTR, updated);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Profile updated.", updated));
                return;
            }
            if ("/password".equals(path)) {
                authService.changePassword(
                    actor,
                    JsonUtil.getString(body, "currentPassword"),
                    JsonUtil.getString(body, "newPassword"),
                    JsonUtil.getString(body, "confirmPassword"),
                    ip
                );
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Password updated.", null));
                return;
            }
            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("Unknown auth endpoint."));
        } catch (ValidationException | BusinessRuleException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ApiResponse.error("Update failed: " + e.getMessage()));
        }
    }
}
