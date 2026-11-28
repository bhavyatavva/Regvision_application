package com.regvision.basel4.validation.dao;

import com.regvision.basel4.validation.entity.DqFile;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface DqFileDAO {

    DqFile create(DqFile dqFile);

    Optional<DqFile> findById(long fileId);

    Optional<DqFile> findBySubmissionId(long submissionId);

    List<DqFile> findAll();

    List<DqFile> findByValidationStatus(String validationStatus);

    List<DqFile> findBySourceSystem(String sourceSystem);

    boolean updateValidationStatus(long fileId, String validationStatus);

    boolean deleteById(long fileId);

    boolean existsBySubmissionId(long submissionId);

    Map<String, Long> countByValidationStatus();
}
