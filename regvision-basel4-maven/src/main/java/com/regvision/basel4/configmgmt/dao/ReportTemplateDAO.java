package com.regvision.basel4.configmgmt.dao;

import com.regvision.basel4.configmgmt.entity.ReportTemplate;
import com.regvision.basel4.configmgmt.entity.ReportTemplateVersion;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface ReportTemplateDAO {
    List<ReportTemplate> findAll();
    List<ReportTemplate> findAllActive();
    Optional<ReportTemplate> findById(long templateId);
    Optional<ReportTemplate> findByCode(String templateCode);
    List<ReportTemplateVersion> findVersionsByCode(String templateCode);
    ReportTemplate createWithInitialVersion(Connection conn, ReportTemplate template, ReportTemplateVersion version);
    boolean updateAndAddVersion(Connection conn, ReportTemplate template, ReportTemplateVersion newVersion);
}
