package com.regvision.basel4.validation.dao;

import com.regvision.basel4.validation.entity.DqValidationRule;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface DqValidationRuleDAO {

    DqValidationRule create(DqValidationRule rule);

    Optional<DqValidationRule> findById(long ruleId);

    List<DqValidationRule> findByRuleCode(String ruleCode);

    List<DqValidationRule> findAll();

    List<DqValidationRule> findActiveRulesAsOf(OffsetDateTime asOf);

    List<DqValidationRule> findByFilters(
        DqValidationRule.RuleCategory category,
        DqValidationRule.Severity severity,
        DqValidationRule.Status status
    );

    boolean update(DqValidationRule rule);

    boolean updateStatus(long ruleId, DqValidationRule.Status status, String updatedBy);

    boolean deleteById(long ruleId);

    Map<String, Long> countByCategory();
}
