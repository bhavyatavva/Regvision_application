package com.regvision.basel4.dashboard.controller;

import com.regvision.basel4.common.dto.ApiResponse;
import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.common.util.JsonUtil;
import com.regvision.basel4.dashboard.service.DashboardService;
import com.regvision.basel4.dashboard.serviceimpl.DashboardServiceImpl;
import com.regvision.basel4.security.AuthFilter;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet("/api/dashboard/*")
public class DashboardServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final DashboardService dashboardService = new DashboardServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser actor = (SessionUser) req.getSession(false).getAttribute(AuthFilter.SESSION_USER_ATTR);
        try {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(dashboardService.getSummary(actor)));
        } catch (Exception e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ApiResponse.error(e.getMessage()));
        }
    }
}
