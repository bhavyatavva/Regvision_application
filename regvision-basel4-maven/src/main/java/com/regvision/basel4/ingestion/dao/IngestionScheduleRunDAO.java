package com.regvision.basel4.ingestion.dao;

import com.regvision.basel4.ingestion.entity.IngestionScheduleRun;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface IngestionScheduleRunDAO {

    IngestionScheduleRun create(IngestionScheduleRun scheduleRun);

    IngestionScheduleRun startScheduleRun(
        IngestionScheduleRun scheduleRun,
        OffsetDateTime nextExpectedAt,
        Long updatedBy
    );

    Optional<IngestionScheduleRun> findById(long scheduleRunId);

    List<IngestionScheduleRun> findByScheduleId(long scheduleId);

    List<IngestionScheduleRun> findByFeedId(long feedId);

    List<IngestionScheduleRun> findBySubmissionId(long submissionId);

    List<IngestionScheduleRun> findByRunStatus(IngestionScheduleRun.RunStatus runStatus);

    List<IngestionScheduleRun> findRecentRuns(int limit);

    boolean updateStatusAndCompletion(
        long scheduleRunId,
        IngestionScheduleRun.RunStatus runStatus,
        OffsetDateTime startedAt,
        OffsetDateTime completedAt,
        String errorMessage,
        Long submissionId,
        Long updatedBy
    );

    boolean linkSubmission(long scheduleRunId, long submissionId, Long updatedBy);

    Map<String, Long> countRunsByStatus();

    Map<String, Long> countRunsByStatusForFeed(long feedId);
}
