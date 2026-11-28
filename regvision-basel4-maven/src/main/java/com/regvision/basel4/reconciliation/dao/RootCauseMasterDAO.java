package com.regvision.basel4.reconciliation.dao;

import com.regvision.basel4.reconciliation.entity.RootCauseMaster;

import java.util.List;
import java.util.Optional;

public interface RootCauseMasterDAO {
    List<RootCauseMaster> findAllActive();
    Optional<RootCauseMaster> findById(long rootCauseId);
}
