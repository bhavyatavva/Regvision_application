package com.regvision.basel4.validation.dao;

import com.regvision.basel4.validation.entity.DqValidationResult;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface DqValidationResultDAO {

    DqValidationResult create(DqValidationResult result);

    Optional<DqValidationResult> findById(long resultId);

    Optional<DqValidationResult> findByRunAndRule(long validationRunId, long ruleId);

    List<DqValidationResult> findByValidationRunId(long validationRunId);

    List<DqValidationResult> findByFileId(long fileId);

    List<DqValidationResult> findBySubmissionId(long submissionId);

    List<DqValidationResult> findByResultStatus(
        long validationRunId,
        DqValidationResult.ResultStatus resultStatus
    );

    boolean applyInlineCorrection(
        long resultId,
        String afterValue,
        long correctedBy,
        String correctionNotes
    );

    boolean updateLinks(long resultId, Long failureId, Long issueId, Long revalidationId);

    boolean deleteById(long resultId);

    Map<String, Long> countByStatusForRun(long validationRunId);
}
