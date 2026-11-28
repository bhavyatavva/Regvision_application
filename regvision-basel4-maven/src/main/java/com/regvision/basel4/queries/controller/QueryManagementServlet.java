package com.regvision.basel4.queries.controller;

import com.regvision.basel4.common.dto.ApiResponse;
import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.common.exception.BusinessRuleException;
import com.regvision.basel4.common.exception.ValidationException;
import com.regvision.basel4.common.util.JsonUtil;
import com.regvision.basel4.queries.service.QueryService;
import com.regvision.basel4.queries.serviceimpl.QueryServiceImpl;
import com.regvision.basel4.reconciliation.entity.EvidenceDocument;
import com.regvision.basel4.security.AuthFilter;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

@WebServlet("/api/queries/*")
@MultipartConfig(maxFileSize = 15 * 1024 * 1024, maxRequestSize = 20 * 1024 * 1024)
public class QueryManagementServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final QueryService queryService = new QueryServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser actor = (SessionUser) req.getSession(false).getAttribute(AuthFilter.SESSION_USER_ATTR);
        String path = req.getPathInfo() == null ? "" : req.getPathInfo();
        try {
            if ("/options".equals(path)) {
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(queryService.getOptions(actor)));
                return;
            }
            if ("".equals(path) || "/".equals(path)) {
                Map<String, Object> data = queryService.listQueries(
                    req.getParameter("status"),
                    req.getParameter("priority"),
                    req.getParameter("search")
                );
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(data));
                return;
            }
            if (path.matches("^/attachments/\\d+/download$")) {
                long evidenceId = Long.parseLong(path.substring("/attachments/".length(), path.length() - "/download".length()));
                EvidenceDocument doc = queryService.getAttachmentForDownload(evidenceId);
                Path filePath = Path.of(doc.getFilePath());
                if (!Files.exists(filePath)) {
                    JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("Attachment file is no longer present on storage."));
                    return;
                }
                resp.setStatus(HttpServletResponse.SC_OK);
                resp.setContentType(doc.getMimeType() != null ? doc.getMimeType() : "application/octet-stream");
                resp.setHeader("Content-Disposition", "attachment; filename=\"" + doc.getDocumentName() + "\"");
                Files.copy(filePath, resp.getOutputStream());
                resp.getOutputStream().flush();
                return;
            }
            if (path.matches("^/\\d+$")) {
                long queryId = Long.parseLong(path.substring(1));
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(queryService.getQueryDetail(queryId)));
                return;
            }
            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("Unknown queries endpoint."));
        } catch (ValidationException | NumberFormatException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error(e.getMessage()));
        } catch (BusinessRuleException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_FORBIDDEN, ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ApiResponse.error(e.getMessage()));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException, ServletException {
        SessionUser actor = (SessionUser) req.getSession(false).getAttribute(AuthFilter.SESSION_USER_ATTR);
        String path = req.getPathInfo() == null ? "" : req.getPathInfo();
        String contentType = req.getContentType() == null ? "" : req.getContentType().toLowerCase();

        try {
            if ("".equals(path) || "/".equals(path)) {
                if (contentType.startsWith("multipart/form-data")) {
                    Long reportId = toOptionalLong(req.getParameter("reportId"));
                    String reportName = req.getParameter("reportName");
                    Long assignedToUserId = toOptionalLong(req.getParameter("assignedToUserId"));
                    String assignedTo = req.getParameter("assignedTo");
                    String priority = req.getParameter("priority");
                    String description = req.getParameter("description");
                    Part filePart = safePart(req, "file");
                    String fileName = filePart != null ? filePart.getSubmittedFileName() : null;
                    String mime = filePart != null ? filePart.getContentType() : null;
                    long size = filePart != null ? filePart.getSize() : 0L;
                    try (InputStream stream = (filePart != null && size > 0) ? filePart.getInputStream() : null) {
                        Map<String, Object> created = queryService.createQuery(
                            actor, reportId, reportName, assignedToUserId, assignedTo,
                            priority, description, fileName, mime, size, stream, req.getRemoteAddr()
                        );
                        JsonUtil.writeJson(resp, HttpServletResponse.SC_CREATED, ApiResponse.success("Query created successfully.", created));
                    }
                } else {
                    Map<String, Object> body = JsonUtil.fromJsonMap(req.getReader());
                    Map<String, Object> created = queryService.createQuery(
                        actor,
                        toOptionalLong(body.get("reportId")),
                        str(body.get("reportName")),
                        toOptionalLong(body.get("assignedToUserId")),
                        str(body.get("assignedTo")),
                        str(body.get("priority")),
                        str(body.get("description")),
                        null, null, 0L, null, req.getRemoteAddr()
                    );
                    JsonUtil.writeJson(resp, HttpServletResponse.SC_CREATED, ApiResponse.success("Query created successfully.", created));
                }
                return;
            }

            if (path.matches("^/\\d+/respond$")) {
                long queryId = Long.parseLong(path.substring(1, path.length() - "/respond".length()));
                if (contentType.startsWith("multipart/form-data")) {
                    Part filePart = safePart(req, "file");
                    String fileName = filePart != null ? filePart.getSubmittedFileName() : null;
                    String mime = filePart != null ? filePart.getContentType() : null;
                    long size = filePart != null ? filePart.getSize() : 0L;
                    try (InputStream stream = (filePart != null && size > 0) ? filePart.getInputStream() : null) {
                        Map<String, Object> updated = queryService.addResponse(
                            actor, queryId,
                            req.getParameter("responseText"),
                            req.getParameter("responseType"),
                            req.getParameter("decision"),
                            req.getParameter("status"),
                            fileName, mime, size, stream, req.getRemoteAddr()
                        );
                        JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Query response recorded.", updated));
                    }
                } else {
                    Map<String, Object> body = JsonUtil.fromJsonMap(req.getReader());
                    Map<String, Object> updated = queryService.addResponse(
                        actor, queryId,
                        str(body.get("responseText")),
                        str(body.get("responseType")),
                        str(body.get("decision")),
                        str(body.get("status")),
                        null, null, 0L, null, req.getRemoteAddr()
                    );
                    JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Query response recorded.", updated));
                }
                return;
            }

            if (path.matches("^/\\d+/status$")) {
                long queryId = Long.parseLong(path.substring(1, path.length() - "/status".length()));
                Map<String, Object> body = JsonUtil.fromJsonMap(req.getReader());
                Map<String, Object> updated = queryService.updateStatus(
                    actor, queryId, str(body.get("status")), str(body.get("resolutionSummary")), req.getRemoteAddr()
                );
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success("Query status updated.", updated));
                return;
            }

            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("Unknown query endpoint."));
        } catch (ValidationException | NumberFormatException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error(e.getMessage()));
        } catch (BusinessRuleException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_CONFLICT, ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ApiResponse.error(e.getMessage()));
        }
    }

    private Part safePart(HttpServletRequest req, String name) {
        try {
            return req.getPart(name);
        } catch (Exception ignored) {
            return null;
        }
    }

    private Long toOptionalLong(Object val) {
        if (val == null) return null;
        if (val instanceof Number) return ((Number) val).longValue();
        String s = String.valueOf(val).trim();
        if (s.isEmpty()) return null;
        return Long.parseLong(s);
    }

    private String str(Object val) {
        return val == null ? null : String.valueOf(val);
    }
}
