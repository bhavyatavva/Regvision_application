package com.regvision.basel4.ingestion.service;

import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.ingestion.entity.DataFeed;
import com.regvision.basel4.ingestion.entity.DataSubmission;
import com.regvision.basel4.ingestion.entity.IngestionSchedule;
import com.regvision.basel4.ingestion.entity.IngestionScheduleRun;
import com.regvision.basel4.ingestion.entity.SourceSystem;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface DataIngestionService {
    SourceSystem registerSourceSystem(SourceSystem sourceSystem);
    SourceSystem registerSourceSystem(SessionUser actor, long bankId, String sourceCode, String sourceName,
                                      String sourceType, String submissionChannel, String ip);
    List<SourceSystem> listSourceSystems();
    boolean updateSourceSystemStatus(long sourceId, SourceSystem.Status status);
    SourceSystem toggleSourceSystemStatus(SessionUser actor, long sourceId, String status, String ip);

    DataFeed createDataFeed(DataFeed dataFeed);
    DataFeed createDataFeed(SessionUser actor, long sourceId, String feedCode, String feedName,
                            String feedFormat, String frequency, String ip);
    List<DataFeed> listDataFeeds();
    List<DataFeed> listFeedsBySource(long sourceId);

    List<IngestionSchedule> listAllSchedules();
    IngestionSchedule saveOrUpdateSchedule(
        long feedId,
        String scheduleExpression,
        String timeZone,
        OffsetDateTime nextExpectedAt,
        String createdBy,
        Long updatedBy
    );
    IngestionSchedule saveOrUpdateSchedule(SessionUser actor, long feedId, String frequencyOrCron,
                                           String timeZone, String ip);

    DataSubmission ingestFileSubmission(
        long feedId,
        String idempotencyKey,
        DataSubmission.SubmissionType submissionType,
        String fileName,
        String sourceFileName,
        String reportingPeriod,
        byte[] fileBytes,
        String createdBy,
        Long scheduleRunId,
        boolean autoRegisterForDq
    );

    DataSubmission ingestUploadedFile(SessionUser actor, long feedId, String idempotencyKey,
                                      String submissionType, String fileName, String reportingPeriod,
                                      byte[] fileBytes, String ip);

    IngestionScheduleRun startScheduledRun(
        long scheduleId,
        long feedId,
        OffsetDateTime expectedAt,
        OffsetDateTime nextExpectedAt,
        String createdBy,
        Long updatedBy
    );

    boolean completeScheduledRun(
        long scheduleRunId,
        IngestionScheduleRun.RunStatus runStatus,
        Long submissionId,
        String errorMessage,
        Long updatedBy
    );

    IngestionScheduleRun triggerManualFeedRun(SessionUser actor, long feedId, String ip);

    List<IngestionScheduleRun> listRecentRuns(int limit);
    List<DataSubmission> listSubmissions();
    Optional<DataSubmission> findSubmissionByIdempotencyKey(long feedId, String idempotencyKey);
    Map<String, Object> getFeedStatusDashboardSummary(String reportingPeriod);
}
