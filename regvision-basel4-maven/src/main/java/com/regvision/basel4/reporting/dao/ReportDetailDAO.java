package com.regvision.basel4.reporting.dao;

import com.regvision.basel4.reporting.entity.ReportDetail;

import java.sql.Connection;
import java.util.List;

public interface ReportDetailDAO {
    void insertBatch(Connection conn, List<ReportDetail> details);
    List<ReportDetail> findByReportId(long reportId);
}
