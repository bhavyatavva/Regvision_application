package com.regvision.basel4.validation.dao;

import com.regvision.basel4.validation.entity.DqRevalidation;
import com.regvision.basel4.validation.entity.DqValidationIssue;

import java.util.List;
import java.util.Optional;

public interface DqRevalidationDAO {

    DqRevalidation create(DqRevalidation revalidation);

    DqRevalidation recordRevalidationAndSyncLinks(
        DqRevalidation revalidation,
        Long resultId,
        DqValidationIssue.IssueStatus newIssueStatus
    );

    Optional<DqRevalidation> findById(long revalidationId);

    Optional<DqRevalidation> findByIssueAndAttempt(long issueId, int attemptNo);

    List<DqRevalidation> findByIssueId(long issueId);

    List<DqRevalidation> findByValidationRunId(long validationRunId);

    List<DqRevalidation> findAll(int limit);

    boolean updateResult(
        long revalidationId,
        DqRevalidation.RevalidationStatus revalidationStatus,
        DqRevalidation.ValidationResult validationResult
    );

    int findNextAttemptNumber(long issueId);
}
