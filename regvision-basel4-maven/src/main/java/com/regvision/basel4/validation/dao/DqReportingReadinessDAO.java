package com.regvision.basel4.validation.dao;

import com.regvision.basel4.validation.entity.DqReportingReadiness;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface DqReportingReadinessDAO {

    DqReportingReadiness create(DqReportingReadiness readiness);

    DqReportingReadiness createNewLatestVersion(DqReportingReadiness readiness);

    Optional<DqReportingReadiness> findById(long readinessId);

    Optional<DqReportingReadiness> findByValidationRunId(long validationRunId);

    Optional<DqReportingReadiness> findLatestByFileId(long fileId);

    List<DqReportingReadiness> findHistoryByFileId(long fileId);

    List<DqReportingReadiness> findAllLatest();

    List<DqReportingReadiness> findByReadinessStatus(
        DqReportingReadiness.ReadinessStatus readinessStatus
    );

    boolean recordDecision(
        long readinessId,
        DqReportingReadiness.ReadinessStatus status,
        Long approvedBy,
        String decisionComments,
        String updatedDecisionHistoryJson
    );

    Map<String, Long> countLatestByStatus();
}
