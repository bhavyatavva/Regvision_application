package com.regvision.basel4.ingestion.controller;

import com.regvision.basel4.common.dto.ApiResponse;
import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.common.exception.BusinessRuleException;
import com.regvision.basel4.common.exception.DuplicateRecordException;
import com.regvision.basel4.common.exception.ValidationException;
import com.regvision.basel4.common.util.JsonUtil;
import com.regvision.basel4.ingestion.entity.DataFeed;
import com.regvision.basel4.ingestion.entity.DataSubmission;
import com.regvision.basel4.ingestion.entity.IngestionSchedule;
import com.regvision.basel4.ingestion.entity.IngestionScheduleRun;
import com.regvision.basel4.ingestion.entity.SourceSystem;
import com.regvision.basel4.ingestion.service.DataIngestionService;
import com.regvision.basel4.ingestion.serviceimpl.DataIngestionServiceImpl;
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
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/api/ingestion/*")
@MultipartConfig(fileSizeThreshold = 65536, maxFileSize = 10485760, maxRequestSize = 15728640)
public class DataIngestionServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final DataIngestionService ingestionService = new DataIngestionServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getPathInfo() == null ? "/" : req.getPathInfo();
        try {
            if ("/dashboard".equals(path)) {
                String period = req.getParameter("reportingPeriod");
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("summary", ingestionService.getFeedStatusDashboardSummary(period));
                payload.put("sources", ingestionService.listSourceSystems());
                payload.put("feeds", ingestionService.listDataFeeds());
                payload.put("schedules", ingestionService.listAllSchedules());
                payload.put("runs", ingestionService.listRecentRuns(50));
                payload.put("submissions", ingestionService.listSubmissions());
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(payload));
                return;
            }
            if ("/sources".equals(path)) {
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(ingestionService.listSourceSystems()));
                return;
            }
            if ("/feeds".equals(path)) {
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(ingestionService.listDataFeeds()));
                return;
            }
            if ("/schedules".equals(path)) {
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(ingestionService.listAllSchedules()));
                return;
            }
            if ("/runs".equals(path)) {
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(ingestionService.listRecentRuns(50)));
                return;
            }
            if ("/submissions".equals(path)) {
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(ingestionService.listSubmissions()));
                return;
            }
            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("Unknown ingestion endpoint."));
        } catch (Exception e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ApiResponse.error(e.getMessage()));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException, ServletException {
        SessionUser actor = (SessionUser) req.getSession(false).getAttribute(AuthFilter.SESSION_USER_ATTR);
        String path = req.getPathInfo() == null ? "/" : req.getPathInfo();
        try {
            if ("/upload".equals(path)) {
                handleUpload(req, resp, actor);
                return;
            }

            Map<String, Object> body = JsonUtil.readBodyAsMap(req);
            if ("/sources".equals(path)) {
                SourceSystem created = ingestionService.registerSourceSystem(
                    actor,
                    parseLong(body.get("bankId"), 0L),
                    JsonUtil.getString(body, "sourceCode"),
                    JsonUtil.getString(body, "sourceName"),
                    JsonUtil.getString(body, "sourceType"),
                    JsonUtil.getString(body, "submissionChannel"),
                    req.getRemoteAddr()
                );
                JsonUtil.writeJson(resp, HttpServletResponse.SC_CREATED,
                    ApiResponse.success("Source system registered successfully.", created));
                return;
            }
            if ("/feeds".equals(path)) {
                DataFeed created = ingestionService.createDataFeed(
                    actor,
                    parseLong(body.get("sourceId"), 0L),
                    JsonUtil.getString(body, "feedCode"),
                    JsonUtil.getString(body, "feedName"),
                    JsonUtil.getString(body, "feedFormat"),
                    JsonUtil.getString(body, "frequency"),
                    req.getRemoteAddr()
                );
                JsonUtil.writeJson(resp, HttpServletResponse.SC_CREATED,
                    ApiResponse.success("Data feed created successfully.", created));
                return;
            }
            if (path.startsWith("/feeds/") && path.endsWith("/run")) {
                long feedId = Long.parseLong(path.substring("/feeds/".length(), path.length() - "/run".length()));
                IngestionScheduleRun run = ingestionService.triggerManualFeedRun(actor, feedId, req.getRemoteAddr());
                String msg = run.getRunStatus() == IngestionScheduleRun.RunStatus.FAILED
                    ? (run.getErrorMessage() != null ? run.getErrorMessage() : "Feed execution failed.")
                    : "Feed executed successfully.";
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.success(msg, run));
                return;
            }
            if ("/schedules".equals(path)) {
                IngestionSchedule saved = ingestionService.saveOrUpdateSchedule(
                    actor,
                    parseLong(body.get("feedId"), 0L),
                    JsonUtil.getString(body, "scheduleExpression"),
                    JsonUtil.getString(body, "timeZone"),
                    req.getRemoteAddr()
                );
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success("Schedule updated successfully.", saved));
                return;
            }
            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("Unknown ingestion endpoint."));
        } catch (NumberFormatException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error("Invalid numeric ID."));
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
            if (path.startsWith("/sources/") && path.endsWith("/status")) {
                long sourceId = Long.parseLong(path.substring("/sources/".length(), path.length() - "/status".length()));
                SourceSystem updated = ingestionService.toggleSourceSystemStatus(
                    actor, sourceId, JsonUtil.getString(body, "status"), req.getRemoteAddr()
                );
                JsonUtil.writeJson(resp, HttpServletResponse.SC_OK,
                    ApiResponse.success("Source system status updated.", updated));
                return;
            }
            JsonUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND, ApiResponse.error("Unknown ingestion endpoint."));
        } catch (NumberFormatException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error("Invalid source ID."));
        } catch (ValidationException | BusinessRuleException e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_BAD_REQUEST, ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ApiResponse.error(e.getMessage()));
        }
    }

    private void handleUpload(HttpServletRequest req, HttpServletResponse resp, SessionUser actor)
            throws IOException, ServletException {
        String contentType = req.getContentType();
        long feedId = 0L;
        String fileName = null;
        String idempotencyKey = null;
        String submissionType = "INITIAL";
        String reportingPeriod = null;
        byte[] fileBytes = null;

        if (contentType != null && contentType.toLowerCase().startsWith("multipart/form-data")) {
            feedId = parseLong(req.getParameter("feedId"), 0L);
            idempotencyKey = req.getParameter("idempotencyKey");
            submissionType = req.getParameter("submissionType");
            reportingPeriod = req.getParameter("reportingPeriod");
            Part filePart = req.getPart("file");
            if (filePart != null) {
                fileName = filePart.getSubmittedFileName();
                try (InputStream in = filePart.getInputStream()) {
                    fileBytes = in.readAllBytes();
                }
            }
        } else {
            Map<String, Object> body = JsonUtil.readBodyAsMap(req);
            feedId = parseLong(body.get("feedId"), 0L);
            fileName = JsonUtil.getString(body, "fileName");
            idempotencyKey = JsonUtil.getString(body, "idempotencyKey");
            submissionType = JsonUtil.getString(body, "submissionType");
            reportingPeriod = JsonUtil.getString(body, "reportingPeriod");
            String csvContent = JsonUtil.getString(body, "csvContent");
            if (csvContent != null) {
                fileBytes = csvContent.getBytes(StandardCharsets.UTF_8);
            }
        }

        if (feedId <= 0) {
            List<DataFeed> feeds = ingestionService.listDataFeeds();
            if (feeds.isEmpty()) {
                throw new ValidationException("Please register a data feed before uploading files.");
            }
            feedId = feeds.get(0).getFeedId();
        }
        if (fileBytes == null || fileBytes.length == 0) {
            throw new ValidationException("Uploaded CSV file is empty.");
        }

        DataSubmission sub = ingestionService.ingestUploadedFile(
            actor, feedId, idempotencyKey, submissionType,
            fileName != null ? fileName : "upload.csv", reportingPeriod, fileBytes, req.getRemoteAddr()
        );
        JsonUtil.writeJson(resp, HttpServletResponse.SC_CREATED,
            ApiResponse.success("File uploaded and staged for Data Quality validation.", sub));
    }

    private long parseLong(Object raw, long fallback) {
        if (raw == null) return fallback;
        try {
            return Long.parseLong(String.valueOf(raw).replaceAll("\\.0$", ""));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
