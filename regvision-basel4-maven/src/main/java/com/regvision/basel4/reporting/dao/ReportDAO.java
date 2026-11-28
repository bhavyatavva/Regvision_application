package com.regvision.basel4.reporting.dao;

import com.regvision.basel4.reporting.entity.Report;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ReportDAO {
    Report create(Connection conn, Report report);
    Optional<Report> findById(long reportId);
    Optional<Report> findByCode(String reportCode);
    Optional<Report> findLatestVersion(Connection conn, long reportRequestId, String reportingPeriod, LocalDate businessDate);
    Optional<Report> findLatestByRequestId(long reportRequestId);
    List<Report> findAll(String status, String bankName, String period, String search, boolean publishedOnly);
    List<Report> findVersions(long reportRequestId, String reportingPeriod, LocalDate businessDate);
    void clearLatestFlag(Connection conn, long reportRequestId, String reportingPeriod, LocalDate businessDate);
    boolean updateStatus(Connection conn, long reportId, String newStatus, Long updatedBy, String failureMessage, boolean archived);
}
