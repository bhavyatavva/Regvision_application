package com.regvision.basel4.reporting.dao;

import com.regvision.basel4.reporting.entity.ReportExport;

import java.sql.Connection;
import java.util.List;

public interface ReportExportDAO {
    ReportExport create(Connection conn, ReportExport export);
    List<ReportExport> findByReportId(long reportId);
}
