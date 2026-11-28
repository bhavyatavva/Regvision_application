package com.regvision.basel4.validation.dao;

import com.regvision.basel4.validation.entity.ValidatedRiskInput;
import java.sql.Connection;
import java.util.List;

public interface ValidatedRiskInputDAO {
    ValidatedRiskInput upsert(Connection conn, ValidatedRiskInput input);
    List<ValidatedRiskInput> findByReadinessId(long readinessId);
    List<ValidatedRiskInput> findByDomain(ValidatedRiskInput.RiskDomain domain);
}
