package com.regvision.basel4.configmgmt.serviceimpl;

import com.regvision.basel4.audit.service.AuditService;
import com.regvision.basel4.audit.serviceimpl.AuditServiceImpl;
import com.regvision.basel4.common.config.TransactionManager;
import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.common.exception.BusinessRuleException;
import com.regvision.basel4.common.exception.DuplicateRecordException;
import com.regvision.basel4.common.exception.ValidationException;
import com.regvision.basel4.common.util.ValidationUtil;
import com.regvision.basel4.configmgmt.dao.BankDAO;
import com.regvision.basel4.configmgmt.dao.CodeMasterDAO;
import com.regvision.basel4.configmgmt.dao.PlatformModuleDAO;
import com.regvision.basel4.configmgmt.dao.ReportRequestDAO;
import com.regvision.basel4.configmgmt.dao.ReportTemplateDAO;
import com.regvision.basel4.configmgmt.dao.RiskMetricMasterDAO;
import com.regvision.basel4.configmgmt.dao.SystemConfigurationDAO;
import com.regvision.basel4.configmgmt.daoimpl.BankDAOImpl;
import com.regvision.basel4.configmgmt.daoimpl.CodeMasterDAOImpl;
import com.regvision.basel4.configmgmt.daoimpl.PlatformModuleDAOImpl;
import com.regvision.basel4.configmgmt.daoimpl.ReportRequestDAOImpl;
import com.regvision.basel4.configmgmt.daoimpl.ReportTemplateDAOImpl;
import com.regvision.basel4.configmgmt.daoimpl.RiskMetricMasterDAOImpl;
import com.regvision.basel4.configmgmt.daoimpl.SystemConfigurationDAOImpl;
import com.regvision.basel4.configmgmt.entity.Bank;
import com.regvision.basel4.configmgmt.entity.CodeMaster;
import com.regvision.basel4.configmgmt.entity.PlatformModule;
import com.regvision.basel4.configmgmt.entity.ReportRequest;
import com.regvision.basel4.configmgmt.entity.ReportTemplate;
import com.regvision.basel4.configmgmt.entity.ReportTemplateVersion;
import com.regvision.basel4.configmgmt.entity.RiskMetricMaster;
import com.regvision.basel4.configmgmt.entity.SystemConfiguration;
import com.regvision.basel4.configmgmt.service.ConfigurationService;
import com.regvision.basel4.useraccess.dao.UserDAO;
import com.regvision.basel4.useraccess.dao.UserNotificationDAO;
import com.regvision.basel4.useraccess.daoimpl.UserDAOImpl;
import com.regvision.basel4.useraccess.daoimpl.UserNotificationDAOImpl;
import com.regvision.basel4.useraccess.entity.User;
import com.regvision.basel4.useraccess.entity.UserNotification;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ConfigurationServiceImpl implements ConfigurationService {
    private static final Pattern VERSION_PATTERN = Pattern.compile("v?(\\d+)\\.(\\d+)");

    private final PlatformModuleDAO moduleDAO;
    private final SystemConfigurationDAO configDAO;
    private final BankDAO bankDAO;
    private final CodeMasterDAO codeMasterDAO;
    private final RiskMetricMasterDAO riskMetricDAO;
    private final ReportTemplateDAO templateDAO;
    private final ReportRequestDAO requestDAO;
    private final AuditService auditService;
    private final UserDAO userDAO;
    private final UserNotificationDAO notificationDAO;

    public ConfigurationServiceImpl() {
        this(
            new PlatformModuleDAOImpl(),
            new SystemConfigurationDAOImpl(),
            new BankDAOImpl(),
            new CodeMasterDAOImpl(),
            new RiskMetricMasterDAOImpl(),
            new ReportTemplateDAOImpl(),
            new ReportRequestDAOImpl(),
            new AuditServiceImpl(),
            new UserDAOImpl(),
            new UserNotificationDAOImpl()
        );
    }

    public ConfigurationServiceImpl(PlatformModuleDAO moduleDAO, SystemConfigurationDAO configDAO,
                                    BankDAO bankDAO, CodeMasterDAO codeMasterDAO,
                                    RiskMetricMasterDAO riskMetricDAO, ReportTemplateDAO templateDAO,
                                    ReportRequestDAO requestDAO, AuditService auditService,
                                    UserDAO userDAO, UserNotificationDAO notificationDAO) {
        this.moduleDAO = moduleDAO;
        this.configDAO = configDAO;
        this.bankDAO = bankDAO;
        this.codeMasterDAO = codeMasterDAO;
        this.riskMetricDAO = riskMetricDAO;
        this.templateDAO = templateDAO;
        this.requestDAO = requestDAO;
        this.auditService = auditService;
        this.userDAO = userDAO;
        this.notificationDAO = notificationDAO;
    }

    @Override
    public List<PlatformModule> listModules() {
        return moduleDAO.findAll();
    }

    @Override
    public PlatformModule updateModuleStatus(SessionUser actor, long moduleId, String status, String ip) {
        String normalized = normalizeStatus(status);
        PlatformModule existing = moduleDAO.findById(moduleId)
            .orElseThrow(() -> new BusinessRuleException("Module not found: " + moduleId));

        if (normalized.equalsIgnoreCase(existing.getStatus())) {
            return existing;
        }

        TransactionManager.executeInTransaction(conn -> {
            moduleDAO.updateStatus(conn, moduleId, normalized, actor.getUsername());
            auditService.logInTransaction(
                conn, actor, "CONFIGURATION", "UPDATE", "MODULE",
                existing.getModuleCode(), existing.getStatus(), normalized,
                "SUCCESS", "Module status updated for " + existing.getModuleName(), ip
            );
            return null;
        });

        existing.setStatus(normalized);
        existing.setUpdatedBy(actor.getUsername());
        return existing;
    }

    @Override
    public List<SystemConfiguration> listConfigurations(String moduleCode) {
        String code = ValidationUtil.safeTrim(moduleCode);
        if (code.isEmpty() || "ALL".equalsIgnoreCase(code)) {
            return configDAO.findAll();
        }
        return configDAO.findByModuleCode(code);
    }

    @Override
    public SystemConfiguration createConfiguration(SessionUser actor, String moduleCode, String configKey,
                                                   String description, String value, String status, String ip) {
        String mCode = ValidationUtil.safeTrim(moduleCode);
        String key = ValidationUtil.safeTrim(configKey);
        String desc = ValidationUtil.safeTrim(description);
        String val = ValidationUtil.safeTrim(value);
        if (mCode.isEmpty() || key.isEmpty() || val.isEmpty()) {
            throw new ValidationException("Module code, configuration key, and configuration value are required.");
        }
        if (desc.isEmpty()) {
            desc = key;
        }
        String normStatus = normalizeStatus(status);

        moduleDAO.findByCode(mCode)
            .orElseThrow(() -> new ValidationException("Unknown module code: " + mCode));

        boolean dup = configDAO.findByModuleCode(mCode).stream()
            .anyMatch(c -> c.getConfigKey().equalsIgnoreCase(key));
        if (dup) {
            throw new DuplicateRecordException("Configuration key already exists for module " + mCode + ": " + key);
        }

        SystemConfiguration cfg = new SystemConfiguration();
        cfg.setModuleCode(mCode);
        cfg.setConfigKey(key);
        cfg.setConfigDescription(desc);
        cfg.setConfigValue(val);
        cfg.setStatus(normStatus);
        cfg.setCreatedBy(actor.getUsername());

        return TransactionManager.executeInTransaction(conn -> {
            SystemConfiguration saved = configDAO.create(conn, cfg);
            auditService.logInTransaction(
                conn, actor, "CONFIGURATION", "CREATE", "SYSTEM_CONFIGURATION",
                mCode + ":" + key, null, val, "SUCCESS",
                "System configuration created: " + desc, ip
            );
            return saved;
        });
    }

    @Override
    public SystemConfiguration updateConfiguration(SessionUser actor, long configId, String moduleCode,
                                                   String description, String value, String status, String ip) {
        SystemConfiguration existing = configDAO.findById(configId)
            .orElseThrow(() -> new BusinessRuleException("System configuration not found: " + configId));

        String mCode = ValidationUtil.safeTrim(moduleCode).isEmpty() ? existing.getModuleCode() : moduleCode.trim();
        String desc = ValidationUtil.safeTrim(description).isEmpty() ? existing.getConfigDescription() : description.trim();
        String val = ValidationUtil.safeTrim(value);
        if (val.isEmpty()) {
            throw new ValidationException("Configuration value cannot be empty.");
        }
        String normStatus = normalizeStatus(status);

        String oldVal = existing.getConfigValue() + " (" + existing.getStatus() + ")";
        existing.setModuleCode(mCode);
        existing.setConfigDescription(desc);
        existing.setConfigValue(val);
        existing.setStatus(normStatus);
        existing.setUpdatedBy(actor.getUsername());

        TransactionManager.executeInTransaction(conn -> {
            configDAO.update(conn, existing);
            auditService.logInTransaction(
                conn, actor, "CONFIGURATION", "UPDATE", "SYSTEM_CONFIGURATION",
                existing.getModuleCode() + ":" + existing.getConfigKey(),
                oldVal, val + " (" + normStatus + ")", "SUCCESS",
                "System configuration updated: " + desc, ip
            );
            return null;
        });
        return existing;
    }

    @Override
    public List<Bank> listBanks() {
        return bankDAO.findAllActive();
    }

    @Override
    public List<CodeMaster> listCodes(String type) {
        String t = ValidationUtil.safeTrim(type);
        return t.isEmpty() ? codeMasterDAO.findAllActive() : codeMasterDAO.findByType(t);
    }

    @Override
    public List<RiskMetricMaster> listRiskMetrics() {
        return riskMetricDAO.findAllActive();
    }

    @Override
    public List<ReportTemplate> listTemplates(boolean activeOnly) {
        return activeOnly ? templateDAO.findAllActive() : templateDAO.findAll();
    }

    @Override
    public List<ReportTemplateVersion> listTemplateVersions(String templateCode) {
        return templateDAO.findVersionsByCode(templateCode);
    }

    @Override
    public ReportTemplate createTemplate(SessionUser actor, String code, String name, String description,
                                         String content, String status, String ip) {
        String tplCode = ValidationUtil.safeTrim(code).toUpperCase(Locale.ROOT);
        String tplName = ValidationUtil.safeTrim(name);
        String tplDesc = ValidationUtil.safeTrim(description);
        if (tplCode.isEmpty() || tplName.isEmpty()) {
            throw new ValidationException("Template code and template name are required.");
        }
        if (templateDAO.findByCode(tplCode).isPresent()) {
            throw new DuplicateRecordException("A report template with code '" + tplCode + "' already exists.");
        }
        String tplContent = ValidationUtil.safeTrim(content);
        if (tplContent.isEmpty()) {
            tplContent = "# " + tplName + "\n\nReporting Period: {{reporting_period}}\nRegulator: {{regulator}}\n\n" +
                (tplDesc.isEmpty() ? "General Basel IV regulatory reporting template." : tplDesc);
        }
        String normStatus = normalizeStatus(status);
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        ReportTemplate tpl = new ReportTemplate();
        tpl.setTemplateCode(tplCode);
        tpl.setTemplateName(tplName);
        tpl.setDescription(tplDesc.isEmpty() ? "General Basel IV regulatory reporting template." : tplDesc);
        tpl.setTemplateContent(tplContent);
        tpl.setLatestVersion("v1.0");
        tpl.setStatus(normStatus);
        tpl.setCreatedBy(actor.getUsername());

        ReportTemplateVersion ver = new ReportTemplateVersion();
        ver.setTemplateCode(tplCode);
        ver.setTemplateName(tplName);
        ver.setDescription(tpl.getDescription());
        ver.setVersionNo("v1.0");
        ver.setTemplateContent(tplContent);
        ver.setStatus(normStatus);
        ver.setEffectiveFrom(now);
        ver.setLatest(true);
        ver.setCreatedBy(actor.getUsername());

        return TransactionManager.executeInTransaction(conn -> {
            ReportTemplate saved = templateDAO.createWithInitialVersion(conn, tpl, ver);
            auditService.logInTransaction(
                conn, actor, "CONFIGURATION", "CREATE", "REPORT_TEMPLATE",
                tplCode, null, "v1.0 (" + normStatus + ")", "SUCCESS",
                "Created report template " + tplName, ip
            );
            return saved;
        });
    }

    @Override
    public ReportTemplate updateTemplate(SessionUser actor, long templateId, String name, String description,
                                         String content, String status, String ip) {
        ReportTemplate existing = templateDAO.findById(templateId)
            .orElseThrow(() -> new BusinessRuleException("Report template not found: " + templateId));

        String tplName = ValidationUtil.safeTrim(name);
        String tplContent = ValidationUtil.safeTrim(content);
        String tplDesc = ValidationUtil.safeTrim(description);
        if (tplName.isEmpty() || tplContent.isEmpty()) {
            throw new ValidationException("Report template name and template content are required.");
        }

        String normStatus = normalizeStatus(status);
        String nextVer = incrementVersion(existing.getLatestVersion());
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        String oldVal = existing.getLatestVersion() + " (" + existing.getStatus() + ")";
        existing.setTemplateName(tplName);
        existing.setDescription(tplDesc.isEmpty() ? existing.getDescription() : tplDesc);
        existing.setTemplateContent(tplContent);
        existing.setLatestVersion(nextVer);
        existing.setStatus(normStatus);
        existing.setUpdatedBy(actor.getUsername());

        ReportTemplateVersion ver = new ReportTemplateVersion();
        ver.setTemplateCode(existing.getTemplateCode());
        ver.setTemplateName(tplName);
        ver.setDescription(existing.getDescription());
        ver.setVersionNo(nextVer);
        ver.setTemplateContent(tplContent);
        ver.setStatus(normStatus);
        ver.setEffectiveFrom(now);
        ver.setLatest(true);
        ver.setCreatedBy(actor.getUsername());

        TransactionManager.executeInTransaction(conn -> {
            templateDAO.updateAndAddVersion(conn, existing, ver);
            auditService.logInTransaction(
                conn, actor, "CONFIGURATION", "UPDATE", "REPORT_TEMPLATE",
                existing.getTemplateCode(), oldVal, nextVer + " (" + normStatus + ")",
                "SUCCESS", "Updated report template " + tplName, ip
            );
            return null;
        });
        return existing;
    }

    @Override
    public List<ReportRequest> listReportRequests() {
        return requestDAO.findAll();
    }

    @Override
    public ReportRequest createReportRequest(SessionUser actor, long bankId, String reportCode, String reportName,
                                             String description, String templateCode, String templateVersion,
                                             String reportingPeriod, String frequency, LocalDate periodStart,
                                             LocalDate periodEnd, LocalDate dueDate, String priority,
                                             String instructions, String statusAction, String ip) {
        String name = ValidationUtil.safeTrim(reportName);
        String tplCode = ValidationUtil.safeTrim(templateCode);
        if (name.isEmpty() || tplCode.isEmpty() || dueDate == null) {
            throw new ValidationException("Report name, active template, and due date are required.");
        }
        if (periodStart != null && periodEnd != null && periodEnd.isBefore(periodStart)) {
            throw new ValidationException("Reporting period end cannot be before reporting period start.");
        }

        long resolvedBankId = bankId > 0 ? bankId : (actor.getBankId() != null ? actor.getBankId() : resolveDefaultBankId());
        ReportTemplate tpl = templateDAO.findByCode(tplCode)
            .orElseThrow(() -> new ValidationException("Report template not found: " + tplCode));
        String ver = ValidationUtil.safeTrim(templateVersion).isEmpty() ? tpl.getLatestVersion() : templateVersion.trim();

        String code = ValidationUtil.safeTrim(reportCode);
        if (code.isEmpty()) {
            code = "RREQ-" + (System.currentTimeMillis() % 1000000L);
        }
        if (requestDAO.findByReportCode(code).isPresent()) {
            throw new DuplicateRecordException("Report code already exists: " + code);
        }

        boolean submit = "Submitted".equalsIgnoreCase(statusAction) || "ISSUED".equalsIgnoreCase(statusAction);
        ReportRequest req = new ReportRequest();
        req.setBankId(resolvedBankId);
        req.setReportCode(code);
        req.setReportName(name);
        req.setDescription(ValidationUtil.safeTrim(description));
        req.setTemplateCode(tpl.getTemplateCode());
        req.setTemplateVersion(ver);
        req.setReportingPeriod(ValidationUtil.safeTrim(reportingPeriod).isEmpty() ? "AD-HOC" : reportingPeriod.trim());
        req.setFrequency(normalizeFrequency(frequency));
        req.setPeriodStart(periodStart);
        req.setPeriodEnd(periodEnd);
        req.setDueDate(dueDate);
        req.setPriority(normalizePriority(priority));
        req.setInstructions(ValidationUtil.safeTrim(instructions));
        req.setRegulatorStatus(submit ? "ISSUED" : "DRAFT");
        req.setBankStatus(submit ? "IN_PROGRESS" : "NOT_STARTED");
        req.setCreatedBy(actor.getUsername());

        ReportRequest saved = TransactionManager.executeInTransaction(conn -> {
            ReportRequest created = requestDAO.create(conn, req);
            auditService.logInTransaction(
                conn, actor, "CONFIGURATION", submit ? "SUBMIT" : "CREATE", "REPORT_REQUEST",
                created.getReportCode(), null, created.getRegulatorStatus() + "/" + created.getBankStatus(),
                "SUCCESS", "Report obligation created: " + created.getReportName(), ip
            );
            return created;
        });

        if (submit) {
            notifyReportingTeam(saved);
        }
        return saved;
    }

    @Override
    public ReportRequest updateReportRequest(SessionUser actor, long requestId, String reportName, String description,
                                             String templateCode, String templateVersion, String reportingPeriod,
                                             String frequency, LocalDate periodStart, LocalDate periodEnd,
                                             LocalDate dueDate, String priority, String instructions,
                                             String statusAction, String ip) {
        ReportRequest existing = requestDAO.findById(requestId)
            .orElseThrow(() -> new BusinessRuleException("Report request not found: " + requestId));

        String name = ValidationUtil.safeTrim(reportName);
        String tplCode = ValidationUtil.safeTrim(templateCode);
        if (name.isEmpty() || tplCode.isEmpty() || dueDate == null) {
            throw new ValidationException("Report name, active template, and due date are required.");
        }
        if (periodStart != null && periodEnd != null && periodEnd.isBefore(periodStart)) {
            throw new ValidationException("Reporting period end cannot be before reporting period start.");
        }

        ReportTemplate tpl = templateDAO.findByCode(tplCode)
            .orElseThrow(() -> new ValidationException("Report template not found: " + tplCode));
        String ver = ValidationUtil.safeTrim(templateVersion).isEmpty() ? tpl.getLatestVersion() : templateVersion.trim();
        boolean submit = "Submitted".equalsIgnoreCase(statusAction) || "ISSUED".equalsIgnoreCase(statusAction);
        boolean wasDraft = "DRAFT".equalsIgnoreCase(existing.getRegulatorStatus());
        String oldState = existing.getRegulatorStatus() + "/" + existing.getBankStatus();

        existing.setReportName(name);
        existing.setDescription(ValidationUtil.safeTrim(description));
        existing.setTemplateCode(tpl.getTemplateCode());
        existing.setTemplateVersion(ver);
        existing.setReportingPeriod(ValidationUtil.safeTrim(reportingPeriod).isEmpty() ? existing.getReportingPeriod() : reportingPeriod.trim());
        existing.setFrequency(normalizeFrequency(frequency));
        existing.setPeriodStart(periodStart);
        existing.setPeriodEnd(periodEnd);
        existing.setDueDate(dueDate);
        existing.setPriority(normalizePriority(priority));
        existing.setInstructions(ValidationUtil.safeTrim(instructions));
        existing.setRegulatorStatus(submit ? "ISSUED" : existing.getRegulatorStatus());
        existing.setBankStatus(submit ? "IN_PROGRESS" : (existing.getBankStatus() == null ? "NOT_STARTED" : existing.getBankStatus()));
        existing.setUpdatedBy(actor.getUsername());

        TransactionManager.executeInTransaction(conn -> {
            requestDAO.update(conn, existing);
            auditService.logInTransaction(
                conn, actor, "CONFIGURATION", "UPDATE", "REPORT_REQUEST",
                existing.getReportCode(), oldState, existing.getRegulatorStatus() + "/" + existing.getBankStatus(),
                "SUCCESS", "Updated report obligation " + existing.getReportName(), ip
            );
            return null;
        });

        if (submit && wasDraft) {
            notifyReportingTeam(existing);
        }
        return existing;
    }

    private long resolveDefaultBankId() {
        List<Bank> banks = bankDAO.findAllActive();
        if (banks.isEmpty()) {
            throw new BusinessRuleException("No active bank record found in BANKS master table.");
        }
        return banks.get(0).getBankId();
    }

    private void notifyReportingTeam(ReportRequest request) {
        List<User> users = userDAO.findAll();
        for (User u : users) {
            if (!"ACTIVE".equalsIgnoreCase(u.getStatus())) continue;
            if ("rra".equalsIgnoreCase(u.getRoleCode()) || "manager".equalsIgnoreCase(u.getRoleCode())) {
                UserNotification n = new UserNotification();
                n.setUserId(u.getUserId());
                n.setReportRequestId(request.getReportRequestId());
                n.setNotificationType("REPORT_REQUEST_ASSIGNED");
                n.setNotificationTitle("New Reporting Obligation: " + request.getReportName());
                n.setNotificationMessage(request.getReportCode() + " (" + request.getReportingPeriod() + ") is due on " + request.getDueDate());
                n.setPriority("HIGH".equals(request.getPriority()) || "CRITICAL".equals(request.getPriority()) ? request.getPriority() : "NORMAL");
                n.setRelatedEntityType("REPORT_REQUEST");
                n.setRelatedEntityId(request.getReportRequestId());
                notificationDAO.create(n);
            }
        }
    }

    private String normalizeStatus(String raw) {
        String s = ValidationUtil.safeTrim(raw).toUpperCase(Locale.ROOT);
        if ("INACTIVE".equals(s)) return "INACTIVE";
        if ("ACTIVE".equals(s) || s.isEmpty()) return "ACTIVE";
        throw new ValidationException("Invalid status '" + raw + "'. Allowed: ACTIVE, INACTIVE.");
    }

    private String normalizeFrequency(String raw) {
        String s = ValidationUtil.safeTrim(raw).toUpperCase(Locale.ROOT).replace("-", "_").replace(" ", "_");
        switch (s) {
            case "DAILY":
            case "WEEKLY":
            case "BIWEEKLY":
            case "MONTHLY":
            case "QUARTERLY":
            case "SEMI_ANNUAL":
            case "ANNUAL":
            case "AD_HOC":
                return s;
            case "HALF_YEARLY":
                return "SEMI_ANNUAL";
            case "ADHOC":
                return "AD_HOC";
            default:
                return "MONTHLY";
        }
    }

    private String normalizePriority(String raw) {
        String s = ValidationUtil.safeTrim(raw).toUpperCase(Locale.ROOT);
        switch (s) {
            case "LOW":
            case "MEDIUM":
            case "HIGH":
            case "URGENT":
            case "CRITICAL":
                return s;
            default:
                return "MEDIUM";
        }
    }

    private String incrementVersion(String current) {
        if (current == null || current.trim().isEmpty()) {
            return "v1.0";
        }
        Matcher m = VERSION_PATTERN.matcher(current.trim());
        if (m.find()) {
            int major = Integer.parseInt(m.group(1));
            int minor = Integer.parseInt(m.group(2)) + 1;
            return "v" + major + "." + minor;
        }
        return current.trim() + ".1";
    }
}
