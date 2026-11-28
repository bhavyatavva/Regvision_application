package com.regvision.basel4.configmgmt.dao;

import com.regvision.basel4.configmgmt.entity.SystemConfiguration;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface SystemConfigurationDAO {
    List<SystemConfiguration> findAll();
    List<SystemConfiguration> findByModuleCode(String moduleCode);
    Optional<SystemConfiguration> findById(long configId);
    Optional<SystemConfiguration> findActiveByKey(String moduleCode, String configKey);
    SystemConfiguration create(Connection conn, SystemConfiguration config);
    boolean update(Connection conn, SystemConfiguration config);
}
