package com.regvision.basel4.ingestion.dao;

import com.regvision.basel4.ingestion.entity.IngestionSchedule;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface IngestionScheduleDAO {

    IngestionSchedule create(IngestionSchedule schedule);

    Optional<IngestionSchedule> findById(long scheduleId);

    Optional<IngestionSchedule> findByFeedAndExpression(long feedId, String scheduleExpression);

    List<IngestionSchedule> findAll();

    List<IngestionSchedule> findByFeedId(long feedId);

    List<IngestionSchedule> findByStatus(IngestionSchedule.ScheduleStatus status);

    List<IngestionSchedule> findDueSchedules(OffsetDateTime asOf);

    boolean update(IngestionSchedule schedule);

    boolean updateStatus(long scheduleId, IngestionSchedule.ScheduleStatus status, Long updatedBy);

    boolean updateExecutionPointer(
        long scheduleId,
        Long scheduleRunId,
        OffsetDateTime lastRunAt,
        OffsetDateTime nextExpectedAt,
        Long updatedBy
    );

    boolean deleteById(long scheduleId);

    Map<String, Long> countByStatus();
}
