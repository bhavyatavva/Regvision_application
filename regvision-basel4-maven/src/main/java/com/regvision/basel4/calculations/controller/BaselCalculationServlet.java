package com.regvision.basel4.calculations.controller;

import com.regvision.basel4.calculations.service.BaselCalculationService;
import com.regvision.basel4.calculations.serviceimpl.BaselCalculationServiceImpl;
import com.regvision.basel4.common.dto.ApiResponse;
import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.common.exception.BusinessRuleException;
import com.regvision.basel4.common.exception.ValidationException;
import com.regvision.basel4.common.util.JsonUtil;
import com.regvision.basel4.security.AuthFilter;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Map;

@WebServlet("/api/calc/*")
public class BaselCalculationServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final BaselCalculationService calculationService = new BaselCalculationServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getPathInfo() == null ? "/" : req.getPathInfo();
        try {
            if ("/readiness".equals(path)) {
                String domain = req.getParameter("domain");
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success(calculationService.listEligibleReadiness(domain)));
                return;
            }
            if ("/".equals(path) || "/results".equals(path) || "/repository".equals(path)) {
                String bank = req.getParameter("bank");
                String type = req.getParameter("type");
                String period = req.getParameter("period");
                String status = req.getParameter("status");
                String search = req.getParameter("search");
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success(calculationService.listRepository(bank, type, period, status, search)));
                return;
            }
            if (path.startsWith("/results/")) {
                long id = Long.parseLong(path.substring("/results/".length()));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success(calculationService.getCalculationDetail(id)));
                return;
            }
            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND,
                ApiResponse.error("Unknown calculation endpoint."));
        } catch (NumberFormatException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error("Invalid calculation ID."));
        } catch (ValidationException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error(e.getMessage()));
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
            Long readinessId = parseNullableLong(body.get("readinessId"));
            String bankName = JsonUtil.getString(body, "bankName");
            if (bankName == null || bankName.trim().isEmpty()) {
                bankName = JsonUtil.getString(body, "bank");
            }
            String reportingPeriod = JsonUtil.getString(body, "reportingPeriod");
            String dateStr = JsonUtil.getString(body, "businessDate");
            LocalDate businessDate = (dateStr != null && !dateStr.trim().isEmpty()) ? LocalDate.parse(dateStr.trim()) : null;
            String rerunReason = JsonUtil.getString(body, "rerunReason");
            String ip = req.getRemoteAddr();

            if ("/rwa".equals(path)) {
                Map<String, Object> res = calculationService.runRwaCalculation(actor, readinessId, bankName, reportingPeriod, businessDate, rerunReason, ip);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("RWA calculation completed and persisted.", res));
                return;
            }
            if ("/liquidity".equals(path)) {
                Map<String, Object> res = calculationService.runLiquidityCalculation(actor, readinessId, bankName, reportingPeriod, businessDate, rerunReason, ip);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Liquidity calculation completed and persisted.", res));
                return;
            }
            if ("/capital".equals(path)) {
                Map<String, Object> res = calculationService.runCapitalCalculation(actor, readinessId, bankName, reportingPeriod, businessDate, rerunReason, ip);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Capital calculation completed and persisted.", res));
                return;
            }
            if ("/leverage".equals(path)) {
                Map<String, Object> res = calculationService.runLeverageCalculation(actor, readinessId, bankName, reportingPeriod, businessDate, rerunReason, ip);
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Leverage calculation completed and persisted.", res));
                return;
            }
            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("Unknown calculation endpoint."));
        } catch (ValidationException | BusinessRuleException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ApiResponse.error(e.getMessage()));
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser actor = (SessionUser) req.getSession(false).getAttribute(AuthFilter.SESSION_USER_ATTR);
        String path = req.getPathInfo() == null ? "/" : req.getPathInfo();
        try {
            if (path.startsWith("/results/")) {
                long id = Long.parseLong(path.substring("/results/".length()));
                calculationService.deleteCalculation(actor, id, req.getRemoteAddr());
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Calculation #" + id + " deleted.", id));
                return;
            }
            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("Unknown calculation delete endpoint."));
        } catch (NumberFormatException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error("Invalid calculation ID."));
        } catch (ValidationException | BusinessRuleException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ApiResponse.error(e.getMessage()));
        }
    }

    private Long parseNullableLong(Object raw) {
        if (raw == null) return null;
        String text = String.valueOf(raw).trim();
        if (text.isEmpty() || "null".equalsIgnoreCase(text)) return null;
        if (raw instanceof Number) {
            long val = ((Number) raw).longValue();
            return val > 0 ? val : null;
        }
        long val = Long.parseLong(text);
        return val > 0 ? val : null;
    }
}
