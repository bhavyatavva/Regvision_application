package com.regvision.basel4.reporting.dao;

import com.regvision.basel4.reporting.entity.ReportAccessAssignment;

import java.sql.Connection;
import java.util.List;

public interface ReportAccessAssignmentDAO {
    ReportAccessAssignment upsert(Connection conn, ReportAccessAssignment assignment);
    List<ReportAccessAssignment> findByReportId(long reportId);
    boolean hasActiveAccess(long reportId, long userId);
    boolean updateStatus(Connection conn, long assignmentId, String status);
}
