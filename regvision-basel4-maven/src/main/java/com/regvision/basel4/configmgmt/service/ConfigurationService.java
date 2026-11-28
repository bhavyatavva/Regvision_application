package com.regvision.basel4.configmgmt.service;

import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.configmgmt.entity.Bank;
import com.regvision.basel4.configmgmt.entity.CodeMaster;
import com.regvision.basel4.configmgmt.entity.PlatformModule;
import com.regvision.basel4.configmgmt.entity.ReportRequest;
import com.regvision.basel4.configmgmt.entity.ReportTemplate;
import com.regvision.basel4.configmgmt.entity.ReportTemplateVersion;
import com.regvision.basel4.configmgmt.entity.RiskMetricMaster;
import com.regvision.basel4.configmgmt.entity.SystemConfiguration;

import java.time.LocalDate;
import java.util.List;

public interface ConfigurationService {
    List<PlatformModule> listModules();
    PlatformModule updateModuleStatus(SessionUser actor, long moduleId, String status, String ip);

    List<SystemConfiguration> listConfigurations(String moduleCode);
    SystemConfiguration createConfiguration(SessionUser actor, String moduleCode, String configKey,
                                            String description, String value, String status, String ip);
    SystemConfiguration updateConfiguration(SessionUser actor, long configId, String moduleCode,
                                            String description, String value, String status, String ip);

    List<Bank> listBanks();
    List<CodeMaster> listCodes(String type);
    List<RiskMetricMaster> listRiskMetrics();

    List<ReportTemplate> listTemplates(boolean activeOnly);
    List<ReportTemplateVersion> listTemplateVersions(String templateCode);
    ReportTemplate createTemplate(SessionUser actor, String code, String name, String description,
                                  String content, String status, String ip);
    ReportTemplate updateTemplate(SessionUser actor, long templateId, String name, String description,
                                  String content, String status, String ip);

    List<ReportRequest> listReportRequests();
    ReportRequest createReportRequest(SessionUser actor, long bankId, String reportCode, String reportName,
                                      String description, String templateCode, String templateVersion,
                                      String reportingPeriod, String frequency, LocalDate periodStart,
                                      LocalDate periodEnd, LocalDate dueDate, String priority,
                                      String instructions, String statusAction, String ip);
    ReportRequest updateReportRequest(SessionUser actor, long requestId, String reportName, String description,
                                      String templateCode, String templateVersion, String reportingPeriod,
                                      String frequency, LocalDate periodStart, LocalDate periodEnd,
                                      LocalDate dueDate, String priority, String instructions,
                                      String statusAction, String ip);
}
