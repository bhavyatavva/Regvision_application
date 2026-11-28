package com.regvision.basel4.ingestion.dao;

import com.regvision.basel4.ingestion.entity.SourceSystem;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface SourceSystemDAO {

    SourceSystem create(SourceSystem sourceSystem);

    Optional<SourceSystem> findById(long sourceId);

    Optional<SourceSystem> findByCode(String sourceCode);

    List<SourceSystem> findAll();

    List<SourceSystem> findByBankId(long bankId);

    List<SourceSystem> findByStatus(SourceSystem.Status status);

    List<SourceSystem> findByFilters(
        Long bankId,
        SourceSystem.SourceType sourceType,
        SourceSystem.SubmissionChannel submissionChannel,
        SourceSystem.Status status
    );

    boolean update(SourceSystem sourceSystem);

    boolean updateStatus(long sourceId, SourceSystem.Status status);

    boolean deleteById(long sourceId);

    boolean existsByCode(String sourceCode);

    Map<String, Long> countByStatus();
}
