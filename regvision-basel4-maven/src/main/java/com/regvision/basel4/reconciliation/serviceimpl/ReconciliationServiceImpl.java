package com.regvision.basel4.reconciliation.serviceimpl;

import com.google.gson.reflect.TypeToken;
import com.regvision.basel4.audit.entity.AuditTrail;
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
import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.common.exception.BusinessRuleException;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.common.exception.ValidationException;
import com.regvision.basel4.common.util.ChecksumUtil;
import com.regvision.basel4.common.util.JsonUtil;
import com.regvision.basel4.configmgmt.dao.RiskMetricMasterDAO;
import com.regvision.basel4.configmgmt.daoimpl.RiskMetricMasterDAOImpl;
import com.regvision.basel4.configmgmt.entity.RiskMetricMaster;
import com.regvision.basel4.reconciliation.dao.ApprovalCaseDAO;
import com.regvision.basel4.reconciliation.dao.EvidenceDocumentDAO;
import com.regvision.basel4.reconciliation.dao.ExceptionMasterDAO;
import com.regvision.basel4.reconciliation.dao.InvestigationCaseDAO;
import com.regvision.basel4.reconciliation.dao.RiskReconciliationHeaderDAO;
import com.regvision.basel4.reconciliation.dao.RootCauseMasterDAO;
import com.regvision.basel4.reconciliation.dao.VarianceAnalysisHeaderDAO;
import com.regvision.basel4.reconciliation.daoimpl.ApprovalCaseDAOImpl;
import com.regvision.basel4.reconciliation.daoimpl.EvidenceDocumentDAOImpl;
import com.regvision.basel4.reconciliation.daoimpl.ExceptionMasterDAOImpl;
import com.regvision.basel4.reconciliation.daoimpl.InvestigationCaseDAOImpl;
import com.regvision.basel4.reconciliation.daoimpl.RiskReconciliationHeaderDAOImpl;
import com.regvision.basel4.reconciliation.daoimpl.RootCauseMasterDAOImpl;
import com.regvision.basel4.reconciliation.daoimpl.VarianceAnalysisHeaderDAOImpl;
import com.regvision.basel4.reconciliation.entity.ApprovalCase;
import com.regvision.basel4.reconciliation.entity.EvidenceDocument;
import com.regvision.basel4.reconciliation.entity.ExceptionMaster;
import com.regvision.basel4.reconciliation.entity.InvestigationCase;
import com.regvision.basel4.reconciliation.entity.RiskReconciliationHeader;
import com.regvision.basel4.reconciliation.entity.RootCauseMaster;
import com.regvision.basel4.reconciliation.entity.VarianceAnalysisHeader;
import com.regvision.basel4.reconciliation.service.ReconciliationService;
import com.regvision.basel4.useraccess.dao.UserDAO;
import com.regvision.basel4.useraccess.dao.UserNotificationDAO;
import com.regvision.basel4.useraccess.daoimpl.UserDAOImpl;
import com.regvision.basel4.useraccess.daoimpl.UserNotificationDAOImpl;
import com.regvision.basel4.useraccess.entity.User;
import com.regvision.basel4.useraccess.entity.UserNotification;
import com.regvision.basel4.validation.dao.ValidatedRiskInputDAO;
import com.regvision.basel4.validation.daoimpl.ValidatedRiskInputDAOImpl;
import com.regvision.basel4.validation.entity.ValidatedRiskInput;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class ReconciliationServiceImpl implements ReconciliationService {
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final List<String> APPROVAL_STAGES = Arrays.asList(
        "Risk Manager Review", "Compliance Review", "Finance Review", "Committee Review"
    );
    private static final Path EVIDENCE_DIR = Path.of(System.getProperty("java.io.tmpdir"), "regvision-basel4-evidence");
    private static final Type HISTORY_LIST_TYPE = new TypeToken<List<Map<String, Object>>>() {}.getType();

    private final RiskReconciliationHeaderDAO reconDAO = new RiskReconciliationHeaderDAOImpl();
    private final VarianceAnalysisHeaderDAO varianceDAO = new VarianceAnalysisHeaderDAOImpl();
    private final ExceptionMasterDAO exceptionDAO = new ExceptionMasterDAOImpl();
    private final RootCauseMasterDAO rootCauseDAO = new RootCauseMasterDAOImpl();
    private final InvestigationCaseDAO investigationDAO = new InvestigationCaseDAOImpl();
    private final ApprovalCaseDAO approvalDAO = new ApprovalCaseDAOImpl();
    private final EvidenceDocumentDAO evidenceDAO = new EvidenceDocumentDAOImpl();

    private final CalculationResultDAO calcDAO = new CalculationResultDAOImpl();
    private final RwaResultDAO rwaDAO = new RwaResultDAOImpl();
    private final LiquidityResultDAO liquidityDAO = new LiquidityResultDAOImpl();
    private final CapitalResultDAO capitalDAO = new CapitalResultDAOImpl();
    private final LeverageResultDAO leverageDAO = new LeverageResultDAOImpl();
    private final ValidatedRiskInputDAO riskInputDAO = new ValidatedRiskInputDAOImpl();
    private final RiskMetricMasterDAO riskMetricDAO = new RiskMetricMasterDAOImpl();
    private final UserDAO userDAO = new UserDAOImpl();
    private final UserNotificationDAO notificationDAO = new UserNotificationDAOImpl();
    private final AuditService auditService = new AuditServiceImpl();

    @Override
    public List<Map<String, Object>> listLatestReconciliations(String riskCategory, String reportingPeriod) {
        List<RiskReconciliationHeader> list = reconDAO.findLatestAll(riskCategory, reportingPeriod);
        List<Map<String, Object>> out = new ArrayList<>(list.size());
        for (RiskReconciliationHeader h : list) {
            out.add(toReconDto(h));
        }
        return out;
    }

    @Override
    public List<Map<String, Object>> runRiskReconciliation(SessionUser actor, String reportingPeriod, String riskCategory,
                                                           BigDecimal tolerancePct, String ip) {
        if (tolerancePct == null || tolerancePct.compareTo(BigDecimal.ZERO) < 0 || tolerancePct.compareTo(HUNDRED) > 0) {
            throw new ValidationException("Match tolerance must be between 0 and 100 percent.");
        }
        String period = (reportingPeriod == null || reportingPeriod.trim().isEmpty()) ? "Q4-2026" : reportingPeriod.trim();
        String filter = (riskCategory == null || riskCategory.trim().isEmpty()) ? "ALL" : riskCategory.trim().toUpperCase();

        List<MetricSnapshot> snapshots = collectCalculationSnapshots();
        if (snapshots.isEmpty()) {
            throw new BusinessRuleException("No completed Basel IV calculations exist. Run RWA/Liquidity/Capital/Leverage calculations before reconciliation.");
        }

        List<RiskMetricMaster> metrics = riskMetricDAO.findAllActive();
        long defaultRiskId = metrics.isEmpty() ? 1L : metrics.get(0).getRiskId();

        List<RiskReconciliationHeader> created = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                for (MetricSnapshot s : snapshots) {
                    if (!"ALL".equals(filter) && !filter.equalsIgnoreCase(s.riskCategory)) {
                        continue;
                    }
                    long riskId = resolveRiskId(metrics, s.riskCategory, s.metricName, defaultRiskId);
                    BigDecimal reported = resolveReportedValue(conn, s);
                    BigDecimal calculated = nonNeg(s.calculatedValue).setScale(2, RoundingMode.HALF_UP);
                    reported = nonNeg(reported).setScale(2, RoundingMode.HALF_UP);

                    BigDecimal diff = calculated.subtract(reported).setScale(2, RoundingMode.HALF_UP);
                    BigDecimal varPct = reported.compareTo(BigDecimal.ZERO) == 0
                        ? (calculated.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO : HUNDRED)
                        : diff.abs().multiply(HUNDRED).divide(reported.abs(), 2, RoundingMode.HALF_UP);
                    boolean matched = varPct.compareTo(tolerancePct) <= 0;

                    RiskReconciliationHeader h = new RiskReconciliationHeader();
                    h.setCalculationId(s.calculationId);
                    h.setCalculationResultId(s.calculationId);
                    h.setRiskInputId(s.riskInputId);
                    h.setRiskId(riskId);
                    h.setReportingPeriod(period);
                    h.setBusinessDate(s.businessDate != null ? s.businessDate : LocalDate.now());
                    h.setCurrencyCode(s.currencyCode != null ? s.currencyCode : "USD");
                    h.setRiskCategory(s.riskCategory);
                    h.setMetricName(s.metricName);
                    h.setMatchTolerance(tolerancePct.setScale(2, RoundingMode.HALF_UP));
                    h.setSourceTotal(reported);
                    h.setReportTotal(calculated);
                    h.setVarianceAmount(calculated.subtract(reported).setScale(4, RoundingMode.HALF_UP));
                    h.setTotalRecords(1);
                    h.setMatchedRecords(matched ? 1 : 0);
                    h.setUnmatchedRecords(matched ? 0 : 1);
                    h.setMatchRate(matched ? HUNDRED.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
                    h.setStatus("COMPLETED");
                    h.setRunBy(actor.getUserId());
                    h.setFinalizedAt(OffsetDateTime.now());
                    h.setFinalizedBy(actor.getUserId());
                    h.setSourceRecordKey("CALC-" + s.calculationId + "-" + s.riskCategory);
                    h.setReportRecordKey("RECON-" + s.calculationId + "-" + s.riskCategory);
                    h.setCalculatedValue(calculated);
                    h.setSourceValue(reported);
                    h.setDifferenceAmount(diff);
                    h.setVariancePercentage(varPct);
                    h.setReconciliationStatus(matched ? "MATCHED" : "UNMATCHED");

                    created.add(reconDAO.createLatest(conn, h));
                }

                if (created.isEmpty()) {
                    throw new BusinessRuleException("No calculated metrics matched risk category '" + filter + "'.");
                }

                auditService.logInTransaction(
                    conn, actor, "RECONCILIATION", "RUN_RECONCILIATION", "RISK_RECONCILIATION_HEADER",
                    String.valueOf(created.get(0).getReconciliationId()), null,
                    "{\"count\":" + created.size() + ",\"period\":\"" + period + "\"}",
                    "SUCCESS", "Executed risk data reconciliation across " + created.size() + " metric(s).", ip
                );
                conn.commit();
                List<Map<String, Object>> dtoList = new ArrayList<>(created.size());
                for (RiskReconciliationHeader h : created) dtoList.add(toReconDto(h));
                return dtoList;
            } catch (Exception e) {
                conn.rollback();
                if (e instanceof BusinessRuleException) throw (BusinessRuleException) e;
                if (e instanceof ValidationException) throw (ValidationException) e;
                throw new DataAccessException("Failed to execute risk reconciliation: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error during risk reconciliation: " + e.getMessage(), e);
        }
    }

    @Override
    public void resetReconciliations(SessionUser actor, String ip) {
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int updated = reconDAO.resetLatestForAll(conn);
                auditService.logInTransaction(
                    conn, actor, "RECONCILIATION", "RESET_RECONCILIATION", "RISK_RECONCILIATION_HEADER",
                    "BATCH", null, "{\"cleared\":" + updated + "}",
                    "INFO", "Cleared latest active reconciliation view (" + updated + " records).", ip
                );
                conn.commit();
            } catch (Exception e) {
                conn.rollback();
                throw new DataAccessException("Failed to reset reconciliations: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error resetting reconciliations: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Map<String, Object>> listVariances(String riskType) {
        List<VarianceAnalysisHeader> rows = varianceDAO.findLatestByRunOrAll(riskType);
        List<Map<String, Object>> out = new ArrayList<>(rows.size());
        for (VarianceAnalysisHeader v : rows) {
            out.add(toVarianceDto(v));
        }
        return out;
    }

    @Override
    public List<Map<String, Object>> runVarianceAnalysis(SessionUser actor, String reportingPeriod, String riskType,
                                                         BigDecimal thresholdPct, String ip) {
        if (thresholdPct == null || thresholdPct.compareTo(BigDecimal.ZERO) < 0 || thresholdPct.compareTo(HUNDRED) > 0) {
            throw new ValidationException("Threshold percentage must be between 0 and 100.");
        }
        String filter = (riskType == null || riskType.trim().isEmpty()) ? "ALL" : riskType.trim().toUpperCase();
        String period = (reportingPeriod == null || reportingPeriod.trim().isEmpty()) ? "Q4-2026" : reportingPeriod.trim();

        List<MetricSnapshot> snapshots = collectCalculationSnapshots();
        List<RiskReconciliationHeader> latestRecons = reconDAO.findLatestAll("ALL", null);
        if (snapshots.isEmpty() && latestRecons.isEmpty()) {
            throw new BusinessRuleException("No completed Basel IV calculations or reconciliation records exist yet.");
        }

        List<RiskMetricMaster> metrics = riskMetricDAO.findAllActive();
        long defaultRiskId = metrics.isEmpty() ? 1L : metrics.get(0).getRiskId();

        List<VarianceAnalysisHeader> created = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                for (MetricSnapshot s : snapshots) {
                    if (!"ALL".equals(filter) && !filter.equalsIgnoreCase(s.riskCategory)) {
                        continue;
                    }
                    Optional<RiskReconciliationHeader> matchingRecon = latestRecons.stream()
                        .filter(r -> s.riskCategory.equalsIgnoreCase(r.getRiskCategory()))
                        .findFirst();

                    BigDecimal curr = nonNeg(s.calculatedValue).setScale(2, RoundingMode.HALF_UP);
                    BigDecimal prev = resolvePreviousValue(conn, s, matchingRecon.orElse(null));
                    prev = nonNeg(prev).setScale(2, RoundingMode.HALF_UP);

                    BigDecimal varPct = prev.compareTo(BigDecimal.ZERO) == 0
                        ? (curr.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO : HUNDRED)
                        : curr.subtract(prev).abs().multiply(HUNDRED).divide(prev.abs(), 2, RoundingMode.HALF_UP);

                    String severity = classifySeverity(varPct);
                    boolean breach = varPct.compareTo(thresholdPct) > 0;
                    long riskId = resolveRiskId(metrics, s.riskCategory, s.metricName, defaultRiskId);

                    VarianceAnalysisHeader v = new VarianceAnalysisHeader();
                    v.setReconciliationId(matchingRecon.map(RiskReconciliationHeader::getReconciliationId).orElse(null));
                    v.setCalculationId(s.calculationId);
                    v.setReportingPeriod(period);
                    v.setBusinessDate(s.businessDate != null ? s.businessDate : LocalDate.now());
                    v.setThresholdPercentage(thresholdPct.setScale(2, RoundingMode.HALF_UP));
                    v.setRiskType(s.riskCategory);
                    v.setTotalMetrics(1);
                    v.setCriticalCount("CRITICAL".equals(severity) ? 1 : 0);
                    v.setHighCount("HIGH".equals(severity) ? 1 : 0);
                    v.setMediumCount("MEDIUM".equals(severity) ? 1 : 0);
                    v.setLowCount("LOW".equals(severity) ? 1 : 0);
                    v.setInfoCount("INFO".equals(severity) ? 1 : 0);
                    v.setBreachCount(breach ? 1 : 0);
                    v.setCreatedBy(actor != null ? actor.getEmployeeId() : "SYSTEM");
                    v.setRiskId(riskId);
                    v.setMetricName(s.metricName);
                    v.setCurrentValue(curr);
                    v.setPreviousValue(prev);
                    v.setVariancePercentage(varPct);
                    v.setSeverity(severity);
                    v.setBreachFlag(breach ? "Y" : "N");

                    created.add(varianceDAO.create(conn, v));
                }

                if (created.isEmpty()) {
                    throw new BusinessRuleException("No metrics available for risk type '" + filter + "'.");
                }

                long breaches = created.stream().filter(item -> "Y".equals(item.getBreachFlag())).count();
                auditService.logInTransaction(
                    conn, actor, "RECONCILIATION", "RUN_VARIANCE_ANALYSIS", "VARIANCE_ANALYSIS_HEADER",
                    String.valueOf(created.get(0).getVarianceRunId()), null,
                    "{\"metrics\":" + created.size() + ",\"breaches\":" + breaches + ",\"threshold\":" + thresholdPct + "}",
                    "SUCCESS", "Generated variance analysis across " + created.size() + " metrics (" + breaches + " breaches).", ip
                );
                conn.commit();

                List<Map<String, Object>> out = new ArrayList<>(created.size());
                for (VarianceAnalysisHeader v : created) out.add(toVarianceDto(v));
                return out;
            } catch (Exception e) {
                conn.rollback();
                if (e instanceof BusinessRuleException) throw (BusinessRuleException) e;
                throw new DataAccessException("Failed to run variance analysis: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error during variance analysis: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Map<String, Object>> listExceptions() {
        List<ExceptionMaster> list = exceptionDAO.findAll();
        List<Map<String, Object>> out = new ArrayList<>(list.size());
        for (ExceptionMaster e : list) out.add(toExceptionDto(e));
        return out;
    }

    @Override
    public Map<String, Object> importExceptionsFromVariance(SessionUser actor, String ip) {
        List<VarianceAnalysisHeader> latestVariances = varianceDAO.findLatestByRunOrAll("ALL");
        List<VarianceAnalysisHeader> breaches = new ArrayList<>();
        for (VarianceAnalysisHeader v : latestVariances) {
            if ("Y".equalsIgnoreCase(v.getBreachFlag())) {
                breaches.add(v);
            }
        }
        if (breaches.isEmpty()) {
            Map<String, Object> emptyRes = new LinkedHashMap<>();
            emptyRes.put("importedCount", 0);
            emptyRes.put("exceptions", listExceptions());
            return emptyRes;
        }

        int imported = 0;
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                List<RiskMetricMaster> metrics = riskMetricDAO.findAllActive();
                long fallbackRiskId = metrics.isEmpty() ? 1L : metrics.get(0).getRiskId();

                for (VarianceAnalysisHeader v : breaches) {
                    long riskId = v.getRiskId() != null ? v.getRiskId() : fallbackRiskId;
                    String metricName = v.getMetricName() != null ? v.getMetricName() : (v.getRiskType() + " Variance");
                    if (exceptionDAO.existsByRiskAndMetricOpenOrActive(conn, riskId, metricName)) {
                        continue;
                    }
                    ExceptionMaster ex = new ExceptionMaster();
                    ex.setOwnerUserId(actor.getUserId());
                    ex.setVarianceDetailId(v.getVarianceRunId());
                    ex.setReconciliationId(v.getReconciliationId());
                    ex.setAllowMultipleSources(true);
                    ex.setRiskId(riskId);
                    ex.setExceptionType("VARIANCE_BREACH");
                    ex.setMetricName(metricName);
                    ex.setRiskCategory(v.getRiskType());
                    ex.setVariancePercentage(v.getVariancePercentage() != null ? v.getVariancePercentage() : BigDecimal.ZERO);
                    ex.setSeverity(v.getSeverity() != null ? v.getSeverity() : "HIGH");
                    ex.setStatus("OPEN");
                    ex.setInvestigationNotes("Imported from Variance Run #" + v.getVarianceRunId() + " (Threshold " + v.getThresholdPercentage() + "%)");
                    ex.setDueAt(OffsetDateTime.now().plusDays(5));

                    exceptionDAO.create(conn, ex);
                    imported++;
                }

                auditService.logInTransaction(
                    conn, actor, "RECONCILIATION", "IMPORT_BREACHES", "EXCEPTION_MASTER",
                    "BATCH", null, "{\"imported\":" + imported + "}",
                    "SUCCESS", "Imported " + imported + " variance breach(es) into Exception Register.", ip
                );
                conn.commit();

                Map<String, Object> out = new LinkedHashMap<>();
                out.put("importedCount", imported);
                out.put("exceptions", listExceptions());
                return out;
            } catch (Exception e) {
                conn.rollback();
                throw new DataAccessException("Failed to import variance breaches: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error importing exceptions: " + e.getMessage(), e);
        }
    }

    @Override
    public Map<String, Object> assignException(SessionUser actor, long exceptionId, String ownerValue, String ip) {
        if (ownerValue == null || ownerValue.trim().isEmpty()) {
            throw new ValidationException("Please select an exception owner.");
        }
        ExceptionMaster existing = exceptionDAO.findById(exceptionId)
            .orElseThrow(() -> new ValidationException("Exception #" + exceptionId + " not found."));
        if ("CLOSED".equals(existing.getStatus())) {
            throw new BusinessRuleException("Closed exceptions cannot be reassigned.");
        }

        User assignee = resolveUserOrFallback(ownerValue.trim(), actor);
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                exceptionDAO.assignOwner(conn, exceptionId, assignee.getUserId());
                auditService.logInTransaction(
                    conn, actor, "RECONCILIATION", "ASSIGN_EXCEPTION", "EXCEPTION_MASTER",
                    String.valueOf(exceptionId), null,
                    "{\"assignedTo\":\"" + assignee.getFullName() + "\",\"label\":\"" + ownerValue.trim() + "\"}",
                    "SUCCESS", "Assigned exception EXC-" + exceptionId + " to " + assignee.getFullName(), ip
                );
                conn.commit();

                sendNotification(assignee.getUserId(), "EXCEPTION_RAISED",
                    "Exception Assigned: EXC" + String.format("%03d", exceptionId),
                    "You have been assigned exception " + existing.getMetricName() + " (Variance " + existing.getVariancePercentage() + "%).",
                    "HIGH", "EXCEPTION_MASTER", exceptionId);

                return exceptionDAO.findById(exceptionId).map(this::toExceptionDto)
                    .orElseThrow(() -> new DataAccessException("Assigned exception disappeared."));
            } catch (Exception e) {
                conn.rollback();
                if (e instanceof BusinessRuleException) throw (BusinessRuleException) e;
                throw new DataAccessException("Failed to assign exception: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error assigning exception: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteException(SessionUser actor, long exceptionId, String ip) {
        ExceptionMaster existing = exceptionDAO.findById(exceptionId)
            .orElseThrow(() -> new ValidationException("Exception #" + exceptionId + " not found."));
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (!exceptionDAO.deleteById(conn, exceptionId)) {
                    throw new ValidationException("Exception #" + exceptionId + " could not be deleted.");
                }
                auditService.logInTransaction(
                    conn, actor, "RECONCILIATION", "DELETE_EXCEPTION", "EXCEPTION_MASTER",
                    String.valueOf(exceptionId),
                    "{\"metric\":\"" + existing.getMetricName() + "\"}", null,
                    "WARNING", "Deleted exception EXC" + String.format("%03d", exceptionId), ip
                );
                conn.commit();
            } catch (Exception e) {
                conn.rollback();
                if (e instanceof BusinessRuleException) throw (BusinessRuleException) e;
                if (e instanceof ValidationException) throw (ValidationException) e;
                throw new DataAccessException("Failed to delete exception: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error deleting exception: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Map<String, Object>> listRootCauses() {
        List<RootCauseMaster> list = rootCauseDAO.findAllActive();
        List<Map<String, Object>> out = new ArrayList<>(list.size());
        for (RootCauseMaster r : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("rootCauseId", r.getRootCauseId());
            m.put("rootCauseCode", r.getRootCauseCode());
            m.put("rootCauseType", r.getRootCauseType());
            m.put("rootCauseName", r.getRootCauseName());
            m.put("description", r.getDescription());
            out.add(m);
        }
        return out;
    }

    @Override
    public List<Map<String, Object>> listInvestigations() {
        List<InvestigationCase> list = investigationDAO.findAll();
        List<Map<String, Object>> out = new ArrayList<>(list.size());
        for (InvestigationCase ic : list) out.add(toInvestigationDto(ic));
        return out;
    }

    @Override
    public Map<String, Object> importInvestigationsFromAssigned(SessionUser actor, String ip) {
        List<ExceptionMaster> allExceptions = exceptionDAO.findAll();
        List<ExceptionMaster> assigned = new ArrayList<>();
        for (ExceptionMaster e : allExceptions) {
            if ("IN_PROGRESS".equals(e.getStatus())) {
                assigned.add(e);
            }
        }
        if (assigned.isEmpty()) {
            throw new BusinessRuleException("No assigned exceptions found. Assign an exception first.");
        }

        int imported = 0;
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                for (ExceptionMaster ex : assigned) {
                    if (investigationDAO.findByExceptionId(ex.getExceptionId()).isPresent()) {
                        continue;
                    }
                    InvestigationCase ic = new InvestigationCase();
                    ic.setExceptionId(ex.getExceptionId());
                    ic.setAllowMultipleInvestigations(false);
                    ic.setOwnerUserId(ex.getAssignedTo() != null ? ex.getAssignedTo() : ex.getOwnerUserId());
                    ic.setInvestigationStatus("OPEN");
                    ic.setRootCauseStatus("NOT_STARTED");
                    ic.setEvidenceCount(0);
                    ic.setVerificationStatus("UNVERIFIED");

                    investigationDAO.create(conn, ic);
                    exceptionDAO.updateStatus(conn, ex.getExceptionId(), "UNDER_INVESTIGATION");
                    imported++;
                }
                auditService.logInTransaction(
                    conn, actor, "RECONCILIATION", "CREATE_INVESTIGATION_CASES", "INVESTIGATION_CASE",
                    "BATCH", null, "{\"imported\":" + imported + "}",
                    "SUCCESS", "Created " + imported + " investigation case(s) from assigned exceptions.", ip
                );
                conn.commit();

                Map<String, Object> out = new LinkedHashMap<>();
                out.put("importedCount", imported);
                out.put("investigations", listInvestigations());
                return out;
            } catch (Exception e) {
                conn.rollback();
                throw new DataAccessException("Failed to create investigation cases: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error creating investigations: " + e.getMessage(), e);
        }
    }

    @Override
    public Map<String, Object> saveRootCause(SessionUser actor, long investigationId, Long rootCauseId, String rootCauseType,
                                             String rootCauseDescription, String correctiveAction, String ip) {
        if (rootCauseDescription == null || rootCauseDescription.trim().isEmpty()) {
            throw new ValidationException("Root cause description is required.");
        }
        if (correctiveAction == null || correctiveAction.trim().isEmpty()) {
            throw new ValidationException("Corrective action is required.");
        }
        InvestigationCase existing = investigationDAO.findById(investigationId)
            .orElseThrow(() -> new ValidationException("Investigation case #" + investigationId + " not found."));
        if ("CLOSED".equals(existing.getInvestigationStatus()) || "COMPLETED".equals(existing.getInvestigationStatus())) {
            throw new BusinessRuleException("Completed/closed investigations cannot be edited.");
        }

        String resolvedType = (rootCauseType != null && !rootCauseType.trim().isEmpty()) ? rootCauseType.trim() : "OPERATIONAL";
        Long resolvedMasterId = rootCauseId;
        if (resolvedMasterId != null && resolvedMasterId > 0) {
            Optional<RootCauseMaster> rcOpt = rootCauseDAO.findById(resolvedMasterId);
            if (rcOpt.isPresent()) resolvedType = rcOpt.get().getRootCauseType();
            else resolvedMasterId = null;
        }

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                investigationDAO.updateRootCause(
                    conn, investigationId, resolvedMasterId, resolvedType,
                    rootCauseDescription.trim(), correctiveAction.trim(), actor.getUserId()
                );
                auditService.logInTransaction(
                    conn, actor, "RECONCILIATION", "IDENTIFY_ROOT_CAUSE", "INVESTIGATION_CASE",
                    String.valueOf(investigationId), null,
                    "{\"rootCauseType\":\"" + resolvedType + "\"}",
                    "SUCCESS", "Recorded root cause and corrective action for INV" + String.format("%03d", investigationId), ip
                );
                conn.commit();
                return investigationDAO.findById(investigationId).map(this::toInvestigationDto)
                    .orElseThrow(() -> new DataAccessException("Investigation missing after update."));
            } catch (Exception e) {
                conn.rollback();
                throw new DataAccessException("Failed to save root cause: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error saving root cause: " + e.getMessage(), e);
        }
    }

    @Override
    public Map<String, Object> submitInvestigationForVerification(SessionUser actor, long investigationId, String ip) {
        InvestigationCase ic = investigationDAO.findById(investigationId)
            .orElseThrow(() -> new ValidationException("Investigation case #" + investigationId + " not found."));
        if (!"IDENTIFIED".equals(ic.getRootCauseStatus()) && !"VALIDATED".equals(ic.getRootCauseStatus())) {
            throw new BusinessRuleException("Identify and save the root cause and corrective action before submitting.");
        }
        List<EvidenceDocument> docs = evidenceDAO.findActiveByInvestigationId(investigationId);
        if (docs.isEmpty()) {
            throw new BusinessRuleException("Upload at least one supporting evidence document before submitting for verification.");
        }

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                investigationDAO.updateStatuses(conn, investigationId, "PENDING_REVIEW", "IN_REVIEW");
                auditService.logInTransaction(
                    conn, actor, "RECONCILIATION", "SUBMIT_FOR_VERIFICATION", "INVESTIGATION_CASE",
                    String.valueOf(investigationId), null,
                    "{\"evidenceCount\":" + docs.size() + "}",
                    "SUCCESS", "Submitted INV" + String.format("%03d", investigationId) + " with " + docs.size() + " evidence document(s).", ip
                );
                conn.commit();
                return investigationDAO.findById(investigationId).map(this::toInvestigationDto)
                    .orElseThrow(() -> new DataAccessException("Investigation missing after submit."));
            } catch (Exception e) {
                conn.rollback();
                throw new DataAccessException("Failed to submit investigation for verification: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error submitting investigation: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Map<String, Object>> listEvidence(String status, String search) {
        List<EvidenceDocument> docs = evidenceDAO.findAllActive(status, search);
        List<Map<String, Object>> out = new ArrayList<>(docs.size());
        for (EvidenceDocument d : docs) out.add(toEvidenceDto(d));
        return out;
    }

    @Override
    public Map<String, Object> uploadEvidence(SessionUser actor, long investigationId, String documentName,
                                              String documentType, String description, String mimeType,
                                              long fileSize, InputStream fileStream, String ip) {
        InvestigationCase ic = investigationDAO.findById(investigationId)
            .orElseThrow(() -> new ValidationException("Investigation case #" + investigationId + " not found."));
        if (documentName == null || documentName.trim().isEmpty()) {
            throw new ValidationException("Document file name is required.");
        }
        if (documentType == null || documentType.trim().isEmpty()) {
            throw new ValidationException("Document type is required.");
        }

        String safeFileName = Path.of(documentName.trim()).getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
        String storageKey = "evidence/inv_" + investigationId + "/" + UUID.randomUUID() + "_" + safeFileName;
        Path targetPath;
        String checksum;
        long actualSize;
        try {
            Files.createDirectories(EVIDENCE_DIR);
            targetPath = EVIDENCE_DIR.resolve(UUID.randomUUID() + "_" + safeFileName);
            Files.copy(fileStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
            checksum = ChecksumUtil.sha256Hex(targetPath);
            actualSize = Files.size(targetPath);
        } catch (IOException e) {
            throw new DataAccessException("Failed to store uploaded evidence document: " + e.getMessage(), e);
        }

        EvidenceDocument doc = new EvidenceDocument();
        doc.setDocumentPurpose("EVIDENCE");
        doc.setInvestigationId(ic.getInvestigationId());
        doc.setDocumentName(documentName.trim());
        doc.setDocumentType(documentType.trim());
        doc.setChecksum(checksum);
        doc.setMimeType(mimeType != null && !mimeType.trim().isEmpty() ? mimeType : "application/octet-stream");
        doc.setFileSize(actualSize > 0 ? actualSize : Math.max(0L, fileSize));
        doc.setAccessClassification("RESTRICTED_INTERNAL");
        doc.setStorageBucket((description != null && !description.trim().isEmpty()) ? description.trim().substring(0, Math.min(description.trim().length(), 250)) : "regvision-evidence");
        doc.setFilePath(targetPath.toAbsolutePath().toString());
        doc.setStorageKey(storageKey);
        doc.setUploadedBy(actor.getUserId());
        doc.setCreatedBy(actor.getEmployeeId());

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                EvidenceDocument saved = evidenceDAO.createForInvestigation(conn, doc);
                auditService.logInTransaction(
                    conn, actor, "RECONCILIATION", "UPLOAD_EVIDENCE", "EVIDENCE_DOCUMENT",
                    String.valueOf(saved.getEvidenceId()), null,
                    "{\"fileName\":\"" + saved.getDocumentName() + "\",\"version\":" + saved.getVersionNo() + "}",
                    "SUCCESS", "Uploaded evidence " + saved.getDocumentName() + " for INV" + String.format("%03d", investigationId), ip
                );
                conn.commit();
                return evidenceDAO.findById(saved.getEvidenceId()).map(this::toEvidenceDto)
                    .orElseGet(() -> toEvidenceDto(saved));
            } catch (Exception e) {
                conn.rollback();
                throw new DataAccessException("Failed to persist EVIDENCE_DOCUMENT: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error storing evidence: " + e.getMessage(), e);
        }
    }

    @Override
    public Map<String, Object> verifyEvidence(SessionUser actor, long evidenceId, String ip) {
        EvidenceDocument doc = evidenceDAO.findById(evidenceId)
            .orElseThrow(() -> new ValidationException("Evidence document #" + evidenceId + " not found."));
        if (!"PENDING".equals(doc.getVerificationStatus())) {
            throw new BusinessRuleException("Only PENDING evidence documents can be verified.");
        }

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                evidenceDAO.updateVerification(conn, evidenceId, "VERIFIED", actor.getUserId());
                auditService.logInTransaction(
                    conn, actor, "RECONCILIATION", "VERIFY_EVIDENCE", "EVIDENCE_DOCUMENT",
                    String.valueOf(evidenceId), "{\"status\":\"PENDING\"}", "{\"status\":\"VERIFIED\"}",
                    "SUCCESS", "Verified evidence document DOC" + String.format("%03d", evidenceId) + " (" + doc.getDocumentName() + ")", ip
                );
                conn.commit();
                return evidenceDAO.findById(evidenceId).map(this::toEvidenceDto)
                    .orElseThrow(() -> new DataAccessException("Evidence disappeared after verification."));
            } catch (Exception e) {
                conn.rollback();
                throw new DataAccessException("Failed to verify evidence: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error verifying evidence: " + e.getMessage(), e);
        }
    }

    @Override
    public Map<String, Object> rejectEvidence(SessionUser actor, long evidenceId, String reason, String ip) {
        if (reason == null || reason.trim().isEmpty()) {
            throw new ValidationException("A rejection reason is required.");
        }
        EvidenceDocument doc = evidenceDAO.findById(evidenceId)
            .orElseThrow(() -> new ValidationException("Evidence document #" + evidenceId + " not found."));
        if (!"PENDING".equals(doc.getVerificationStatus())) {
            throw new BusinessRuleException("Only PENDING evidence documents can be rejected.");
        }

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                evidenceDAO.updateVerification(conn, evidenceId, "REJECTED", actor.getUserId());
                auditService.logInTransaction(
                    conn, actor, "RECONCILIATION", "REJECT_EVIDENCE", "EVIDENCE_DOCUMENT",
                    String.valueOf(evidenceId), "{\"status\":\"PENDING\"}", "{\"status\":\"REJECTED\"}",
                    "WARNING", "Rejected evidence " + doc.getDocumentName() + ". Reason: " + reason.trim(), ip
                );
                conn.commit();
                return evidenceDAO.findById(evidenceId).map(this::toEvidenceDto)
                    .orElseThrow(() -> new DataAccessException("Evidence disappeared after rejection."));
            } catch (Exception e) {
                conn.rollback();
                throw new DataAccessException("Failed to reject evidence: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error rejecting evidence: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteEvidence(SessionUser actor, long evidenceId, String ip) {
        EvidenceDocument doc = evidenceDAO.findById(evidenceId)
            .orElseThrow(() -> new ValidationException("Evidence document #" + evidenceId + " not found."));
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (!evidenceDAO.softDelete(conn, evidenceId)) {
                    throw new ValidationException("Evidence document #" + evidenceId + " could not be deleted.");
                }
                auditService.logInTransaction(
                    conn, actor, "RECONCILIATION", "DELETE_EVIDENCE", "EVIDENCE_DOCUMENT",
                    String.valueOf(evidenceId), "{\"status\":\"" + doc.getVerificationStatus() + "\"}", "{\"lifecycleStatus\":\"DELETED\"}",
                    "WARNING", "Deleted evidence document DOC" + String.format("%03d", evidenceId) + " (" + doc.getDocumentName() + ")", ip
                );
                conn.commit();
            } catch (Exception e) {
                conn.rollback();
                throw new DataAccessException("Failed to delete evidence: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error deleting evidence: " + e.getMessage(), e);
        }
    }

    @Override
    public EvidenceDownload getEvidenceDownload(long evidenceId) {
        EvidenceDocument doc = evidenceDAO.findById(evidenceId)
            .orElseThrow(() -> new ValidationException("Evidence document #" + evidenceId + " not found."));
        Path p = Path.of(doc.getFilePath());
        if (!Files.exists(p)) {
            throw new ValidationException("Stored evidence file no longer exists on server disk.");
        }
        return new EvidenceDownload(p, doc.getDocumentName(), doc.getMimeType());
    }

    @Override
    public List<Map<String, Object>> listApprovalCases() {
        List<ApprovalCase> list = approvalDAO.findAll();
        List<Map<String, Object>> out = new ArrayList<>(list.size());
        for (ApprovalCase ac : list) out.add(toApprovalDto(ac));
        return out;
    }

    @Override
    public Map<String, Object> refreshApprovalCases(SessionUser actor, String ip) {
        List<InvestigationCase> pending = investigationDAO.findPendingVerificationCases();
        int imported = 0;

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                for (InvestigationCase ic : pending) {
                    List<EvidenceDocument> docs = evidenceDAO.findActiveByInvestigationId(ic.getInvestigationId());
                    if (docs.isEmpty()) continue;
                    boolean allVerified = docs.stream().allMatch(d -> "VERIFIED".equals(d.getVerificationStatus()));
                    if (!allVerified) continue;

                    Optional<ApprovalCase> existingOpt = approvalDAO.findByInvestigationId(ic.getInvestigationId());
                    if (existingOpt.isPresent()) {
                        ApprovalCase existing = existingOpt.get();
                        if ("RETURNED".equals(existing.getStatus())) {
                            List<Map<String, Object>> history = parseHistory(existing.getDecisionHistory());
                            approvalDAO.updateStageAndPendingState(
                                conn, existing.getApprovalId(), APPROVAL_STAGES.get(0), "PENDING",
                                null, "Resubmitted after rework.", docs.size(), JsonUtil.toJson(history)
                            );
                        } else {
                            continue;
                        }
                    } else {
                        ApprovalCase ac = new ApprovalCase();
                        ac.setExceptionId(ic.getExceptionId());
                        ac.setInvestigationId(ic.getInvestigationId());
                        ac.setStageId(null);
                        ac.setStageName(APPROVAL_STAGES.get(0));
                        ac.setStatus("PENDING");
                        ac.setOwnerUserId(ic.getOwnerUserId());
                        ac.setEvidenceCount(docs.size());
                        ac.setDecisionComments("Queued for " + APPROVAL_STAGES.get(0));
                        ac.setDecisionHistory("[]");
                        approvalDAO.create(conn, ac);
                    }

                    investigationDAO.updateStatuses(conn, ic.getInvestigationId(), "COMPLETED", "VERIFIED");
                    exceptionDAO.updateStatus(conn, ic.getExceptionId(), "PENDING_APPROVAL");
                    imported++;
                }

                auditService.logInTransaction(
                    conn, actor, "RECONCILIATION", "REFRESH_APPROVAL_CASES", "APPROVAL_CASE",
                    "BATCH", null, "{\"imported\":" + imported + "}",
                    "SUCCESS", "Created/refreshed " + imported + " approval case(s) with verified evidence.", ip
                );
                conn.commit();

                if (imported > 0 && actor != null) {
                    sendNotification(actor.getUserId(), "APPROVAL_REQUIRED",
                        "Exception Approval Cases Ready",
                        imported + " verified investigation case(s) entered the multi-stage approval queue.",
                        "HIGH", "APPROVAL_CASE", null);
                }

                Map<String, Object> out = new LinkedHashMap<>();
                out.put("importedCount", imported);
                out.put("approvals", listApprovalCases());
                return out;
            } catch (Exception e) {
                conn.rollback();
                throw new DataAccessException("Failed to refresh approval cases: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error refreshing approvals: " + e.getMessage(), e);
        }
    }

    @Override
    public Map<String, Object> recordApprovalDecision(SessionUser actor, long approvalId, String stageName,
                                                      String decision, String approverValue, String comments, String ip) {
        ApprovalCase ac = approvalDAO.findById(approvalId)
            .orElseThrow(() -> new ValidationException("Approval case #" + approvalId + " not found."));
        if ("CLOSED".equals(ac.getExceptionStatus())) {
            throw new BusinessRuleException("Closed cases cannot receive further decisions.");
        }
        if ("APPROVED".equals(ac.getStatus()) || "REJECTED".equals(ac.getStatus()) || "RETURNED".equals(ac.getStatus())) {
            throw new BusinessRuleException("Approval case is already in terminal state " + ac.getStatus() + ".");
        }
        if (stageName == null || !stageName.equals(ac.getStageName())) {
            throw new ValidationException("Please select the active stage: " + ac.getStageName());
        }
        if (decision == null || decision.trim().isEmpty()) {
            throw new ValidationException("Select an approval decision.");
        }
        if (approverValue == null || approverValue.trim().isEmpty()) {
            throw new ValidationException("Select an approver.");
        }
        if (comments == null || comments.trim().isEmpty()) {
            throw new ValidationException("Enter decision comments.");
        }

        User approverUser = resolveUserOrFallback(approverValue.trim(), actor);
        List<Map<String, Object>> history = parseHistory(ac.getDecisionHistory());
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("stage", ac.getStageName());
        event.put("decision", decision.trim());
        event.put("approver", approverValue.trim());
        event.put("approverUserId", approverUser.getUserId());
        event.put("comments", comments.trim());
        event.put("timestamp", OffsetDateTime.now().toString());
        history.add(event);
        String historyJson = JsonUtil.toJson(history);

        int idx = APPROVAL_STAGES.indexOf(ac.getStageName());
        String auditAction = "APPROVAL_DECISION";
        String auditStatus = "SUCCESS";
        String auditDetails = decision.trim() + " at " + ac.getStageName();

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if ("Approve".equalsIgnoreCase(decision.trim())) {
                    if (idx >= 0 && idx < APPROVAL_STAGES.size() - 1) {
                        String nextStage = APPROVAL_STAGES.get(idx + 1);
                        approvalDAO.updateStageAndPendingState(
                            conn, approvalId, nextStage, "PENDING", approverUser.getUserId(),
                            "Approved - Next Stage (" + nextStage + "): " + comments.trim(),
                            ac.getEvidenceCount(), historyJson
                        );
                        auditDetails = "Approved at " + ac.getStageName() + "; advanced to " + nextStage;
                    } else {
                        approvalDAO.updateTerminalDecision(
                            conn, approvalId, "APPROVED", "APPROVED", approverUser.getUserId(),
                            actor.getUserId(), comments.trim(), historyJson
                        );
                        exceptionDAO.updateStatus(conn, ac.getExceptionId(), "RESOLVED");
                        auditDetails = "Final Committee Review approved. Awaiting closure confirmation.";
                    }
                } else if ("Reject".equalsIgnoreCase(decision.trim())) {
                    approvalDAO.updateTerminalDecision(
                        conn, approvalId, "REJECTED", "REJECTED", approverUser.getUserId(),
                        actor.getUserId(), comments.trim(), historyJson
                    );
                    exceptionDAO.updateStatus(conn, ac.getExceptionId(), "REJECTED");
                    auditAction = "APPROVAL_REJECTED";
                    auditStatus = "WARNING";
                } else if ("Escalate".equalsIgnoreCase(decision.trim())) {
                    approvalDAO.updateStageAndPendingState(
                        conn, approvalId, ac.getStageName(), "IN_REVIEW", approverUser.getUserId(),
                        "Escalated: " + comments.trim(), ac.getEvidenceCount(), historyJson
                    );
                    auditAction = "APPROVAL_ESCALATED";
                    auditStatus = "WARNING";
                } else if ("Return For Rework".equalsIgnoreCase(decision.trim())) {
                    approvalDAO.updateTerminalDecision(
                        conn, approvalId, "RETURNED", "REWORK_REQUIRED", approverUser.getUserId(),
                        actor.getUserId(), comments.trim(), historyJson
                    );
                    investigationDAO.updateStatuses(conn, ac.getInvestigationId(), "IN_PROGRESS", "REWORK_REQUIRED");
                    exceptionDAO.updateStatus(conn, ac.getExceptionId(), "IN_PROGRESS");
                    auditAction = "APPROVAL_REWORK";
                    auditStatus = "WARNING";
                } else {
                    throw new ValidationException("Unsupported approval decision: " + decision);
                }

                auditService.logInTransaction(
                    conn, actor, "RECONCILIATION", auditAction, "APPROVAL_CASE",
                    String.valueOf(approvalId), null, JsonUtil.toJson(event),
                    auditStatus, auditDetails + " | Approver: " + approverValue.trim(), ip
                );
                conn.commit();

                return approvalDAO.findById(approvalId).map(this::toApprovalDto)
                    .orElseThrow(() -> new DataAccessException("Approval case missing after update."));
            } catch (Exception e) {
                conn.rollback();
                if (e instanceof ValidationException) throw (ValidationException) e;
                throw new DataAccessException("Failed to record approval decision: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error recording approval decision: " + e.getMessage(), e);
        }
    }

    @Override
    public Map<String, Object> confirmExceptionClosure(SessionUser actor, long approvalId, boolean controlsVerified,
                                                       String comments, String ip) {
        if (!controlsVerified) {
            throw new ValidationException("Confirm that controls and remediation are verified before closing.");
        }
        ApprovalCase ac = approvalDAO.findById(approvalId)
            .orElseThrow(() -> new ValidationException("Approval case #" + approvalId + " not found."));
        if (!"APPROVED".equals(ac.getStatus())) {
            throw new BusinessRuleException("Closure confirmation requires final APPROVED status.");
        }

        String summary = "Exception EXC" + String.format("%03d", ac.getExceptionId()) + " closed after Committee Review.";
        String closureComments = (comments != null && !comments.trim().isEmpty())
            ? comments.trim()
            : "Controls and remediation verified by " + actor.getFullName();

        List<Map<String, Object>> history = parseHistory(ac.getDecisionHistory());
        Map<String, Object> closeEvent = new LinkedHashMap<>();
        closeEvent.put("stage", "Closure");
        closeEvent.put("decision", "Closed");
        closeEvent.put("approver", actor.getFullName());
        closeEvent.put("comments", closureComments);
        closeEvent.put("timestamp", OffsetDateTime.now().toString());
        history.add(closeEvent);

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                exceptionDAO.closeException(
                    conn, ac.getExceptionId(), approvalId, "Y", summary, closureComments, actor.getUserId()
                );
                investigationDAO.updateStatuses(conn, ac.getInvestigationId(), "CLOSED", "VERIFIED");
                approvalDAO.appendClosureHistory(conn, approvalId, JsonUtil.toJson(history));

                auditService.logInTransaction(
                    conn, actor, "RECONCILIATION", "EXCEPTION_CLOSED", "EXCEPTION_MASTER",
                    String.valueOf(ac.getExceptionId()), "{\"status\":\"RESOLVED\"}", "{\"status\":\"CLOSED\"}",
                    "SUCCESS", summary, ip
                );
                conn.commit();

                return approvalDAO.findById(approvalId).map(this::toApprovalDto)
                    .orElseThrow(() -> new DataAccessException("Approval case missing after closure."));
            } catch (Exception e) {
                conn.rollback();
                throw new DataAccessException("Failed to close exception: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error closing exception: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Map<String, Object>> listAssignableUsers() {
        List<User> users = userDAO.findAll();
        List<Map<String, Object>> out = new ArrayList<>();
        for (User u : users) {
            if (!"ACTIVE".equalsIgnoreCase(u.getStatus())) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("userId", u.getUserId());
            m.put("employeeCode", u.getEmployeeCode());
            m.put("fullName", u.getFullName());
            m.put("roleCode", u.getRoleCode());
            m.put("roleName", u.getRoleName());
            m.put("department", u.getDepartment());
            out.add(m);
        }
        return out;
    }

    @Override
    public List<Map<String, Object>> listAuditLogs(String moduleFilter, String typeFilter, String search) {
        List<AuditTrail> rawLogs = auditService.searchLogs("RECONCILIATION", null, search, 250);
        List<Map<String, Object>> out = new ArrayList<>();
        for (AuditTrail a : rawLogs) {
            String uiModule = mapAuditUiModule(a.getTargetEntityType(), a.getActionType());
            String uiType = mapAuditUiType(a.getStatus(), a.getActionType());
            if (moduleFilter != null && !"ALL".equalsIgnoreCase(moduleFilter) && !"RECONCILIATION".equalsIgnoreCase(moduleFilter)) {
                if (!uiModule.equalsIgnoreCase(moduleFilter)) continue;
            }
            if (typeFilter != null && !"ALL".equalsIgnoreCase(typeFilter)) {
                if (!uiType.equalsIgnoreCase(typeFilter)) continue;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", "AUD-" + a.getAuditId());
            row.put("timestamp", a.getActionTimestamp() != null ? a.getActionTimestamp().format(TS_FMT) : "-");
            row.put("module", uiModule);
            row.put("user", a.getActionBy());
            row.put("action", humanizeAction(a.getActionType()));
            row.put("reference", (a.getTargetEntityType() != null ? a.getTargetEntityType() : "REC") + "/" + (a.getReferenceId() != null ? a.getReferenceId() : "-"));
            row.put("type", uiType);
            row.put("status", "SUCCESS".equalsIgnoreCase(a.getStatus()) || "INFO".equalsIgnoreCase(a.getStatus()) ? "Completed" : a.getStatus());
            row.put("details", a.getRemarks() != null ? a.getRemarks() : "");
            out.add(row);
        }
        return out;
    }

    private List<MetricSnapshot> collectCalculationSnapshots() {
        List<MetricSnapshot> list = new ArrayList<>();
        calcDAO.findLatestSuccessfulByType(CalculationResult.CalculationType.RWA).ifPresent(calc ->
            rwaDAO.findByCalculationId(calc.getCalculationId()).ifPresent(rwa -> {
                if (rwa.getCreditRiskRwa() != null && rwa.getCreditRiskRwa().compareTo(BigDecimal.ZERO) > 0) {
                    list.add(new MetricSnapshot(calc.getCalculationId(), null, "CREDIT", "Credit RWA", rwa.getCreditRiskRwa(), calc.getBusinessDate(), calc.getCurrencyCode()));
                }
                if (rwa.getMarketRiskRwa() != null && rwa.getMarketRiskRwa().compareTo(BigDecimal.ZERO) > 0) {
                    list.add(new MetricSnapshot(calc.getCalculationId(), null, "MARKET", "Market RWA", rwa.getMarketRiskRwa(), calc.getBusinessDate(), calc.getCurrencyCode()));
                }
                if (rwa.getOperationalRiskRwa() != null && rwa.getOperationalRiskRwa().compareTo(BigDecimal.ZERO) > 0) {
                    list.add(new MetricSnapshot(calc.getCalculationId(), null, "OPERATIONAL", "Operational RWA", rwa.getOperationalRiskRwa(), calc.getBusinessDate(), calc.getCurrencyCode()));
                }
            })
        );
        calcDAO.findLatestSuccessfulByType(CalculationResult.CalculationType.LIQUIDITY).ifPresent(calc ->
            liquidityDAO.findByCalculationId(calc.getCalculationId()).ifPresent(liq ->
                list.add(new MetricSnapshot(calc.getCalculationId(), liq.getLiquidityInputId(), "LIQUIDITY", "Liquidity Coverage", liq.getHqla(), calc.getBusinessDate(), calc.getCurrencyCode()))
            )
        );
        calcDAO.findLatestSuccessfulByType(CalculationResult.CalculationType.CAPITAL).ifPresent(calc ->
            capitalDAO.findByCalculationId(calc.getCalculationId()).ifPresent(cap ->
                list.add(new MetricSnapshot(calc.getCalculationId(), cap.getCapitalInputId(), "CAPITAL", "Total Capital Adequacy", cap.getTotalCapital(), calc.getBusinessDate(), calc.getCurrencyCode()))
            )
        );
        calcDAO.findLatestSuccessfulByType(CalculationResult.CalculationType.LEVERAGE).ifPresent(calc ->
            leverageDAO.findByCalculationId(calc.getCalculationId()).ifPresent(lev ->
                list.add(new MetricSnapshot(calc.getCalculationId(), lev.getLeverageInputId(), "LEVERAGE", "Basel Leverage Exposure", lev.getTotalExposureMeasure(), calc.getBusinessDate(), calc.getCurrencyCode()))
            )
        );
        return list;
    }

    private BigDecimal resolveReportedValue(Connection conn, MetricSnapshot s) throws SQLException {
        // 1. Check if a generated REPORT_DETAILS row exists for this calculation_id / metric_name
        String reportSql = "SELECT COALESCE(SUM(rd.exposure_amount), 0) AS total_rep " +
            "FROM REPORT_DETAILS rd WHERE rd.calculation_id = ? AND LOWER(COALESCE(rd.risk_category,'')) = LOWER(?)";
        try (PreparedStatement ps = conn.prepareStatement(reportSql)) {
            ps.setLong(1, s.calculationId);
            ps.setString(2, s.riskCategory);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BigDecimal val = rs.getBigDecimal("total_rep");
                    if (val != null && val.compareTo(BigDecimal.ZERO) > 0) {
                        return val;
                    }
                }
            }
        } catch (SQLException ignored) {
        }

        // 2. Compare against validated raw input baseline when RWA or liquidity/capital adjustments exist
        if ("CREDIT".equals(s.riskCategory) || "MARKET".equals(s.riskCategory) || "OPERATIONAL".equals(s.riskCategory)) {
            Optional<CalculationResult> hdr = calcDAO.findById(s.calculationId);
            if (hdr.isPresent()) {
                List<ValidatedRiskInput> inputs = riskInputDAO.findByReadinessId(hdr.get().getReadinessId());
                BigDecimal rawExposure = BigDecimal.ZERO;
                for (ValidatedRiskInput in : inputs) {
                    if (in.getRiskDomain() == ValidatedRiskInput.RiskDomain.RWA
                        && in.getRiskCategory() != null
                        && in.getRiskCategory().toUpperCase().contains(s.riskCategory)) {
                        rawExposure = rawExposure.add(nonNeg(in.getExposureAmount()).multiply(nonNeg(in.getRiskWeight())));
                    }
                }
                if (rawExposure.compareTo(BigDecimal.ZERO) > 0) {
                    return rawExposure.setScale(2, RoundingMode.HALF_UP);
                }
            }
        }

        // 3. Fallback to previous calculation run if re-run occurred, otherwise exact match to current calculated value
        return resolvePreviousValue(conn, s, null);
    }

    private BigDecimal resolvePreviousValue(Connection conn, MetricSnapshot s, RiskReconciliationHeader recon) throws SQLException {
        // Check earlier calculation run of the same domain
        Optional<CalculationResult> currentOpt = calcDAO.findById(s.calculationId);
        if (currentOpt.isPresent() && currentOpt.get().getParentCalculationId() != null) {
            long parentCalcId = currentOpt.get().getParentCalculationId();
            if ("CREDIT".equals(s.riskCategory) || "MARKET".equals(s.riskCategory) || "OPERATIONAL".equals(s.riskCategory)) {
                Optional<RwaResult> prevRwa = rwaDAO.findByCalculationId(parentCalcId);
                if (prevRwa.isPresent()) {
                    if ("CREDIT".equals(s.riskCategory)) return nonNeg(prevRwa.get().getCreditRiskRwa());
                    if ("MARKET".equals(s.riskCategory)) return nonNeg(prevRwa.get().getMarketRiskRwa());
                    return nonNeg(prevRwa.get().getOperationalRiskRwa());
                }
            } else if ("LIQUIDITY".equals(s.riskCategory)) {
                Optional<LiquidityResult> prevLiq = liquidityDAO.findByCalculationId(parentCalcId);
                if (prevLiq.isPresent()) return nonNeg(prevLiq.get().getHqla());
            } else if ("CAPITAL".equals(s.riskCategory)) {
                Optional<CapitalResult> prevCap = capitalDAO.findByCalculationId(parentCalcId);
                if (prevCap.isPresent()) return nonNeg(prevCap.get().getTotalCapital());
            } else if ("LEVERAGE".equals(s.riskCategory)) {
                Optional<LeverageResult> prevLev = leverageDAO.findByCalculationId(parentCalcId);
                if (prevLev.isPresent()) return nonNeg(prevLev.get().getTotalExposureMeasure());
            }
        }
        if (recon != null && recon.getSourceValue() != null) {
            return recon.getSourceValue();
        }
        return s.calculatedValue;
    }

    private long resolveRiskId(List<RiskMetricMaster> metrics, String category, String metricName, long fallback) {
        for (RiskMetricMaster m : metrics) {
            if (m.getRiskCategory() != null && m.getRiskCategory().equalsIgnoreCase(category)) {
                return m.getRiskId();
            }
        }
        for (RiskMetricMaster m : metrics) {
            if (m.getMetricName() != null && metricName != null
                && m.getMetricName().toLowerCase().contains(metricName.toLowerCase())) {
                return m.getRiskId();
            }
        }
        return fallback;
    }

    private User resolveUserOrFallback(String ownerValue, SessionUser actor) {
        try {
            long uid = Long.parseLong(ownerValue);
            Optional<User> byId = userDAO.findById(uid);
            if (byId.isPresent()) return byId.get();
        } catch (NumberFormatException ignored) {
        }
        List<User> all = userDAO.findAll();
        for (User u : all) {
            if (ownerValue.equalsIgnoreCase(u.getFullName()) || ownerValue.equalsIgnoreCase(u.getEmployeeCode())
                || ownerValue.equalsIgnoreCase(u.getUsername())) {
                return u;
            }
        }
        for (User u : all) {
            if ("risk".equalsIgnoreCase(u.getRoleCode()) && "ACTIVE".equalsIgnoreCase(u.getStatus())) {
                return u;
            }
        }
        return userDAO.findById(actor.getUserId()).orElseGet(() -> {
            User fallback = new User();
            fallback.setUserId(actor.getUserId());
            fallback.setFullName(actor.getFullName());
            return fallback;
        });
    }

    private String classifySeverity(BigDecimal varPct) {
        if (varPct.compareTo(new BigDecimal("20")) >= 0) return "CRITICAL";
        if (varPct.compareTo(new BigDecimal("10")) >= 0) return "HIGH";
        if (varPct.compareTo(new BigDecimal("5")) >= 0) return "MEDIUM";
        return "LOW";
    }

    private BigDecimal nonNeg(BigDecimal v) {
        return v == null || v.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : v;
    }

    private void sendNotification(long userId, String type, String title, String message, String priority,
                                  String relType, Long relId) {
        try {
            UserNotification n = new UserNotification();
            n.setUserId(userId);
            n.setNotificationType(type);
            n.setNotificationTitle(title);
            n.setNotificationMessage(message);
            n.setPriority(priority);
            n.setRelatedEntityType(relType);
            n.setRelatedEntityId(relId);
            notificationDAO.create(n);
        } catch (Exception ignored) {
        }
    }

    private List<Map<String, Object>> parseHistory(String rawJson) {
        if (rawJson == null || rawJson.trim().isEmpty()) return new ArrayList<>();
        try {
            List<Map<String, Object>> list = JsonUtil.fromJson(rawJson, HISTORY_LIST_TYPE);
            return list != null ? list : new ArrayList<>();
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private String mapAuditUiModule(String targetEntity, String actionType) {
        if ("VARIANCE_ANALYSIS_HEADER".equalsIgnoreCase(targetEntity)) return "Variance Analysis";
        if ("EXCEPTION_MASTER".equalsIgnoreCase(targetEntity)) return "Exception Management";
        if ("INVESTIGATION_CASE".equalsIgnoreCase(targetEntity)) return "Investigation";
        if ("EVIDENCE_DOCUMENT".equalsIgnoreCase(targetEntity)) return "Evidence Repository";
        if ("APPROVAL_CASE".equalsIgnoreCase(targetEntity)) return "Approval & Closure";
        if (actionType != null && actionType.contains("EXCEPTION")) return "Exception Management";
        return "Reconciliation";
    }

    private String mapAuditUiType(String status, String actionType) {
        if ("ERROR".equalsIgnoreCase(status) || "FAILED".equalsIgnoreCase(status)) return "ERROR";
        if ("WARNING".equalsIgnoreCase(status) || (actionType != null && (actionType.contains("REJECT") || actionType.contains("REWORK") || actionType.contains("DELETE")))) {
            return "WARNING";
        }
        if ("INFO".equalsIgnoreCase(status)) return "INFO";
        return "SUCCESS";
    }

    private String humanizeAction(String actionType) {
        if (actionType == null) return "Activity recorded";
        return actionType.replace('_', ' ');
    }

    private Map<String, Object> toReconDto(RiskReconciliationHeader h) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("reconciliationId", h.getReconciliationId());
        m.put("calculationId", h.getCalculationId());
        m.put("riskId", h.getRiskCode() != null ? h.getRiskCode() : ("RSK" + String.format("%03d", h.getRiskId() != null ? h.getRiskId() : 1L)));
        m.put("riskType", h.getRiskCategory());
        m.put("metric", h.getMetricName());
        m.put("calculated", h.getCalculatedValue() != null ? h.getCalculatedValue() : h.getReportTotal());
        m.put("reported", h.getSourceValue() != null ? h.getSourceValue() : h.getSourceTotal());
        m.put("difference", h.getDifferenceAmount() != null ? h.getDifferenceAmount() : h.getVarianceAmount());
        m.put("variancePct", h.getVariancePercentage());
        m.put("tolerancePct", h.getMatchTolerance());
        m.put("reportingPeriod", h.getReportingPeriod());
        m.put("status", h.getReconciliationStatus());
        m.put("version", h.getReconciliationVersion());
        return m;
    }

    private Map<String, Object> toVarianceDto(VarianceAnalysisHeader v) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("varianceRunId", v.getVarianceRunId());
        m.put("risk", v.getRiskCode() != null ? v.getRiskCode() : ("RSK" + String.format("%03d", v.getRiskId() != null ? v.getRiskId() : 1L)));
        m.put("riskType", v.getRiskType());
        m.put("metric", v.getMetricName());
        m.put("current", v.getCurrentValue());
        m.put("previous", v.getPreviousValue());
        m.put("variance", v.getVariancePercentage());
        m.put("threshold", v.getThresholdPercentage());
        m.put("severity", v.getSeverity());
        m.put("breach", "Y".equalsIgnoreCase(v.getBreachFlag()) ? "YES" : "NO");
        m.put("reportingPeriod", v.getReportingPeriod());
        return m;
    }

    private Map<String, Object> toExceptionDto(ExceptionMaster e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("exceptionId", e.getExceptionId());
        m.put("id", "EXC" + String.format("%03d", e.getExceptionId()));
        m.put("riskId", e.getRiskCode() != null ? e.getRiskCode() : ("RSK" + String.format("%03d", e.getRiskId())));
        m.put("riskType", e.getRiskCategory());
        m.put("metric", e.getMetricName());
        m.put("current", e.getCurrentValue());
        m.put("previous", e.getPreviousValue());
        m.put("variance", e.getVariancePercentage());
        m.put("severity", e.getSeverity());
        m.put("status", mapExceptionUiStatus(e.getStatus()));
        m.put("dbStatus", e.getStatus());
        m.put("owner", e.getAssignedToName() != null ? e.getAssignedToName() : "Unassigned");
        m.put("assignedTo", e.getAssignedTo());
        m.put("createdAt", e.getCreatedAt() != null ? e.getCreatedAt().toString() : null);
        m.put("source", e.getVarianceDetailId() != null ? "Variance Analysis" : "Risk Reconciliation");
        return m;
    }

    private String mapExceptionUiStatus(String dbStatus) {
        if ("IN_PROGRESS".equals(dbStatus)) return "ASSIGNED";
        if ("UNDER_INVESTIGATION".equals(dbStatus)) return "INVESTIGATION";
        if ("PENDING_APPROVAL".equals(dbStatus) || "RESOLVED".equals(dbStatus)) return "APPROVAL";
        return dbStatus;
    }

    private Map<String, Object> toInvestigationDto(InvestigationCase ic) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("investigationId", ic.getInvestigationId());
        m.put("id", "INV" + String.format("%03d", ic.getInvestigationId()));
        m.put("exceptionIdNum", ic.getExceptionId());
        m.put("exceptionId", "EXC" + String.format("%03d", ic.getExceptionId()));
        m.put("riskId", ic.getRiskCode() != null ? ic.getRiskCode() : "-");
        m.put("riskType", ic.getRiskCategory() != null ? ic.getRiskCategory() : "-");
        m.put("metric", ic.getMetricName() != null ? ic.getMetricName() : "-");
        m.put("variance", ic.getVariancePercentage());
        m.put("severity", ic.getSeverity());
        m.put("owner", ic.getOwnerName() != null ? ic.getOwnerName() : "-");
        m.put("status", mapInvestigationUiStatus(ic));
        m.put("dbStatus", ic.getInvestigationStatus());
        m.put("rootCauseId", ic.getRootCauseId());
        m.put("rootCauseType", ic.getRootCauseType());
        m.put("rootCause", ic.getRootCauseDescription() != null ? ic.getRootCauseDescription() : "");
        m.put("correctiveAction", ic.getRemediationPlan() != null ? ic.getRemediationPlan() : "");
        m.put("evidenceCount", ic.getEvidenceCount());
        m.put("createdAt", ic.getCreatedAt() != null ? ic.getCreatedAt().toString() : null);
        return m;
    }

    private String mapInvestigationUiStatus(InvestigationCase ic) {
        if ("CLOSED".equals(ic.getInvestigationStatus())) return "CLOSED";
        if ("COMPLETED".equals(ic.getInvestigationStatus()) && "VERIFIED".equals(ic.getVerificationStatus())) return "APPROVAL_READY";
        if ("PENDING_REVIEW".equals(ic.getInvestigationStatus())) return "PENDING_VERIFY";
        if ("IDENTIFIED".equals(ic.getRootCauseStatus()) || "VALIDATED".equals(ic.getRootCauseStatus())) return "ROOT_CAUSE_IDENTIFIED";
        return "INVESTIGATING";
    }

    private Map<String, Object> toEvidenceDto(EvidenceDocument d) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("evidenceId", d.getEvidenceId());
        m.put("id", "DOC" + String.format("%03d", d.getEvidenceId()));
        m.put("investigationId", d.getInvestigationId());
        m.put("caseId", d.getInvestigationId() != null ? ("INV" + String.format("%03d", d.getInvestigationId())) : "-");
        Long relEx = d.getRelatedExceptionId() != null ? d.getRelatedExceptionId() : d.getExceptionId();
        m.put("exceptionId", relEx != null ? ("EXC" + String.format("%03d", relEx)) : "-");
        m.put("fileName", d.getDocumentName());
        m.put("documentType", d.getDocumentType());
        m.put("description", "regvision-evidence".equals(d.getStorageBucket()) ? "-" : d.getStorageBucket());
        m.put("uploadedBy", d.getUploadedByName() != null ? d.getUploadedByName() : d.getCreatedBy());
        m.put("uploadedAt", d.getUploadedAt() != null ? d.getUploadedAt().toString() : null);
        m.put("fileSize", d.getFileSize());
        m.put("versionNo", d.getVersionNo());
        m.put("checksum", d.getChecksum());
        m.put("status", d.getVerificationStatus());
        m.put("verifiedBy", d.getVerifiedByName() != null ? d.getVerifiedByName() : "");
        m.put("verifiedAt", d.getVerifiedAt() != null ? d.getVerifiedAt().toString() : null);
        return m;
    }

    private Map<String, Object> toApprovalDto(ApprovalCase ac) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("approvalId", ac.getApprovalId());
        m.put("id", "APR" + String.format("%03d", ac.getApprovalId()));
        m.put("investigationIdNum", ac.getInvestigationId());
        m.put("investigationId", "INV" + String.format("%03d", ac.getInvestigationId()));
        m.put("exceptionIdNum", ac.getExceptionId());
        m.put("exceptionId", "EXC" + String.format("%03d", ac.getExceptionId()));
        m.put("riskId", ac.getRiskCode() != null ? ac.getRiskCode() : "-");
        m.put("riskType", ac.getRiskCategory());
        m.put("metric", ac.getMetricName());
        m.put("variance", ac.getVariancePercentage());
        m.put("owner", ac.getOwnerName() != null ? ac.getOwnerName() : "-");
        m.put("evidenceCount", ac.getEvidenceCount());
        m.put("stage", ac.getStageName());
        String uiStatus = mapApprovalUiStatus(ac);
        m.put("status", uiStatus);
        m.put("dbStatus", ac.getStatus());
        m.put("closureConfirmed", "CLOSED".equals(uiStatus));
        m.put("decision", resolveApprovalUiDecision(ac, uiStatus));
        m.put("approver", ac.getAssignedApproverName() != null ? ac.getAssignedApproverName() : "");
        m.put("comments", ac.getDecisionComments() != null ? ac.getDecisionComments() : "");
        m.put("history", parseHistory(ac.getDecisionHistory()));
        return m;
    }

    private String mapApprovalUiStatus(ApprovalCase ac) {
        if ("CLOSED".equals(ac.getExceptionStatus())) return "CLOSED";
        if ("IN_REVIEW".equals(ac.getStatus())) return "ESCALATED";
        if ("RETURNED".equals(ac.getStatus())) return "REWORK";
        return ac.getStatus();
    }

    private String resolveApprovalUiDecision(ApprovalCase ac, String uiStatus) {
        if ("CLOSED".equals(uiStatus)) return "Closed";
        if ("APPROVED".equals(uiStatus)) return "Final Approval";
        if ("REJECTED".equals(uiStatus)) return "Reject";
        if ("REWORK".equals(uiStatus)) return "Return For Rework";
        if ("ESCALATED".equals(uiStatus)) return "Escalate";
        if (ac.getDecisionComments() != null && ac.getDecisionComments().startsWith("Approved - Next Stage")) {
            return "Approved - Next Stage";
        }
        return "Awaiting";
    }

    private static final class MetricSnapshot {
        final long calculationId;
        final Long riskInputId;
        final String riskCategory;
        final String metricName;
        final BigDecimal calculatedValue;
        final LocalDate businessDate;
        final String currencyCode;

        MetricSnapshot(long calculationId, Long riskInputId, String riskCategory, String metricName,
                       BigDecimal calculatedValue, LocalDate businessDate, String currencyCode) {
            this.calculationId = calculationId;
            this.riskInputId = riskInputId;
            this.riskCategory = riskCategory;
            this.metricName = metricName;
            this.calculatedValue = calculatedValue;
            this.businessDate = businessDate;
            this.currencyCode = currencyCode;
        }
    }
}
