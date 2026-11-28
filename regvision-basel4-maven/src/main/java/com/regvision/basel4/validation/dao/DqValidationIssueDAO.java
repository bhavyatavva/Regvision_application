package com.regvision.basel4.validation.dao;

import com.regvision.basel4.validation.entity.DqValidationIssue;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface DqValidationIssueDAO {

    DqValidationIssue create(DqValidationIssue issue);

    DqValidationIssue createIssueAndLinkResult(DqValidationIssue issue);

    Optional<DqValidationIssue> findById(long issueId);

    List<DqValidationIssue> findByFileId(long fileId);

    List<DqValidationIssue> findBySubmissionId(long submissionId);

    List<DqValidationIssue> findByFilters(
        DqValidationIssue.IssueStatus status,
        DqValidationIssue.IssuePriority priority
    );

    boolean updateStatus(
        long issueId,
        DqValidationIssue.IssueStatus status,
        OffsetDateTime closedAt
    );

    boolean deleteById(long issueId);

    Map<String, Long> countByStatus();
}
