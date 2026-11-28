package com.regvision.basel4.configmgmt.dao;

import com.regvision.basel4.configmgmt.entity.RiskMetricMaster;
import java.util.List;

public interface RiskMetricMasterDAO {
    List<RiskMetricMaster> findAllActive();
}
