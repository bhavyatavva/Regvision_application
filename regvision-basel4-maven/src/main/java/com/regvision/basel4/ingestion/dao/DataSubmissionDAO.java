package com.regvision.basel4.ingestion.dao;

import com.regvision.basel4.ingestion.entity.DataSubmission;
import com.regvision.basel4.ingestion.entity.IngestionScheduleRun;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface DataSubmissionDAO {

    DataSubmission create(DataSubmission submission);

    DataSubmission recordSubmissionAndLinkRun(
        DataSubmission submission,
        Long scheduleRunId,
        IngestionScheduleRun.RunStatus targetRunStatus,
        Long updatedBy
    );

    Optional<DataSubmission> findById(long submissionId);

    Optional<DataSubmission> findByFeedAndIdempotencyKey(long feedId, String idempotencyKey);

    List<DataSubmission> findAll();

    List<DataSubmission> findByFeedId(long feedId);

    List<DataSubmission> findByReportingPeriod(String reportingPeriod);

    List<DataSubmission> findByStatus(DataSubmission.Status status);

    List<DataSubmission> findByFilters(
        Long feedId,
        String reportingPeriod,
        DataSubmission.SubmissionType submissionType,
        DataSubmission.Status status
    );

    boolean updateStatus(long submissionId, DataSubmission.Status status);

    boolean updateMetadataAndStatus(DataSubmission submission);

    boolean deleteById(long submissionId);

    boolean existsByFeedAndIdempotencyKey(long feedId, String idempotencyKey);

    Map<String, Long> countByStatus();

    long sumSourceRecordCountByReportingPeriod(String reportingPeriod);
}
