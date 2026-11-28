package com.regvision.basel4.validation.dao;

import com.regvision.basel4.validation.entity.DqValidationRun;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface DqValidationRunDAO {

    DqValidationRun create(DqValidationRun run);

    Optional<DqValidationRun> findById(long validationRunId);

    List<DqValidationRun> findByFileId(long fileId);

    Optional<DqValidationRun> findLatestByFileId(long fileId);

    List<DqValidationRun> findByRunStatus(DqValidationRun.RunStatus runStatus);

    List<DqValidationRun> findRecentRuns(int limit);

    boolean completeRun(
        long validationRunId,
        DqValidationRun.RunStatus runStatus,
        OffsetDateTime endTime,
        long recordsProcessed,
        long recordsPassed,
        long recordsFailed
    );

    boolean updateStatus(long validationRunId, DqValidationRun.RunStatus runStatus);

    boolean deleteById(long validationRunId);

    Map<String, Long> countByRunStatus();
}
