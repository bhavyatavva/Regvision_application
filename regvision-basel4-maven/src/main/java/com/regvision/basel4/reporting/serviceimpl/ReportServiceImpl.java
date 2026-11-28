package com.regvision.basel4.reporting.serviceimpl;

import com.regvision.basel4.audit.service.AuditService;
import com.regvision.basel4.audit.serviceimpl.AuditServiceImpl;
import com.regvision.basel4.calculations.dao.CalculationResultDAO;
import com.regvision.basel4.calculations.dao.CapitalResultDAO;
import com.regvision.basel4.calculations.dao.LeverageResultDAO;
import com.regvision.basel4.calculations.dao.LiquidityResultDAO;
import com.regvision.basel4.calculations.dao.RwaResultDAO;
import com.regvision.basel4.calculations.daoimpl.CalculationResultDAOImpl;
import com.regvision.basel4.calculations.daoimpl.CapitalResultDAOImpl;
import com.regvision.basel4.calculations.daoimpl.LeverageResultDAOImpl;
import com.regvision.basel4.calculations.daoimpl.LiquidityResultDAOImpl;
import com.regvision.basel4.calculations.daoimpl.RwaResultDAOImpl;
import com.regvision.basel4.calculations.entity.CalculationResult;
import com.regvision.basel4.calculations.entity.CapitalResult;
import com.regvision.basel4.calculations.entity.LeverageResult;
import com.regvision.basel4.calculations.entity.LiquidityResult;
import com.regvision.basel4.calculations.entity.RwaResult;
import com.regvision.basel4.calculations.service.BaselCalculationService;
import com.regvision.basel4.calculations.serviceimpl.BaselCalculationServiceImpl;
import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.common.exception.BusinessRuleException;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.common.exception.ValidationException;
import com.regvision.basel4.common.util.ChecksumUtil;
import com.regvision.basel4.common.util.JsonUtil;
import com.regvision.basel4.configmgmt.dao.BankDAO;
import com.regvision.basel4.configmgmt.dao.ReportRequestDAO;
import com.regvision.basel4.configmgmt.dao.ReportTemplateDAO;
import com.regvision.basel4.configmgmt.daoimpl.BankDAOImpl;
import com.regvision.basel4.configmgmt.daoimpl.ReportRequestDAOImpl;
import com.regvision.basel4.configmgmt.daoimpl.ReportTemplateDAOImpl;
import com.regvision.basel4.configmgmt.entity.Bank;
import com.regvision.basel4.configmgmt.entity.ReportRequest;
import com.regvision.basel4.configmgmt.entity.ReportTemplate;
import com.regvision.basel4.reporting.dao.ReportAccessAssignmentDAO;
import com.regvision.basel4.reporting.dao.ReportDAO;
import com.regvision.basel4.reporting.dao.ReportDetailDAO;
import com.regvision.basel4.reporting.dao.ReportExportDAO;
import com.regvision.basel4.reporting.daoimpl.ReportAccessAssignmentDAOImpl;
import com.regvision.basel4.reporting.daoimpl.ReportDAOImpl;
import com.regvision.basel4.reporting.daoimpl.ReportDetailDAOImpl;
import com.regvision.basel4.reporting.daoimpl.ReportExportDAOImpl;
import com.regvision.basel4.reporting.entity.Report;
import com.regvision.basel4.reporting.entity.ReportAccessAssignment;
import com.regvision.basel4.reporting.entity.ReportDetail;
import com.regvision.basel4.reporting.entity.ReportExport;
import com.regvision.basel4.reporting.service.ReportService;
import com.regvision.basel4.useraccess.dao.UserDAO;
import com.regvision.basel4.useraccess.dao.UserNotificationDAO;
import com.regvision.basel4.useraccess.daoimpl.UserDAOImpl;
import com.regvision.basel4.useraccess.daoimpl.UserNotificationDAOImpl;
import com.regvision.basel4.useraccess.entity.User;
import com.regvision.basel4.useraccess.entity.UserNotification;
import com.regvision.basel4.workflow.dao.WorkflowInstanceDAO;
import com.regvision.basel4.workflow.daoimpl.WorkflowInstanceDAOImpl;
import com.regvision.basel4.workflow.entity.WorkflowInstance;
import com.regvision.basel4.workflow.service.WorkflowService;
import com.regvision.basel4.workflow.serviceimpl.WorkflowServiceImpl;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class ReportServiceImpl implements ReportService {
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm");
    private static final Path EXPORT_DIR = Path.of(System.getProperty("java.io.tmpdir"), "regvision-basel4-exports");

    private final ReportDAO reportDAO = new ReportDAOImpl();
    private final ReportDetailDAO detailDAO = new ReportDetailDAOImpl();
    private final ReportExportDAO exportDAO = new ReportExportDAOImpl();
    private final ReportAccessAssignmentDAO accessDAO = new ReportAccessAssignmentDAOImpl();
    private final ReportRequestDAO requestDAO = new ReportRequestDAOImpl();
    private final ReportTemplateDAO templateDAO = new ReportTemplateDAOImpl();
    private final BankDAO bankDAO = new BankDAOImpl();
    private final CalculationResultDAO calcDAO = new CalculationResultDAOImpl();
    private final RwaResultDAO rwaDAO = new RwaResultDAOImpl();
    private final LiquidityResultDAO liquidityDAO = new LiquidityResultDAOImpl();
    private final CapitalResultDAO capitalDAO = new CapitalResultDAOImpl();
    private final LeverageResultDAO leverageDAO = new LeverageResultDAOImpl();
    private final BaselCalculationService calculationService = new BaselCalculationServiceImpl();
    private final WorkflowInstanceDAO workflowInstanceDAO = new WorkflowInstanceDAOImpl();
    private final WorkflowService workflowService = new WorkflowServiceImpl();
    private final UserDAO userDAO = new UserDAOImpl();
    private final UserNotificationDAO notificationDAO = new UserNotificationDAOImpl();
    private final AuditService auditService = new AuditServiceImpl();

    @Override
    public Map<String, Object> getGenerationOptions(SessionUser actor) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("reportRequests", requestDAO.findAll());
        out.put("templates", templateDAO.findAllActive());
        out.put("banks", bankDAO.findAllActive());
        out.put("calculations", calculationService.listRepository(null, null, null, null, null));
        return out;
    }

    @Override
    public Map<String, Object> listReports(SessionUser actor, String status, String bankName, String period, String search, boolean viewOnly) {
        boolean isRegulatorViewer = actor != null && "rr".equalsIgnoreCase(actor.getRoleCode());
        boolean publishedOnly = viewOnly || isRegulatorViewer;

        List<Report> raw = reportDAO.findAll(status, bankName, period, search, publishedOnly);
        List<Report> visible = new ArrayList<>();
        for (Report r : raw) {
            if (isRegulatorViewer && !accessDAO.hasActiveAccess(r.getReportId(), actor.getUserId())) {
                // Allow visibility to PUBLISHED reports in portal even before explicit access row if bank matches
                if (!"PUBLISHED".equals(r.getReportStatus())) {
                    continue;
                }
            }
            visible.add(r);
        }

        List<Map<String, Object>> reportDtos = new ArrayList<>(visible.size());
        int draftCount = 0;
        int inProgressCount = 0;
        int publishedCount = 0;
        int approvedCount = 0;
        int rejectedCount = 0;
        int calcRecordCount = 0;

        for (Report r : visible) {
            reportDtos.add(toReportSummaryDto(r));
            String st = r.getReportStatus();
            if ("DRAFT".equals(st) || "GENERATED".equals(st)) draftCount++;
            else if ("IN_REVIEW".equals(st) || "REWORK_REQUIRED".equals(st)) inProgressCount++;
            else if ("PUBLISHED".equals(st)) publishedCount++;
            else if ("APPROVED".equals(st)) approvedCount++;
            else if ("REJECTED".equals(st) || "FAILED".equals(st)) rejectedCount++;
            calcRecordCount += r.getTotalRecords();
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("total", visible.size());
        summary.put("draft", draftCount);
        summary.put("inProgress", inProgressCount);
        summary.put("approved", approvedCount);
        summary.put("published", publishedCount);
        summary.put("rejected", rejectedCount);
        summary.put("calculationRecords", calcRecordCount);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("reports", reportDtos);
        out.put("summary", summary);
        return out;
    }

    @Override
    public Map<String, Object> getReportDetail(SessionUser actor, long reportId) {
        Report r = reportDAO.findById(reportId)
            .orElseThrow(() -> new ValidationException("Report #" + reportId + " not found."));
        if (actor != null && "rr".equalsIgnoreCase(actor.getRoleCode()) && !"PUBLISHED".equals(r.getReportStatus())) {
            throw new BusinessRuleException("Supervisory reviewers can only inspect PUBLISHED reports.");
        }

        List<ReportDetail> details = detailDAO.findByReportId(reportId);
        List<Report> versions = reportDAO.findVersions(r.getReportRequestId(), r.getReportingPeriod(), r.getBusinessDate());
        List<ReportExport> exports = exportDAO.findByReportId(reportId);
        List<ReportAccessAssignment> access = accessDAO.findByReportId(reportId);
        Optional<ReportTemplate> templateOpt = templateDAO.findByCode(r.getTemplateCode());

        Map<String, Object> dto = toReportSummaryDto(r);
        dto.put("details", details);
        dto.put("versions", toVersionDtos(versions));
        dto.put("exports", exports);
        dto.put("accessAssignments", access);
        dto.put("templateName", templateOpt.map(ReportTemplate::getTemplateName).orElse(r.getTemplateCode()));
        dto.put("templateContent", templateOpt.map(ReportTemplate::getTemplateContent).orElse(""));

        Optional<WorkflowInstance> wiOpt = workflowInstanceDAO.findAll().stream()
            .filter(w -> w.getReportRequestId() == r.getReportRequestId())
            .findFirst();
        if (wiOpt.isPresent()) {
            dto.put("workflowInstance", workflowService.getInstanceDetail(wiOpt.get().getWorkflowInstanceId()));
        }
        return dto;
    }

    @Override
    public Map<String, Object> generateReport(SessionUser actor, List<Long> calculationIds, Long reportRequestId,
                                              String bankName, String reportName, String reportType,
                                              String reportingPeriod, LocalDate businessDate,
                                              String regenerationReason, boolean submitWorkflow, String ip) {
        if (calculationIds == null || calculationIds.isEmpty()) {
            throw new ValidationException("Select at least one completed calculation record to generate a report.");
        }

        List<CalculationResult> selectedCalcs = new ArrayList<>();
        for (Long cid : new LinkedHashSet<>(calculationIds)) {
            if (cid == null) continue;
            CalculationResult c = calcDAO.findById(cid)
                .orElseThrow(() -> new ValidationException("Calculation #" + cid + " not found."));
            if (c.getStatus() != CalculationResult.Status.COMPLETED && c.getStatus() != CalculationResult.Status.SUCCESS) {
                throw new BusinessRuleException("Calculation #" + cid + " is " + c.getStatus() + "; only completed calculations can be included in regulatory reports.");
            }
            selectedCalcs.add(c);
        }
        if (selectedCalcs.isEmpty()) {
            throw new ValidationException("No valid calculation IDs provided.");
        }

        CalculationResult primaryCalc = selectedCalcs.get(0);
        String resolvedBankName = nonEmpty(bankName, primaryCalc.getBankName());
        String resolvedPeriod = nonEmpty(reportingPeriod, primaryCalc.getReportingPeriod());
        LocalDate resolvedBizDate = businessDate != null ? businessDate
            : (primaryCalc.getBusinessDate() != null ? primaryCalc.getBusinessDate() : LocalDate.now());
        String resolvedCurrency = nonEmpty(primaryCalc.getCurrencyCode(), "USD");

        List<Bank> activeBanks = bankDAO.findAllActive();
        if (activeBanks.isEmpty()) {
            throw new BusinessRuleException("No active banks exist in BANKS master.");
        }
        Bank resolvedBank = activeBanks.stream()
            .filter(b -> b.getBankName().equalsIgnoreCase(resolvedBankName) || b.getBankCode().equalsIgnoreCase(resolvedBankName))
            .findFirst()
            .orElse(activeBanks.get(0));

        List<ReportTemplate> activeTemplates = templateDAO.findAllActive();
        if (activeTemplates.isEmpty()) {
            throw new BusinessRuleException("No active report templates exist in REPORT_TEMPLATES.");
        }

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                ReportRequest req;
                if (reportRequestId != null && reportRequestId > 0) {
                    req = requestDAO.findById(reportRequestId)
                        .orElseThrow(() -> new ValidationException("Report Request #" + reportRequestId + " not found."));
                } else {
                    Optional<ReportRequest> matchingReq = requestDAO.findAll().stream()
                        .filter(rr -> resolvedPeriod.equalsIgnoreCase(rr.getReportingPeriod()))
                        .findFirst();
                    if (matchingReq.isPresent()) {
                        req = matchingReq.get();
                    } else {
                        ReportTemplate tpl = activeTemplates.get(0);
                        req = new ReportRequest();
                        req.setBankId(resolvedBank.getBankId());
                        req.setReportCode("REQ-CONS-" + System.currentTimeMillis());
                        req.setReportName(nonEmpty(reportName, "Basel IV Consolidated Regulatory Report"));
                        req.setDescription("Auto-created regulatory reporting request for consolidated calculation output");
                        req.setTemplateCode(tpl.getTemplateCode());
                        req.setTemplateVersion(tpl.getLatestVersion());
                        req.setReportingPeriod(resolvedPeriod);
                        req.setFrequency("DAILY");
                        req.setPeriodStart(resolvedBizDate.minusDays(30));
                        req.setPeriodEnd(resolvedBizDate);
                        req.setDueDate(resolvedBizDate.plusDays(2));
                        req.setPriority("HIGH");
                        req.setInstructions("Generated from Basel IV Calculation Repository");
                        req.setRegulatorStatus("ISSUED");
                        req.setBankStatus("IN_PROGRESS");
                        req.setCreatedBy(actor.getEmployeeId());
                        req = requestDAO.create(conn, req);
                    }
                }

                Optional<Report> prevOpt = reportDAO.findLatestVersion(conn, req.getReportRequestId(), resolvedPeriod, resolvedBizDate);
                int nextVersion = 1;
                Long parentReportId = null;
                String reason = null;
                if (prevOpt.isPresent()) {
                    Report prev = prevOpt.get();
                    nextVersion = prev.getReportVersion() + 1;
                    parentReportId = prev.getReportId();
                    reason = nonEmpty(regenerationReason, "Consolidated regeneration v" + nextVersion + " incorporating updated Basel IV calculations");
                    reportDAO.clearLatestFlag(conn, req.getReportRequestId(), resolvedPeriod, resolvedBizDate);
                }

                String reportCode = "RPT-" + resolvedBizDate.getYear() + "-" + String.format("%04d", (int) ((System.currentTimeMillis() % 9000) + 1000)) + "-V" + nextVersion;
                Set<String> types = new LinkedHashSet<>();
                for (CalculationResult c : selectedCalcs) {
                    types.add(c.getCalculationType().name());
                }
                String resolvedReportType = nonEmpty(reportType, types.size() == 1 ? types.iterator().next() : "CONSOLIDATED_BASEL_IV");

                Report report = new Report();
                report.setReportRequestId(req.getReportRequestId());
                report.setBankId(resolvedBank.getBankId());
                report.setReportCode(reportCode);
                report.setReportVersion(nextVersion);
                report.setParentReportId(parentReportId);
                report.setLatestVersion(true);
                report.setRegenerationReason(reason);
                report.setReportName(nonEmpty(reportName, req.getReportName()));
                report.setReportType(resolvedReportType);
                report.setBankName(resolvedBank.getBankName());
                report.setTemplateCode(req.getTemplateCode());
                report.setTemplateVersion(req.getTemplateVersion());
                report.setReportingPeriod(resolvedPeriod);
                report.setPeriodStart(req.getPeriodStart());
                report.setPeriodEnd(req.getPeriodEnd());
                report.setBusinessDate(resolvedBizDate);
                report.setCurrencyCode(resolvedCurrency);
                report.setReportStatus("GENERATED");
                report.setTotalRecords(0);
                report.setGeneratedBy(actor.getUserId());
                report.setCreatedBy(actor.getEmployeeId());

                Report saved = reportDAO.create(conn, report);

                List<ReportDetail> detailRows = buildMetricDetails(saved.getReportId(), selectedCalcs, actor.getEmployeeId());
                detailDAO.insertBatch(conn, detailRows);

                if (submitWorkflow) {
                    workflowService.initiateOrResubmitInTransaction(
                        conn, actor, req.getReportRequestId(), saved.getReportId(),
                        "Generated report " + saved.getReportCode() + " and submitted to approval workflow"
                    );
                }

                auditService.logInTransaction(
                    conn, actor, "REPORTING", "GENERATE_REPORT", "REPORTS",
                    String.valueOf(saved.getReportId()), null,
                    "{\"reportCode\":\"" + saved.getReportCode() + "\",\"version\":" + nextVersion + ",\"metrics\":" + detailRows.size() + "}",
                    "SUCCESS", "Generated report " + saved.getReportCode() + " (" + detailRows.size() + " metric rows)", ip
                );
                conn.commit();
                return getReportDetail(actor, saved.getReportId());
            } catch (Exception e) {
                conn.rollback();
                if (e instanceof BusinessRuleException) throw (BusinessRuleException) e;
                if (e instanceof ValidationException) throw (ValidationException) e;
                throw new DataAccessException("Failed to generate report: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error generating report: " + e.getMessage(), e);
        }
    }

    @Override
    public Map<String, Object> publishReport(SessionUser actor, long reportId, String comments, String ip) {
        Report report = reportDAO.findById(reportId)
            .orElseThrow(() -> new ValidationException("Report #" + reportId + " not found."));
        String st = report.getReportStatus();
        if (!"APPROVED".equals(st) && !"GENERATED".equals(st)) {
            throw new BusinessRuleException("Only APPROVED or GENERATED reports can be published. Current status: " + st);
        }

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                reportDAO.updateStatus(conn, reportId, "PUBLISHED", actor.getUserId(), null, false);

                Optional<WorkflowInstance> activeWi = workflowInstanceDAO.findActiveByRequestId(conn, report.getReportRequestId());
                if (activeWi.isPresent()) {
                    WorkflowInstance wi = activeWi.get();
                    workflowInstanceDAO.updateState(
                        conn, wi.getWorkflowInstanceId(), "COMPLETED",
                        wi.getCurrentStageId(), wi.getAssignedRoleId(), actor.getUserId(),
                        nonEmpty(comments, "Report published to regulatory portal"), actor.getUserId()
                    );
                }

                ReportRequest req = requestDAO.findById(report.getReportRequestId()).orElse(null);
                if (req != null) {
                    if ("DRAFT".equals(req.getRegulatorStatus())) {
                        req.setRegulatorStatus("ISSUED");
                    }
                    req.setBankStatus("SUBMITTED");
                    req.setUpdatedBy(actor.getEmployeeId());
                    requestDAO.update(conn, req);
                }

                grantRegulatorPortalAccess(conn, reportId, actor.getUserId());

                auditService.logInTransaction(
                    conn, actor, "REPORTING", "PUBLISH_REPORT", "REPORTS",
                    String.valueOf(reportId), st, "PUBLISHED",
                    "SUCCESS", "Published report " + report.getReportCode() + " for supervisory review", ip
                );
                conn.commit();

                notifyRegulators(report);
                return getReportDetail(actor, reportId);
            } catch (Exception e) {
                conn.rollback();
                if (e instanceof BusinessRuleException) throw (BusinessRuleException) e;
                throw new DataAccessException("Failed to publish report: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error publishing report: " + e.getMessage(), e);
        }
    }

    @Override
    public Map<String, Object> archiveReport(SessionUser actor, long reportId, String ip) {
        Report report = reportDAO.findById(reportId)
            .orElseThrow(() -> new ValidationException("Report #" + reportId + " not found."));
        String st = report.getReportStatus();
        if (!"APPROVED".equals(st) && !"PUBLISHED".equals(st)) {
            throw new BusinessRuleException("Only APPROVED or PUBLISHED reports can be archived. Current status: " + st);
        }

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                reportDAO.updateStatus(conn, reportId, "ARCHIVED", actor.getUserId(), null, true);
                auditService.logInTransaction(
                    conn, actor, "REPORTING", "ARCHIVE_REPORT", "REPORTS",
                    String.valueOf(reportId), st, "ARCHIVED",
                    "SUCCESS", "Archived report " + report.getReportCode(), ip
                );
                conn.commit();
                return getReportDetail(actor, reportId);
            } catch (Exception e) {
                conn.rollback();
                throw new DataAccessException("Failed to archive report: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error archiving report: " + e.getMessage(), e);
        }
    }

    @Override
    public Map<String, Object> updateAccessAssignment(SessionUser actor, long reportId, long assignedUserId,
                                                      String permissionType, String assignmentStatus, String ip) {
        Report report = reportDAO.findById(reportId)
            .orElseThrow(() -> new ValidationException("Report #" + reportId + " not found."));
        String perm = nonEmpty(permissionType, "VIEW").toUpperCase();
        String status = nonEmpty(assignmentStatus, "ACTIVE").toUpperCase();

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                ReportAccessAssignment a = new ReportAccessAssignment();
                a.setReportId(report.getReportId());
                a.setAccessScope("USER");
                a.setPrecedenceRank(1);
                a.setPermissionType(perm);
                a.setAssignedUserId(assignedUserId);
                a.setAssignmentStatus(status);
                a.setAssignedBy(actor.getUserId());
                accessDAO.upsert(conn, a);

                auditService.logInTransaction(
                    conn, actor, "REPORTING", "ASSIGN_REPORT_ACCESS", "REPORT_ACCESS_ASSIGNMENTS",
                    String.valueOf(reportId), null,
                    "{\"userId\":" + assignedUserId + ",\"permission\":\"" + perm + "\",\"status\":\"" + status + "\"}",
                    "SUCCESS", "Updated " + perm + " access for report " + report.getReportCode(), ip
                );
                conn.commit();
                return getReportDetail(actor, reportId);
            } catch (Exception e) {
                conn.rollback();
                throw new DataAccessException("Failed to update report access assignment: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error updating report access: " + e.getMessage(), e);
        }
    }

    @Override
    public ExportPayload exportReport(SessionUser actor, long reportId, String format, String ip) {
        Report report = reportDAO.findById(reportId)
            .orElseThrow(() -> new ValidationException("Report #" + reportId + " not found."));
        if ("rr".equalsIgnoreCase(actor.getRoleCode()) && !"PUBLISHED".equals(report.getReportStatus())) {
            throw new BusinessRuleException("Supervisory reviewers can only export PUBLISHED reports.");
        }

        String fmt = nonEmpty(format, "CSV").toUpperCase();
        if (!"CSV".equals(fmt) && !"JSON".equals(fmt) && !"PDF".equals(fmt)) {
            fmt = "CSV";
        }

        List<ReportDetail> details = detailDAO.findByReportId(reportId);
        byte[] bytes;
        String ext;
        String contentType;

        if ("JSON".equals(fmt)) {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("report", toReportSummaryDto(report));
            payload.put("details", details);
            bytes = JsonUtil.toJson(payload).getBytes(StandardCharsets.UTF_8);
            ext = "json";
            contentType = "application/json; charset=UTF-8";
        } else if ("PDF".equals(fmt)) {
            bytes = buildSimplePdfBytes(report, details);
            ext = "pdf";
            contentType = "application/pdf";
        } else {
            bytes = buildCsvBytes(report, details);
            ext = "csv";
            contentType = "text/csv; charset=UTF-8";
        }

        String fileName = report.getReportCode() + "." + ext;
        String checksum = ChecksumUtil.sha256Hex(bytes);
        String storageKey = "exports/report_" + reportId + "/" + UUID.randomUUID() + "_" + fileName;

        try {
            Files.createDirectories(EXPORT_DIR);
            Files.write(EXPORT_DIR.resolve(reportId + "_" + fileName), bytes);
        } catch (IOException ignored) {
        }

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                ReportExport exp = new ReportExport();
                exp.setReportId(reportId);
                exp.setExportType("REGULATORY");
                exp.setExportFormat(fmt);
                exp.setFileChecksum(checksum);
                exp.setStorageKey(storageKey);
                exp.setFileSizeBytes((long) bytes.length);
                exp.setExportedBy(actor.getUserId());
                exp.setExportStatus("COMPLETED");
                exp.setFileName(fileName);
                exp.setCreatedBy(actor.getEmployeeId());
                exp = exportDAO.create(conn, exp);

                auditService.logInTransaction(
                    conn, actor, "REPORTING", "EXPORT_REPORT", "REPORT_EXPORTS",
                    String.valueOf(exp.getExportId()), null,
                    "{\"format\":\"" + fmt + "\",\"fileName\":\"" + fileName + "\",\"checksum\":\"" + checksum + "\"}",
                    "SUCCESS", "Exported " + fileName + " (" + fmt + ")", ip
                );
                conn.commit();
                return new ExportPayload(fileName, contentType, bytes, exp.getExportId());
            } catch (Exception e) {
                conn.rollback();
                throw new DataAccessException("Failed to record REPORT_EXPORTS entry: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error exporting report: " + e.getMessage(), e);
        }
    }

    private List<ReportDetail> buildMetricDetails(long reportId, List<CalculationResult> calcs, String actorCode) {
        List<ReportDetail> rows = new ArrayList<>();
        for (CalculationResult c : calcs) {
            CalculationResult.CalculationType t = c.getCalculationType();
            String ver = "V" + c.getRunSeq();
            if (t == CalculationResult.CalculationType.RWA) {
                Optional<RwaResult> rOpt = rwaDAO.findByCalculationId(c.getCalculationId());
                if (rOpt.isPresent()) {
                    RwaResult r = rOpt.get();
                    rows.add(metricRow(reportId, c, "RWA", "CREDIT_RWA", "Credit Risk RWA", r.getCreditRiskRwa(), "AMOUNT", ver, actorCode));
                    rows.add(metricRow(reportId, c, "RWA", "MARKET_RWA", "Market Risk RWA", r.getMarketRiskRwa(), "AMOUNT", ver, actorCode));
                    rows.add(metricRow(reportId, c, "RWA", "OPERATIONAL_RWA", "Operational Risk RWA", r.getOperationalRiskRwa(), "AMOUNT", ver, actorCode));
                    rows.add(metricRow(reportId, c, "RWA", "TOTAL_RWA", "Total Risk Weighted Assets", r.getTotalRwa(), "AMOUNT", ver, actorCode));
                }
            } else if (t == CalculationResult.CalculationType.LIQUIDITY) {
                Optional<LiquidityResult> lOpt = liquidityDAO.findByCalculationId(c.getCalculationId());
                if (lOpt.isPresent()) {
                    LiquidityResult l = lOpt.get();
                    rows.add(metricRow(reportId, c, "LIQUIDITY", "HQLA", "High Quality Liquid Assets", l.getHqla(), "AMOUNT", ver, actorCode));
                    rows.add(metricRow(reportId, c, "LIQUIDITY", "NET_CASH_OUTFLOWS", "Net Cash Outflows (30D)", l.getNetCashOutflows(), "AMOUNT", ver, actorCode));
                    rows.add(metricRow(reportId, c, "LIQUIDITY", "LCR_PCT", "Liquidity Coverage Ratio (LCR %)", pct(l.getLcrRatio()), "PERCENT", ver, actorCode));
                    rows.add(metricRow(reportId, c, "LIQUIDITY", "NSFR_PCT", "Net Stable Funding Ratio (NSFR %)", pct(l.getNsfrRatio()), "PERCENT", ver, actorCode));
                }
            } else if (t == CalculationResult.CalculationType.CAPITAL) {
                Optional<CapitalResult> capOpt = capitalDAO.findByCalculationId(c.getCalculationId());
                if (capOpt.isPresent()) {
                    CapitalResult cap = capOpt.get();
                    rows.add(metricRow(reportId, c, "CAPITAL", "CET1_CAPITAL", "CET1 Capital", cap.getCet1Capital(), "AMOUNT", ver, actorCode));
                    rows.add(metricRow(reportId, c, "CAPITAL", "TIER1_CAPITAL", "Tier 1 Capital", cap.getTier1Capital(), "AMOUNT", ver, actorCode));
                    rows.add(metricRow(reportId, c, "CAPITAL", "TOTAL_CAPITAL", "Total Regulatory Capital", cap.getTotalCapital(), "AMOUNT", ver, actorCode));
                    rows.add(metricRow(reportId, c, "CAPITAL", "CET1_RATIO_PCT", "CET1 Ratio (%)", pct(cap.getCet1Ratio()), "PERCENT", ver, actorCode));
                    rows.add(metricRow(reportId, c, "CAPITAL", "CAR_PCT", "Capital Adequacy Ratio (CAR %)", pct(cap.getCapitalAdequacyRatio()), "PERCENT", ver, actorCode));
                }
            } else if (t == CalculationResult.CalculationType.LEVERAGE) {
                Optional<LeverageResult> levOpt = leverageDAO.findByCalculationId(c.getCalculationId());
                if (levOpt.isPresent()) {
                    LeverageResult lev = levOpt.get();
                    rows.add(metricRow(reportId, c, "LEVERAGE", "TIER1_LEVERAGE_CAP", "Tier 1 Capital (Leverage)", lev.getTier1Capital(), "AMOUNT", ver, actorCode));
                    rows.add(metricRow(reportId, c, "LEVERAGE", "TOTAL_EXPOSURE", "Total Leverage Exposure Measure", lev.getTotalExposureMeasure(), "AMOUNT", ver, actorCode));
                    rows.add(metricRow(reportId, c, "LEVERAGE", "LEVERAGE_RATIO_PCT", "Basel IV Leverage Ratio (%)", pct(lev.getLeverageRatio()), "PERCENT", ver, actorCode));
                }
            }
        }
        if (rows.isEmpty()) {
            CalculationResult first = calcs.get(0);
            rows.add(metricRow(reportId, first, first.getCalculationType().name(), "SUMMARY_METRIC", "Calculation Summary", BigDecimal.ZERO, "AMOUNT", "V1", actorCode));
        }
        return rows;
    }

    private ReportDetail metricRow(long reportId, CalculationResult c, String category, String code, String name,
                                   BigDecimal val, String unit, String ver, String actorCode) {
        ReportDetail d = new ReportDetail();
        d.setRecordType("METRIC");
        d.setReportId(reportId);
        d.setCalculationId(c.getCalculationId());
        d.setCategoryName(category);
        d.setMetricCode(code);
        d.setMetricName(name);
        d.setMetricValue(val != null ? val : BigDecimal.ZERO);
        d.setUnitCode(unit);
        d.setCurrencyCode("PERCENT".equals(unit) ? null : nonEmpty(c.getCurrencyCode(), "USD"));
        d.setCalculationVersion(ver);
        d.setCalculatedAt(c.getExecutionTimestamp());
        d.setMetricStatus("FINAL");
        d.setCreatedBy(actorCode);
        return d;
    }

    private BigDecimal pct(BigDecimal ratio) {
        return ratio == null ? BigDecimal.ZERO : ratio.multiply(HUNDRED).setScale(2, RoundingMode.HALF_UP);
    }

    private void grantRegulatorPortalAccess(Connection conn, long reportId, long assignedBy) {
        for (User u : userDAO.findAll()) {
            if ("rr".equalsIgnoreCase(u.getRoleCode()) && "ACTIVE".equalsIgnoreCase(u.getStatus())) {
                ReportAccessAssignment viewPerm = new ReportAccessAssignment();
                viewPerm.setReportId(reportId);
                viewPerm.setPermissionType("VIEW");
                viewPerm.setAssignedUserId(u.getUserId());
                viewPerm.setAssignmentStatus("ACTIVE");
                viewPerm.setAssignedBy(assignedBy);
                accessDAO.upsert(conn, viewPerm);

                ReportAccessAssignment expPerm = new ReportAccessAssignment();
                expPerm.setReportId(reportId);
                expPerm.setPermissionType("EXPORT");
                expPerm.setAssignedUserId(u.getUserId());
                expPerm.setAssignmentStatus("ACTIVE");
                expPerm.setAssignedBy(assignedBy);
                accessDAO.upsert(conn, expPerm);
            }
        }
    }

    private void notifyRegulators(Report report) {
        for (User u : userDAO.findAll()) {
            if ("rr".equalsIgnoreCase(u.getRoleCode()) && "ACTIVE".equalsIgnoreCase(u.getStatus())) {
                try {
                    UserNotification n = new UserNotification();
                    n.setUserId(u.getUserId());
                    n.setReportRequestId(report.getReportRequestId());
                    n.setNotificationType("REPORT_PUBLISHED");
                    n.setNotificationTitle("Published Basel IV Report Available");
                    n.setNotificationMessage(report.getReportName() + " (" + report.getReportCode() + ") is now available for supervisory review.");
                    n.setPriority("HIGH");
                    n.setRelatedEntityType("REPORTS");
                    n.setRelatedEntityId(report.getReportId());
                    notificationDAO.create(n);
                } catch (Exception ignored) {
                }
            }
        }
    }

    private byte[] buildCsvBytes(Report r, List<ReportDetail> details) {
        StringBuilder sb = new StringBuilder();
        sb.append("Report Code,Report Name,Version,Status,Bank,Reporting Period,Business Date,Category,Metric Code,Metric Name,Metric Value,Unit,Currency\r\n");
        for (ReportDetail d : details) {
            sb.append(csv(r.getReportCode())).append(',')
              .append(csv(r.getReportName())).append(',')
              .append(csv("v" + r.getReportVersion())).append(',')
              .append(csv(r.getReportStatus())).append(',')
              .append(csv(r.getBankName())).append(',')
              .append(csv(r.getReportingPeriod())).append(',')
              .append(csv(r.getBusinessDate() != null ? r.getBusinessDate().toString() : "")).append(',')
              .append(csv(d.getCategoryName())).append(',')
              .append(csv(d.getMetricCode())).append(',')
              .append(csv(d.getMetricName())).append(',')
              .append(csv(d.getMetricValue() != null ? d.getMetricValue().toPlainString() : "0")).append(',')
              .append(csv(d.getUnitCode())).append(',')
              .append(csv(d.getCurrencyCode())).append("\r\n");
        }
        return ("\uFEFF" + sb.toString()).getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Generates a valid, self-contained PDF 1.4 document using only Core Java (no external libraries).
     */
    private byte[] buildSimplePdfBytes(Report r, List<ReportDetail> details) {
        List<String> lines = new ArrayList<>();
        lines.add("REG VISION - BASEL IV REGULATORY REPORT");
        lines.add("Report Code: " + r.getReportCode() + "   Version: v" + r.getReportVersion() + "   Status: " + r.getReportStatus());
        lines.add("Report Name: " + r.getReportName());
        lines.add("Bank: " + r.getBankName() + "   Period: " + r.getReportingPeriod() + "   Business Date: " + r.getBusinessDate());
        lines.add("Template: " + r.getTemplateCode() + " (" + r.getTemplateVersion() + ")   Generated By: " + nonEmpty(r.getGeneratedByName(), r.getCreatedBy()));
        lines.add("------------------------------------------------------------------------");
        for (ReportDetail d : details) {
            String val = d.getMetricValue() != null ? d.getMetricValue().setScale(2, RoundingMode.HALF_UP).toPlainString() : "0.00";
            String unit = "PERCENT".equals(d.getUnitCode()) ? "%" : (" " + nonEmpty(d.getCurrencyCode(), r.getCurrencyCode()));
            lines.add(String.format("[%s] %s (%s): %s%s", nonEmpty(d.getCategoryName(), "METRIC"), d.getMetricName(), d.getMetricCode(), val, unit));
        }

        StringBuilder stream = new StringBuilder("BT\n/F1 10 Tf\n50 760 Td\n15 TL\n");
        int maxLines = Math.min(lines.size(), 44);
        for (int i = 0; i < maxLines; i++) {
            String esc = lines.get(i).replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
            stream.append("(").append(esc).append(") Tj T*\n");
        }
        stream.append("ET\n");
        byte[] streamBytes = stream.toString().getBytes(StandardCharsets.US_ASCII);

        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();
        writeAscii(pdf, "%PDF-1.4\n");

        offsets.add(pdf.size());
        writeAscii(pdf, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

        offsets.add(pdf.size());
        writeAscii(pdf, "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n");

        offsets.add(pdf.size());
        writeAscii(pdf, "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>\nendobj\n");

        offsets.add(pdf.size());
        writeAscii(pdf, "4 0 obj\n<< /Length " + streamBytes.length + " >>\nstream\n");
        pdf.writeBytes(streamBytes);
        writeAscii(pdf, "endstream\nendobj\n");

        offsets.add(pdf.size());
        writeAscii(pdf, "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n");

        int xrefPos = pdf.size();
        writeAscii(pdf, "xref\n0 6\n0000000000 65535 f \n");
        for (int off : offsets) {
            writeAscii(pdf, String.format("%010d 00000 n \n", off));
        }
        writeAscii(pdf, "trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n" + xrefPos + "\n%%EOF");
        return pdf.toByteArray();
    }

    private void writeAscii(ByteArrayOutputStream out, String text) {
        out.writeBytes(text.getBytes(StandardCharsets.US_ASCII));
    }

    private String csv(String v) {
        return "\"" + (v == null ? "" : v.replace("\"", "\"\"")) + "\"";
    }

    private Map<String, Object> toReportSummaryDto(Report r) {
        Map<String, Object> dto = new LinkedHashMap<>();
        dto.put("reportId", r.getReportId());
        dto.put("reportRequestId", r.getReportRequestId());
        dto.put("reportRequestCode", r.getReportRequestCode());
        dto.put("reportCode", r.getReportCode());
        dto.put("reportVersion", r.getReportVersion());
        dto.put("versionLabel", "v" + r.getReportVersion());
        dto.put("parentReportId", r.getParentReportId());
        dto.put("latestVersion", r.isLatestVersion());
        dto.put("regenerationReason", r.getRegenerationReason());
        dto.put("reportName", r.getReportName());
        dto.put("reportType", r.getReportType());
        dto.put("bankName", r.getBankName());
        dto.put("templateCode", r.getTemplateCode());
        dto.put("templateVersion", r.getTemplateVersion());
        dto.put("reportingPeriod", r.getReportingPeriod());
        dto.put("businessDate", r.getBusinessDate() != null ? r.getBusinessDate().toString() : null);
        dto.put("currencyCode", r.getCurrencyCode());
        dto.put("reportStatus", r.getReportStatus());
        dto.put("statusDisplay", formatStatusDisplay(r.getReportStatus()));
        dto.put("totalRecords", r.getTotalRecords());
        dto.put("generatedBy", r.getGeneratedBy());
        dto.put("generatedByName", nonEmpty(r.getGeneratedByName(), r.getCreatedBy()));
        dto.put("generatedAt", r.getGeneratedAt() != null ? r.getGeneratedAt().format(TS_FMT) : "-");
        dto.put("updatedAt", r.getUpdatedAt() != null ? r.getUpdatedAt().format(TS_FMT)
            : (r.getGeneratedAt() != null ? r.getGeneratedAt().format(TS_FMT) : "-"));
        dto.put("archivedAt", r.getArchivedAt() != null ? r.getArchivedAt().format(TS_FMT) : null);
        dto.put("workflowStatus", r.getWorkflowStatus());
        dto.put("currentStageName", r.getCurrentStageName());
        dto.put("currentOwnerRole", r.getCurrentOwnerRole());
        return dto;
    }

    private List<Map<String, Object>> toVersionDtos(List<Report> versions) {
        List<Map<String, Object>> out = new ArrayList<>(versions.size());
        for (Report v : versions) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("reportId", v.getReportId());
            m.put("reportCode", v.getReportCode());
            m.put("version", "v" + v.getReportVersion());
            m.put("updatedBy", nonEmpty(v.getGeneratedByName(), v.getCreatedBy()));
            m.put("date", v.getGeneratedAt() != null ? v.getGeneratedAt().format(TS_FMT) : "-");
            m.put("reviewStatus", formatStatusDisplay(v.getReportStatus()));
            m.put("comments", nonEmpty(v.getRegenerationReason(), "Initial report generation (" + v.getReportCode() + ")"));
            out.add(m);
        }
        return out;
    }

    private String formatStatusDisplay(String st) {
        if (st == null) return "Draft";
        switch (st) {
            case "GENERATED": return "Generated";
            case "IN_REVIEW": return "In Review";
            case "REWORK_REQUIRED": return "Rework Required";
            case "APPROVED": return "Approved";
            case "PUBLISHED": return "Published";
            case "ARCHIVED": return "Archived";
            case "REJECTED": return "Rejected";
            case "FAILED": return "Failed";
            default: return "Draft";
        }
    }

    private String nonEmpty(String value, String fallback) {
        return value != null && !value.trim().isEmpty() ? value.trim() : fallback;
    }
}
