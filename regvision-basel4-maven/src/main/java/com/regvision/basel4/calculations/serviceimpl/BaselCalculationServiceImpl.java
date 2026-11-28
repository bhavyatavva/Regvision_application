package com.regvision.basel4.calculations.serviceimpl;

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
import com.regvision.basel4.calculations.entity.RwaExposureDetail;
import com.regvision.basel4.calculations.entity.RwaResult;
import com.regvision.basel4.calculations.service.BaselCalculationService;
import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.common.exception.BusinessRuleException;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.common.exception.ValidationException;
import com.regvision.basel4.common.util.JsonUtil;
import com.regvision.basel4.configmgmt.dao.SystemConfigurationDAO;
import com.regvision.basel4.configmgmt.daoimpl.SystemConfigurationDAOImpl;
import com.regvision.basel4.configmgmt.entity.SystemConfiguration;
import com.regvision.basel4.useraccess.dao.UserNotificationDAO;
import com.regvision.basel4.useraccess.daoimpl.UserNotificationDAOImpl;
import com.regvision.basel4.useraccess.entity.UserNotification;
import com.regvision.basel4.validation.dao.DqFileDAO;
import com.regvision.basel4.validation.dao.DqReportingReadinessDAO;
import com.regvision.basel4.validation.dao.ValidatedRiskInputDAO;
import com.regvision.basel4.validation.daoimpl.DqFileDAOImpl;
import com.regvision.basel4.validation.daoimpl.DqReportingReadinessDAOImpl;
import com.regvision.basel4.validation.daoimpl.ValidatedRiskInputDAOImpl;
import com.regvision.basel4.validation.entity.DqFile;
import com.regvision.basel4.validation.entity.DqReportingReadiness;
import com.regvision.basel4.validation.entity.ValidatedRiskInput;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class BaselCalculationServiceImpl implements BaselCalculationService {
    private static final BigDecimal PCT_100 = new BigDecimal("100");
    private static final BigDecimal LCR_INFLOW_CAP = new BigDecimal("0.75");
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final CalculationResultDAO calcDAO = new CalculationResultDAOImpl();
    private final RwaResultDAO rwaDAO = new RwaResultDAOImpl();
    private final LiquidityResultDAO liquidityDAO = new LiquidityResultDAOImpl();
    private final CapitalResultDAO capitalDAO = new CapitalResultDAOImpl();
    private final LeverageResultDAO leverageDAO = new LeverageResultDAOImpl();

    private final DqReportingReadinessDAO readinessDAO = new DqReportingReadinessDAOImpl();
    private final DqFileDAO dqFileDAO = new DqFileDAOImpl();
    private final ValidatedRiskInputDAO riskInputDAO = new ValidatedRiskInputDAOImpl();
    private final SystemConfigurationDAO sysConfigDAO = new SystemConfigurationDAOImpl();
    private final UserNotificationDAO notificationDAO = new UserNotificationDAOImpl();
    private final AuditService auditService = new AuditServiceImpl();

    @Override
    public List<Map<String, Object>> listEligibleReadiness(String domain) {
        List<DqReportingReadiness> all = readinessDAO.findAllLatest();
        Map<Long, DqFile> filesById = new LinkedHashMap<>();
        for (DqFile f : dqFileDAO.findAll()) {
            filesById.put(f.getFileId(), f);
        }

        List<Map<String, Object>> eligible = new ArrayList<>();
        ValidatedRiskInput.RiskDomain requestedDomain = null;
        if (domain != null && !domain.trim().isEmpty()) {
            try {
                requestedDomain = ValidatedRiskInput.RiskDomain.valueOf(domain.trim().toUpperCase());
            } catch (IllegalArgumentException ignored) {
                requestedDomain = null;
            }
        }

        for (DqReportingReadiness r : all) {
            if (!isEligibleStatus(r.getReadinessStatus())) {
                continue;
            }
            List<ValidatedRiskInput> inputs = riskInputDAO.findByReadinessId(r.getReadinessId());
            if (inputs.isEmpty()) {
                continue;
            }
            if (requestedDomain != null) {
                ValidatedRiskInput.RiskDomain target = requestedDomain;
                boolean matchesDomain = inputs.stream().anyMatch(i -> i.getRiskDomain() == target);
                if (!matchesDomain) continue;
            }
            DqFile f = filesById.get(r.getFileId());
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("readinessId", r.getReadinessId());
            item.put("fileId", r.getFileId());
            item.put("fileName", f != null ? f.getFileName() : ("File #" + r.getFileId()));
            item.put("readinessStatus", r.getReadinessStatus().name());
            item.put("dqScore", r.getDqScore());
            item.put("inputCount", inputs.size());
            item.put("riskDomains", inputs.stream().map(i -> i.getRiskDomain().name()).distinct().toArray(String[]::new));
            eligible.add(item);
        }
        return eligible;
    }

    @Override
    public Map<String, Object> runRwaCalculation(SessionUser actor, Long readinessId, String bankName,
                                                 String reportingPeriod, LocalDate businessDate,
                                                 String rerunReason, String ip) {
        validateHeaderParams(bankName, reportingPeriod, businessDate);
        ReadinessSelection selection = resolveInputsForDomain(readinessId, ValidatedRiskInput.RiskDomain.RWA);
        List<ValidatedRiskInput> inputs = selection.inputs;
        String currency = resolveCurrency(inputs);

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                CalculationResult calc = insertCalculationHeader(
                    conn, actor, selection.readinessId, CalculationResult.CalculationType.RWA,
                    bankName, reportingPeriod, businessDate, currency, rerunReason
                );

                BigDecimal creditRwa = BigDecimal.ZERO;
                BigDecimal marketRwa = BigDecimal.ZERO;
                BigDecimal operationalRwa = BigDecimal.ZERO;
                List<RwaExposureDetail> detailRows = new ArrayList<>();
                Set<String> seenKeys = new HashSet<>();

                long fallbackExpSeq = 900000L;
                for (ValidatedRiskInput in : inputs) {
                    BigDecimal amount = nonNeg(in.getExposureAmount());
                    BigDecimal rw = nonNeg(in.getRiskWeight());
                    BigDecimal rwa = amount.multiply(rw).setScale(2, RoundingMode.HALF_UP);
                    String catLabel = normalizeRwaCategory(in.getRiskCategory());

                    if ("Credit Risk".equals(catLabel)) creditRwa = creditRwa.add(rwa);
                    else if ("Market Risk".equals(catLabel)) marketRwa = marketRwa.add(rwa);
                    else if ("Operational Risk".equals(catLabel)) operationalRwa = operationalRwa.add(rwa);
                    else creditRwa = creditRwa.add(rwa);

                    long expId = in.getExposureId() != null && in.getExposureId() > 0 ? in.getExposureId() : (++fallbackExpSeq);
                    String uniqueKey = expId + "|" + catLabel;
                    while (seenKeys.contains(uniqueKey)) {
                        expId = ++fallbackExpSeq;
                        uniqueKey = expId + "|" + catLabel;
                    }
                    seenKeys.add(uniqueKey);

                    RwaExposureDetail d = new RwaExposureDetail();
                    d.setRwaInputId(in.getRiskInputId());
                    d.setExposureId(expId);
                    d.setRiskCategory(catLabel);
                    d.setExposureType(in.getExposureType() != null ? in.getExposureType() : "General Exposure");
                    d.setExposureAmount(amount.setScale(2, RoundingMode.HALF_UP));
                    d.setRiskWeight(rw.setScale(4, RoundingMode.HALF_UP));
                    d.setCalculatedRwa(rwa);
                    d.setCurrencyCode(in.getCurrencyCode() != null ? in.getCurrencyCode() : currency);
                    detailRows.add(d);
                }

                BigDecimal totalRwa = creditRwa.add(marketRwa).add(operationalRwa).setScale(2, RoundingMode.HALF_UP);
                RwaResult rwaResult = new RwaResult();
                rwaResult.setCalculationId(calc.getCalculationId());
                rwaResult.setCreditRiskRwa(creditRwa.setScale(2, RoundingMode.HALF_UP));
                rwaResult.setMarketRiskRwa(marketRwa.setScale(2, RoundingMode.HALF_UP));
                rwaResult.setOperationalRiskRwa(operationalRwa.setScale(2, RoundingMode.HALF_UP));
                rwaResult.setTotalRwa(totalRwa);
                rwaResult.setCurrencyCode(currency);
                rwaResult = rwaDAO.create(conn, rwaResult);

                for (RwaExposureDetail d : detailRows) {
                    d.setRwaResultId(rwaResult.getRwaResultId());
                }
                rwaDAO.insertDetails(conn, detailRows);
                calcDAO.updateRwaResultId(conn, calc.getCalculationId(), rwaResult.getRwaResultId());
                calc.setRwaResultId(rwaResult.getRwaResultId());

                auditService.logInTransaction(
                    conn, actor, "BASEL_CALC", "EXECUTE_RWA", "CALCULATION_RESULTS",
                    String.valueOf(calc.getCalculationId()), null,
                    "{\"totalRwa\":" + totalRwa + ",\"runSeq\":" + calc.getRunSeq() + "}",
                    "SUCCESS", "Executed RWA calculation for " + bankName + " (" + reportingPeriod + ")", ip
                );
                conn.commit();
                return toRwaDto(calc, rwaResult, detailRows, Collections.emptyList());
            } catch (Exception e) {
                conn.rollback();
                if (e instanceof BusinessRuleException) throw (BusinessRuleException) e;
                if (e instanceof ValidationException) throw (ValidationException) e;
                throw new DataAccessException("Failed to execute RWA calculation: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database connection error during RWA calculation: " + e.getMessage(), e);
        }
    }

    @Override
    public Map<String, Object> runLiquidityCalculation(SessionUser actor, Long readinessId, String bankName,
                                                       String reportingPeriod, LocalDate businessDate,
                                                       String rerunReason, String ip) {
        validateHeaderParams(bankName, reportingPeriod, businessDate);
        ReadinessSelection selection = resolveInputsForDomain(readinessId, ValidatedRiskInput.RiskDomain.LIQUIDITY);
        List<ValidatedRiskInput> inputs = selection.inputs;
        String currency = resolveCurrency(inputs);

        BigDecimal hqla = BigDecimal.ZERO;
        BigDecimal cashOutflows = BigDecimal.ZERO;
        BigDecimal cashInflows = BigDecimal.ZERO;
        BigDecimal asf = BigDecimal.ZERO;
        BigDecimal rsf = BigDecimal.ZERO;
        for (ValidatedRiskInput in : inputs) {
            hqla = hqla.add(nonNeg(in.getHqla()));
            cashOutflows = cashOutflows.add(nonNeg(in.getTotalCashOutflows()));
            cashInflows = cashInflows.add(nonNeg(in.getTotalCashInflows()));
            asf = asf.add(nonNeg(in.getAvailableStableFunding()));
            rsf = rsf.add(nonNeg(in.getRequiredStableFunding()));
        }
        hqla = hqla.setScale(2, RoundingMode.HALF_UP);
        cashOutflows = cashOutflows.setScale(2, RoundingMode.HALF_UP);
        cashInflows = cashInflows.setScale(2, RoundingMode.HALF_UP);
        asf = asf.setScale(2, RoundingMode.HALF_UP);
        rsf = rsf.setScale(2, RoundingMode.HALF_UP);

        BigDecimal cappedInflows = cashInflows.min(cashOutflows.multiply(LCR_INFLOW_CAP).setScale(2, RoundingMode.HALF_UP));
        BigDecimal netCashOutflows = cashOutflows.subtract(cappedInflows).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        BigDecimal lcrRatio = netCashOutflows.compareTo(BigDecimal.ZERO) > 0
            ? hqla.divide(netCashOutflows, 4, RoundingMode.HALF_UP)
            : BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        BigDecimal nsfrRatio = rsf.compareTo(BigDecimal.ZERO) > 0
            ? asf.divide(rsf, 4, RoundingMode.HALF_UP)
            : BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);

        List<String> warnings = new ArrayList<>();
        BigDecimal minLcrPct = getConfigDecimal("BASEL_CALC", "liquidity.min.lcr", new BigDecimal("100.00"));
        BigDecimal minNsfrPct = getConfigDecimal("BASEL_CALC", "liquidity.min.nsfr", new BigDecimal("100.00"));
        if (lcrRatio.multiply(PCT_100).compareTo(minLcrPct) < 0) {
            warnings.add("LCR " + lcrRatio.multiply(PCT_100).setScale(2, RoundingMode.HALF_UP) + "% is below configured threshold " + minLcrPct + "%.");
        }
        if (nsfrRatio.multiply(PCT_100).compareTo(minNsfrPct) < 0) {
            warnings.add("NSFR " + nsfrRatio.multiply(PCT_100).setScale(2, RoundingMode.HALF_UP) + "% is below configured threshold " + minNsfrPct + "%.");
        }

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                CalculationResult calc = insertCalculationHeader(
                    conn, actor, selection.readinessId, CalculationResult.CalculationType.LIQUIDITY,
                    bankName, reportingPeriod, businessDate, currency, rerunReason
                );

                LiquidityResult res = new LiquidityResult();
                res.setCalculationId(calc.getCalculationId());
                res.setLiquidityInputId(inputs.get(0).getRiskInputId());
                res.setHqla(hqla);
                res.setTotalCashOutflows(cashOutflows);
                res.setTotalCashInflows(cashInflows);
                res.setNetCashOutflows(netCashOutflows);
                res.setAvailableStableFunding(asf);
                res.setRequiredStableFunding(rsf);
                res.setLcrRatio(lcrRatio);
                res.setNsfrRatio(nsfrRatio);
                res.setCurrencyCode(currency);
                res = liquidityDAO.create(conn, res);

                auditService.logInTransaction(
                    conn, actor, "BASEL_CALC", "EXECUTE_LIQUIDITY", "CALCULATION_RESULTS",
                    String.valueOf(calc.getCalculationId()), null,
                    "{\"lcrRatio\":" + lcrRatio + ",\"nsfrRatio\":" + nsfrRatio + "}",
                    "SUCCESS", "Executed Liquidity calculation for " + bankName + " (" + reportingPeriod + ")", ip
                );
                conn.commit();

                if (!warnings.isEmpty() && actor != null) {
                    sendThresholdAlert(actor.getUserId(), "Liquidity Ratio Threshold Alert", String.join(" ", warnings), calc.getCalculationId());
                }
                return toLiquidityDto(calc, res, warnings);
            } catch (Exception e) {
                conn.rollback();
                if (e instanceof BusinessRuleException) throw (BusinessRuleException) e;
                throw new DataAccessException("Failed to execute Liquidity calculation: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database connection error during Liquidity calculation: " + e.getMessage(), e);
        }
    }

    @Override
    public Map<String, Object> runCapitalCalculation(SessionUser actor, Long readinessId, String bankName,
                                                     String reportingPeriod, LocalDate businessDate,
                                                     String rerunReason, String ip) {
        validateHeaderParams(bankName, reportingPeriod, businessDate);
        ReadinessSelection selection = resolveInputsForDomain(readinessId, ValidatedRiskInput.RiskDomain.CAPITAL);
        List<ValidatedRiskInput> inputs = selection.inputs;
        String currency = resolveCurrency(inputs);

        RwaResult latestRwa = rwaDAO.findLatest().orElseThrow(() ->
            new BusinessRuleException("No completed RWA calculation exists yet. Please execute RWA Calculation before Capital Calculation."));

        BigDecimal cet1 = BigDecimal.ZERO;
        BigDecimal at1 = BigDecimal.ZERO;
        BigDecimal tier2 = BigDecimal.ZERO;
        for (ValidatedRiskInput in : inputs) {
            cet1 = cet1.add(nonNeg(in.getCet1Capital()));
            at1 = at1.add(nonNeg(in.getAdditionalTier1Capital()));
            tier2 = tier2.add(nonNeg(in.getTier2Capital()));
        }
        cet1 = cet1.setScale(2, RoundingMode.HALF_UP);
        at1 = at1.setScale(2, RoundingMode.HALF_UP);
        tier2 = tier2.setScale(2, RoundingMode.HALF_UP);
        BigDecimal tier1 = cet1.add(at1).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalCap = tier1.add(tier2).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalRwa = nonNeg(latestRwa.getTotalRwa()).setScale(2, RoundingMode.HALF_UP);

        BigDecimal cet1Ratio = totalRwa.compareTo(BigDecimal.ZERO) > 0 ? cet1.divide(totalRwa, 4, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        BigDecimal tier1Ratio = totalRwa.compareTo(BigDecimal.ZERO) > 0 ? tier1.divide(totalRwa, 4, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        BigDecimal car = totalRwa.compareTo(BigDecimal.ZERO) > 0 ? totalCap.divide(totalRwa, 4, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);

        List<String> warnings = new ArrayList<>();
        BigDecimal minCet1 = getConfigDecimal("BASEL_CALC", "capital.min.cet1_ratio", new BigDecimal("4.50"));
        BigDecimal minTier1 = getConfigDecimal("BASEL_CALC", "capital.min.tier1_ratio", new BigDecimal("6.00"));
        BigDecimal minCar = getConfigDecimal("BASEL_CALC", "capital.min.car_ratio", new BigDecimal("8.00"));
        if (cet1Ratio.multiply(PCT_100).compareTo(minCet1) < 0) warnings.add("CET1 Ratio is below minimum " + minCet1 + "%.");
        if (tier1Ratio.multiply(PCT_100).compareTo(minTier1) < 0) warnings.add("Tier 1 Ratio is below minimum " + minTier1 + "%.");
        if (car.multiply(PCT_100).compareTo(minCar) < 0) warnings.add("CAR is below minimum " + minCar + "%.");

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                CalculationResult calc = insertCalculationHeader(
                    conn, actor, selection.readinessId, CalculationResult.CalculationType.CAPITAL,
                    bankName, reportingPeriod, businessDate, currency, rerunReason
                );

                CapitalResult res = new CapitalResult();
                res.setCalculationId(calc.getCalculationId());
                res.setCapitalInputId(inputs.get(0).getRiskInputId());
                res.setRwaResultId(latestRwa.getRwaResultId());
                res.setRwaCalculationId(latestRwa.getCalculationId());
                res.setCet1Capital(cet1);
                res.setAdditionalTier1Capital(at1);
                res.setTier1Capital(tier1);
                res.setTier2Capital(tier2);
                res.setTotalCapital(totalCap);
                res.setTotalRwa(totalRwa);
                res.setCet1Ratio(cet1Ratio);
                res.setTier1Ratio(tier1Ratio);
                res.setCapitalAdequacyRatio(car);
                res.setCurrencyCode(currency);
                res = capitalDAO.create(conn, res);

                calcDAO.updateRwaResultId(conn, calc.getCalculationId(), latestRwa.getRwaResultId());
                calc.setRwaResultId(latestRwa.getRwaResultId());

                auditService.logInTransaction(
                    conn, actor, "BASEL_CALC", "EXECUTE_CAPITAL", "CALCULATION_RESULTS",
                    String.valueOf(calc.getCalculationId()), null,
                    "{\"car\":" + car + ",\"rwaResultId\":" + latestRwa.getRwaResultId() + "}",
                    "SUCCESS", "Executed Capital Adequacy calculation for " + bankName + " (" + reportingPeriod + ")", ip
                );
                conn.commit();

                if (!warnings.isEmpty() && actor != null) {
                    sendThresholdAlert(actor.getUserId(), "Capital Adequacy Threshold Alert", String.join(" ", warnings), calc.getCalculationId());
                }
                return toCapitalDto(calc, res, warnings);
            } catch (Exception e) {
                conn.rollback();
                if (e instanceof BusinessRuleException) throw (BusinessRuleException) e;
                throw new DataAccessException("Failed to execute Capital calculation: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database connection error during Capital calculation: " + e.getMessage(), e);
        }
    }

    @Override
    public Map<String, Object> runLeverageCalculation(SessionUser actor, Long readinessId, String bankName,
                                                      String reportingPeriod, LocalDate businessDate,
                                                      String rerunReason, String ip) {
        validateHeaderParams(bankName, reportingPeriod, businessDate);
        ReadinessSelection selection = resolveInputsForDomain(readinessId, ValidatedRiskInput.RiskDomain.LEVERAGE);
        List<ValidatedRiskInput> inputs = selection.inputs;
        String currency = resolveCurrency(inputs);

        CapitalResult latestCapital = capitalDAO.findLatest().orElseThrow(() ->
            new BusinessRuleException("No completed Capital calculation exists yet. Please execute Capital Calculation before Leverage Calculation."));

        BigDecimal cet1 = BigDecimal.ZERO;
        BigDecimal at1 = BigDecimal.ZERO;
        BigDecimal onBal = BigDecimal.ZERO;
        BigDecimal offBal = BigDecimal.ZERO;
        BigDecimal deriv = BigDecimal.ZERO;
        BigDecimal sft = BigDecimal.ZERO;
        for (ValidatedRiskInput in : inputs) {
            cet1 = cet1.add(nonNeg(in.getCet1Capital()));
            at1 = at1.add(nonNeg(in.getAdditionalTier1Capital()));
            onBal = onBal.add(nonNeg(in.getOnBalanceSheetExposure()));
            offBal = offBal.add(nonNeg(in.getOffBalanceSheetExposure()));
            deriv = deriv.add(nonNeg(in.getDerivativeExposure()));
            sft = sft.add(nonNeg(in.getSftExposure()));
        }
        if (cet1.compareTo(BigDecimal.ZERO) == 0 && at1.compareTo(BigDecimal.ZERO) == 0) {
            cet1 = nonNeg(latestCapital.getCet1Capital());
            at1 = nonNeg(latestCapital.getAdditionalTier1Capital());
        }
        cet1 = cet1.setScale(2, RoundingMode.HALF_UP);
        at1 = at1.setScale(2, RoundingMode.HALF_UP);
        BigDecimal tier1 = cet1.add(at1).setScale(2, RoundingMode.HALF_UP);
        onBal = onBal.setScale(2, RoundingMode.HALF_UP);
        offBal = offBal.setScale(2, RoundingMode.HALF_UP);
        deriv = deriv.setScale(2, RoundingMode.HALF_UP);
        sft = sft.setScale(2, RoundingMode.HALF_UP);

        BigDecimal totalExposure = onBal.add(offBal).add(deriv).add(sft).setScale(2, RoundingMode.HALF_UP);
        BigDecimal levRatio = totalExposure.compareTo(BigDecimal.ZERO) > 0
            ? tier1.divide(totalExposure, 4, RoundingMode.HALF_UP)
            : BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);

        List<String> warnings = new ArrayList<>();
        BigDecimal minLev = getConfigDecimal("BASEL_CALC", "leverage.min.ratio", new BigDecimal("3.00"));
        if (levRatio.multiply(PCT_100).compareTo(minLev) < 0) {
            warnings.add("Leverage Ratio " + levRatio.multiply(PCT_100).setScale(2, RoundingMode.HALF_UP) + "% is below minimum " + minLev + "%.");
        }

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                CalculationResult calc = insertCalculationHeader(
                    conn, actor, selection.readinessId, CalculationResult.CalculationType.LEVERAGE,
                    bankName, reportingPeriod, businessDate, currency, rerunReason
                );

                LeverageResult res = new LeverageResult();
                res.setCalculationId(calc.getCalculationId());
                res.setLeverageInputId(inputs.get(0).getRiskInputId());
                res.setCapitalResultId(latestCapital.getCapitalResultId());
                res.setCet1Capital(cet1);
                res.setAdditionalTier1Capital(at1);
                res.setTier1Capital(tier1);
                res.setOnBalanceSheetExposure(onBal);
                res.setOffBalanceSheetExposure(offBal);
                res.setDerivativeExposure(deriv);
                res.setSftExposure(sft);
                res.setTotalExposureMeasure(totalExposure);
                res.setLeverageRatio(levRatio);
                res.setCurrencyCode(currency);
                res = leverageDAO.create(conn, res);

                auditService.logInTransaction(
                    conn, actor, "BASEL_CALC", "EXECUTE_LEVERAGE", "CALCULATION_RESULTS",
                    String.valueOf(calc.getCalculationId()), null,
                    "{\"leverageRatio\":" + levRatio + ",\"capitalResultId\":" + latestCapital.getCapitalResultId() + "}",
                    "SUCCESS", "Executed Leverage Ratio calculation for " + bankName + " (" + reportingPeriod + ")", ip
                );
                conn.commit();

                if (!warnings.isEmpty() && actor != null) {
                    sendThresholdAlert(actor.getUserId(), "Leverage Ratio Threshold Alert", String.join(" ", warnings), calc.getCalculationId());
                }
                return toLeverageDto(calc, res, warnings);
            } catch (Exception e) {
                conn.rollback();
                if (e instanceof BusinessRuleException) throw (BusinessRuleException) e;
                throw new DataAccessException("Failed to execute Leverage calculation: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database connection error during Leverage calculation: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Map<String, Object>> listRepository(String bankName, String type, String period, String status, String search) {
        List<CalculationResult> headers = calcDAO.findAll(bankName, type, period, status, search);
        List<Map<String, Object>> rows = new ArrayList<>(headers.size());
        for (CalculationResult c : headers) {
            rows.add(buildRepositoryRecord(c));
        }
        return rows;
    }

    @Override
    public Map<String, Object> getCalculationDetail(long calculationId) {
        CalculationResult calc = calcDAO.findById(calculationId)
            .orElseThrow(() -> new ValidationException("Calculation #" + calculationId + " not found."));
        return buildRepositoryRecord(calc);
    }

    @Override
    public void deleteCalculation(SessionUser actor, long calculationId, String ip) {
        CalculationResult existing = calcDAO.findById(calculationId)
            .orElseThrow(() -> new ValidationException("Calculation #" + calculationId + " not found."));

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                boolean deleted = calcDAO.deleteById(conn, calculationId);
                if (!deleted) {
                    throw new ValidationException("Calculation #" + calculationId + " could not be deleted.");
                }
                auditService.logInTransaction(
                    conn, actor, "BASEL_CALC", "DELETE_CALCULATION", "CALCULATION_RESULTS",
                    String.valueOf(calculationId),
                    "{\"type\":\"" + existing.getCalculationType() + "\",\"bank\":\"" + existing.getBankName() + "\"}",
                    null, "SUCCESS", "Deleted calculation #" + calculationId, ip
                );
                conn.commit();
            } catch (Exception e) {
                conn.rollback();
                if (e instanceof BusinessRuleException) throw (BusinessRuleException) e;
                if (e instanceof ValidationException) throw (ValidationException) e;
                throw new DataAccessException("Failed to delete calculation: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database connection error during calculation deletion: " + e.getMessage(), e);
        }
    }

    private Map<String, Object> buildRepositoryRecord(CalculationResult c) {
        if (c.getCalculationType() == CalculationResult.CalculationType.RWA) {
            Optional<RwaResult> rwaOpt = rwaDAO.findByCalculationId(c.getCalculationId());
            if (rwaOpt.isPresent()) {
                List<RwaExposureDetail> details = rwaDAO.findDetailsByRwaResultId(rwaOpt.get().getRwaResultId());
                return toRwaDto(c, rwaOpt.get(), details, Collections.emptyList());
            }
        } else if (c.getCalculationType() == CalculationResult.CalculationType.LIQUIDITY) {
            Optional<LiquidityResult> liqOpt = liquidityDAO.findByCalculationId(c.getCalculationId());
            if (liqOpt.isPresent()) {
                return toLiquidityDto(c, liqOpt.get(), Collections.emptyList());
            }
        } else if (c.getCalculationType() == CalculationResult.CalculationType.CAPITAL) {
            Optional<CapitalResult> capOpt = capitalDAO.findByCalculationId(c.getCalculationId());
            if (capOpt.isPresent()) {
                return toCapitalDto(c, capOpt.get(), Collections.emptyList());
            }
        } else if (c.getCalculationType() == CalculationResult.CalculationType.LEVERAGE) {
            Optional<LeverageResult> levOpt = leverageDAO.findByCalculationId(c.getCalculationId());
            if (levOpt.isPresent()) {
                return toLeverageDto(c, levOpt.get(), Collections.emptyList());
            }
        }
        Map<String, Object> dto = baseHeaderDto(c);
        dto.put("metrics", Collections.emptyMap());
        dto.put("details", Collections.emptyMap());
        return dto;
    }

    private CalculationResult insertCalculationHeader(Connection conn, SessionUser actor, long readinessId,
                                                      CalculationResult.CalculationType type, String bankName,
                                                      String reportingPeriod, LocalDate businessDate,
                                                      String currency, String rerunReason) {
        int maxSeq = calcDAO.findMaxRunSeq(conn, readinessId, type);
        int nextSeq = maxSeq + 1;
        Long parentId = null;
        String resolvedReason = null;
        if (nextSeq > 1) {
            parentId = calcDAO.findLatestByReadinessAndType(readinessId, type)
                .map(CalculationResult::getCalculationId)
                .orElse(null);
            resolvedReason = (rerunReason != null && !rerunReason.trim().isEmpty())
                ? rerunReason.trim()
                : "Scheduled / interactive recalculation run #" + nextSeq;
        }

        OffsetDateTime now = OffsetDateTime.now();
        Map<String, Object> histItem = new LinkedHashMap<>();
        histItem.put("runSeq", nextSeq);
        histItem.put("timestamp", now.toString());
        histItem.put("actor", actor != null ? actor.getEmployeeId() : "SYSTEM");
        histItem.put("status", "COMPLETED");
        histItem.put("reason", resolvedReason != null ? resolvedReason : "Initial execution");

        CalculationResult calc = new CalculationResult();
        calc.setReadinessId(readinessId);
        calc.setParentCalculationId(parentId);
        calc.setRunSeq(nextSeq);
        calc.setRerunReason(resolvedReason);
        calc.setCalculationType(type);
        calc.setMethodologyVersion("BASEL_IV_V1");
        calc.setEngineVersion("CALC_ENGINE_V1");
        calc.setBankName(bankName.trim());
        calc.setReportingPeriod(reportingPeriod.trim());
        calc.setBusinessDate(businessDate);
        calc.setCurrencyCode(currency);
        calc.setExecutionTimestamp(now);
        calc.setStatus(CalculationResult.Status.COMPLETED);
        calc.setExecutedBy(actor != null ? actor.getUserId() : null);
        calc.setExecutionHistory(JsonUtil.toJson(Collections.singletonList(histItem)));
        return calcDAO.create(conn, calc);
    }

    private ReadinessSelection resolveInputsForDomain(Long requestedReadinessId, ValidatedRiskInput.RiskDomain domain) {
        if (requestedReadinessId != null && requestedReadinessId > 0) {
            DqReportingReadiness readiness = readinessDAO.findById(requestedReadinessId)
                .orElseThrow(() -> new ValidationException("Readiness record #" + requestedReadinessId + " not found."));
            if (!isEligibleStatus(readiness.getReadinessStatus())) {
                throw new BusinessRuleException("Readiness #" + requestedReadinessId + " is " + readiness.getReadinessStatus() + " and is not eligible for calculation.");
            }
            List<ValidatedRiskInput> matching = new ArrayList<>();
            for (ValidatedRiskInput in : riskInputDAO.findByReadinessId(requestedReadinessId)) {
                if (in.getRiskDomain() == domain) matching.add(in);
            }
            if (matching.isEmpty()) {
                throw new BusinessRuleException("Readiness #" + requestedReadinessId + " contains no validated " + domain + " inputs.");
            }
            return new ReadinessSelection(requestedReadinessId, matching);
        }

        List<DqReportingReadiness> latestAll = readinessDAO.findAllLatest();
        for (DqReportingReadiness r : latestAll) {
            if (!isEligibleStatus(r.getReadinessStatus())) continue;
            List<ValidatedRiskInput> matching = new ArrayList<>();
            for (ValidatedRiskInput in : riskInputDAO.findByReadinessId(r.getReadinessId())) {
                if (in.getRiskDomain() == domain) matching.add(in);
            }
            if (!matching.isEmpty()) {
                return new ReadinessSelection(r.getReadinessId(), matching);
            }
        }

        List<ValidatedRiskInput> byDomain = riskInputDAO.findByDomain(domain);
        if (!byDomain.isEmpty()) {
            long firstReadiness = byDomain.get(0).getReadinessId();
            Optional<DqReportingReadiness> rOpt = readinessDAO.findById(firstReadiness);
            if (rOpt.isPresent() && isEligibleStatus(rOpt.get().getReadinessStatus())) {
                List<ValidatedRiskInput> grouped = new ArrayList<>();
                for (ValidatedRiskInput in : byDomain) {
                    if (in.getReadinessId() == firstReadiness) grouped.add(in);
                }
                return new ReadinessSelection(firstReadiness, grouped);
            }
        }

        throw new BusinessRuleException("No READY/APPROVED validated risk inputs found for " + domain + ". Please upload, validate, and approve DQ readiness first.");
    }

    private boolean isEligibleStatus(DqReportingReadiness.ReadinessStatus status) {
        return status == DqReportingReadiness.ReadinessStatus.READY
            || status == DqReportingReadiness.ReadinessStatus.APPROVED
            || status == DqReportingReadiness.ReadinessStatus.OVERRIDDEN;
    }

    private void validateHeaderParams(String bankName, String reportingPeriod, LocalDate businessDate) {
        if (bankName == null || bankName.trim().isEmpty()) {
            throw new ValidationException("Bank name is required.");
        }
        if (reportingPeriod == null || reportingPeriod.trim().isEmpty()) {
            throw new ValidationException("Reporting period is required.");
        }
        if (businessDate == null) {
            throw new ValidationException("Business date is required.");
        }
    }

    private String resolveCurrency(List<ValidatedRiskInput> inputs) {
        for (ValidatedRiskInput in : inputs) {
            if (in.getCurrencyCode() != null && in.getCurrencyCode().trim().length() == 3) {
                return in.getCurrencyCode().trim().toUpperCase();
            }
        }
        return "USD";
    }

    private String normalizeRwaCategory(String raw) {
        if (raw == null) return "Credit Risk";
        String upper = raw.trim().toUpperCase();
        if (upper.contains("MARKET")) return "Market Risk";
        if (upper.contains("OPER")) return "Operational Risk";
        return "Credit Risk";
    }

    private BigDecimal nonNeg(BigDecimal v) {
        return v == null || v.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : v;
    }

    private BigDecimal getConfigDecimal(String moduleCode, String key, BigDecimal fallback) {
        try {
            Optional<SystemConfiguration> cfg = sysConfigDAO.findActiveByKey(moduleCode, key);
            if (cfg.isPresent() && cfg.get().getConfigValue() != null) {
                return new BigDecimal(cfg.get().getConfigValue().trim());
            }
        } catch (Exception ignored) {
        }
        return fallback;
    }

    private void sendThresholdAlert(long userId, String title, String msg, long calculationId) {
        try {
            UserNotification n = new UserNotification();
            n.setUserId(userId);
            n.setNotificationType("SYSTEM_ALERT");
            n.setNotificationTitle(title);
            n.setNotificationMessage(msg);
            n.setPriority("HIGH");
            n.setRelatedEntityType("CALCULATION_RESULTS");
            n.setRelatedEntityId(calculationId);
            notificationDAO.create(n);
        } catch (Exception ignored) {
        }
    }

    private Map<String, Object> baseHeaderDto(CalculationResult c) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("calculationId", c.getCalculationId());
        map.put("readinessId", c.getReadinessId());
        map.put("runSeq", c.getRunSeq());
        map.put("bank", c.getBankName());
        map.put("bankName", c.getBankName());
        map.put("type", formatTypeDisplay(c.getCalculationType()));
        map.put("calculationType", c.getCalculationType().name());
        map.put("reportingPeriod", c.getReportingPeriod());
        map.put("businessDate", c.getBusinessDate() != null ? c.getBusinessDate().toString() : null);
        map.put("currencyCode", c.getCurrencyCode());
        map.put("executionDate", c.getExecutionTimestamp() != null ? c.getExecutionTimestamp().format(TS_FMT) : "");
        map.put("status", formatStatusDisplay(c.getStatus()));
        map.put("dbStatus", c.getStatus().name());
        return map;
    }

    private String formatTypeDisplay(CalculationResult.CalculationType t) {
        switch (t) {
            case RWA: return "RWA";
            case LIQUIDITY: return "Liquidity";
            case CAPITAL: return "Capital";
            case LEVERAGE: return "Leverage";
            default: return t.name();
        }
    }

    private String formatStatusDisplay(CalculationResult.Status s) {
        if (s == CalculationResult.Status.COMPLETED || s == CalculationResult.Status.SUCCESS) return "Completed";
        if (s == CalculationResult.Status.PENDING || s == CalculationResult.Status.RUNNING) return "Pending";
        return "Failed";
    }

    private Map<String, Object> toRwaDto(CalculationResult c, RwaResult r, List<RwaExposureDetail> details, List<String> warnings) {
        Map<String, Object> dto = baseHeaderDto(c);
        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("creditRiskRWA", r.getCreditRiskRwa());
        metrics.put("marketRiskRWA", r.getMarketRiskRwa());
        metrics.put("operationalRiskRWA", r.getOperationalRiskRwa());
        metrics.put("totalRWA", r.getTotalRwa());
        dto.put("metrics", metrics);

        List<Map<String, Object>> detailDtos = new ArrayList<>(details.size());
        for (RwaExposureDetail d : details) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("exposureId", d.getExposureId());
            row.put("category", d.getRiskCategory());
            row.put("exposureType", d.getExposureType());
            row.put("exposureAmount", d.getExposureAmount());
            row.put("riskWeightDecimal", d.getRiskWeight());
            row.put("riskWeight", d.getRiskWeight().multiply(PCT_100).setScale(2, RoundingMode.HALF_UP));
            row.put("calculatedRWA", d.getCalculatedRwa());
            detailDtos.add(row);
        }
        dto.put("details", detailDtos);
        dto.put("warnings", warnings);
        return dto;
    }

    private Map<String, Object> toLiquidityDto(CalculationResult c, LiquidityResult r, List<String> warnings) {
        Map<String, Object> dto = baseHeaderDto(c);
        BigDecimal lcrPct = r.getLcrRatio().multiply(PCT_100).setScale(2, RoundingMode.HALF_UP);
        BigDecimal nsfrPct = r.getNsfrRatio().multiply(PCT_100).setScale(2, RoundingMode.HALF_UP);

        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("hqla", r.getHqla());
        metrics.put("cashOutflows", r.getTotalCashOutflows());
        metrics.put("cashInflows", r.getTotalCashInflows());
        metrics.put("netCashOutflows", r.getNetCashOutflows());
        metrics.put("availableStableFunding", r.getAvailableStableFunding());
        metrics.put("requiredStableFunding", r.getRequiredStableFunding());
        metrics.put("lcr", lcrPct);
        metrics.put("nsfr", nsfrPct);
        metrics.put("lcrRatioDecimal", r.getLcrRatio());
        metrics.put("nsfrRatioDecimal", r.getNsfrRatio());
        dto.put("metrics", metrics);

        List<Map<String, Object>> rows = new ArrayList<>();
        rows.add(compRow("High Quality Liquid Assets (HQLA)", r.getHqla(), "Available liquid assets"));
        rows.add(compRow("Total Cash Outflows (30 Days)", r.getTotalCashOutflows(), "Expected cash outflows"));
        rows.add(compRow("Total Cash Inflows (30 Days)", r.getTotalCashInflows(), "Expected cash inflows (capped at 75% of outflows)"));
        rows.add(compRow("Net Cash Outflows", r.getNetCashOutflows(), "Outflows minus capped inflows"));
        rows.add(compRow("Available Stable Funding", r.getAvailableStableFunding(), "Available stable funding"));
        rows.add(compRow("Required Stable Funding", r.getRequiredStableFunding(), "Required stable funding"));
        dto.put("details", rows);
        dto.put("warnings", warnings);
        return dto;
    }

    private Map<String, Object> toCapitalDto(CalculationResult c, CapitalResult r, List<String> warnings) {
        Map<String, Object> dto = baseHeaderDto(c);
        BigDecimal cet1Pct = r.getCet1Ratio().multiply(PCT_100).setScale(2, RoundingMode.HALF_UP);
        BigDecimal tier1Pct = r.getTier1Ratio().multiply(PCT_100).setScale(2, RoundingMode.HALF_UP);
        BigDecimal carPct = r.getCapitalAdequacyRatio().multiply(PCT_100).setScale(2, RoundingMode.HALF_UP);

        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("cet1Capital", r.getCet1Capital());
        metrics.put("additionalTier1Capital", r.getAdditionalTier1Capital());
        metrics.put("tier1Capital", r.getTier1Capital());
        metrics.put("tier2Capital", r.getTier2Capital());
        metrics.put("totalCapital", r.getTotalCapital());
        metrics.put("riskWeightedAssets", r.getTotalRwa());
        metrics.put("cet1Ratio", cet1Pct);
        metrics.put("tier1Ratio", tier1Pct);
        metrics.put("car", carPct);
        metrics.put("rwaResultId", r.getRwaResultId());
        dto.put("metrics", metrics);

        List<Map<String, Object>> rows = new ArrayList<>();
        rows.add(compRow("Common Equity Tier 1 (CET1) Capital", r.getCet1Capital(), "Core equity capital"));
        rows.add(compRow("Additional Tier 1 Capital", r.getAdditionalTier1Capital(), "Additional Tier 1 instruments"));
        rows.add(compRow("Tier 1 Capital", r.getTier1Capital(), "CET1 + Additional Tier 1"));
        rows.add(compRow("Tier 2 Capital", r.getTier2Capital(), "Supplementary capital"));
        rows.add(compRow("Total Capital", r.getTotalCapital(), "Tier 1 + Tier 2"));
        rows.add(compRow("Risk Weighted Assets (RWA)", r.getTotalRwa(), "Linked RWA result #" + r.getRwaResultId()));
        dto.put("details", rows);
        dto.put("warnings", warnings);
        return dto;
    }

    private Map<String, Object> toLeverageDto(CalculationResult c, LeverageResult r, List<String> warnings) {
        Map<String, Object> dto = baseHeaderDto(c);
        BigDecimal levPct = r.getLeverageRatio().multiply(PCT_100).setScale(2, RoundingMode.HALF_UP);

        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("cet1Capital", r.getCet1Capital());
        metrics.put("additionalTier1Capital", r.getAdditionalTier1Capital());
        metrics.put("tier1Capital", r.getTier1Capital());
        metrics.put("totalExposure", r.getTotalExposureMeasure());
        metrics.put("leverageRatio", levPct);
        dto.put("metrics", metrics);

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("cet1Capital", r.getCet1Capital());
        details.put("additionalTier1Capital", r.getAdditionalTier1Capital());
        details.put("tier1Capital", r.getTier1Capital());
        details.put("onBalanceSheetExposure", r.getOnBalanceSheetExposure());
        details.put("offBalanceSheetExposure", r.getOffBalanceSheetExposure());
        details.put("derivativeExposure", r.getDerivativeExposure());
        details.put("securitiesFinancingExposure", r.getSftExposure());
        details.put("totalExposure", r.getTotalExposureMeasure());
        details.put("leverageRatio", levPct);
        dto.put("details", details);
        dto.put("warnings", warnings);
        return dto;
    }

    private Map<String, Object> compRow(String component, BigDecimal value, String description) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("component", component);
        row.put("value", value);
        row.put("description", description);
        return row;
    }

    private static final class ReadinessSelection {
        final long readinessId;
        final List<ValidatedRiskInput> inputs;

        ReadinessSelection(long readinessId, List<ValidatedRiskInput> inputs) {
            this.readinessId = readinessId;
            this.inputs = inputs;
        }
    }
}
