package com.regvision.basel4.validation.dao;

import com.regvision.basel4.validation.entity.DqValidationFailure;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface DqValidationFailureDAO {

    DqValidationFailure create(DqValidationFailure failure);

    DqValidationFailure recordFailureAndLinkResult(DqValidationFailure failure);

    Optional<DqValidationFailure> findById(long failureId);

    List<DqValidationFailure> findByResultId(long resultId);

    List<DqValidationFailure> findByValidationRunId(long validationRunId);

    List<DqValidationFailure> findByFileId(long fileId);

    List<DqValidationFailure> findByScope(
        long validationRunId,
        DqValidationFailure.FailureScope scope
    );

    boolean deleteById(long failureId);

    Map<String, Long> countByScopeForRun(long validationRunId);
}
