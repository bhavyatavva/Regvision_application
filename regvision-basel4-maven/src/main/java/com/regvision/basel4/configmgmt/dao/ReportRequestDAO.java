package com.regvision.basel4.configmgmt.dao;

import com.regvision.basel4.configmgmt.entity.ReportRequest;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface ReportRequestDAO {
    List<ReportRequest> findAll();
    Optional<ReportRequest> findById(long reportRequestId);
    Optional<ReportRequest> findByReportCode(String reportCode);
    ReportRequest create(Connection conn, ReportRequest request);
    boolean update(Connection conn, ReportRequest request);
}
