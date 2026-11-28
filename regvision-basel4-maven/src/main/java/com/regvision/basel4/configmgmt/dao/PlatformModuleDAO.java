package com.regvision.basel4.configmgmt.dao;

import com.regvision.basel4.configmgmt.entity.PlatformModule;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface PlatformModuleDAO {
    List<PlatformModule> findAll();
    Optional<PlatformModule> findById(long moduleId);
    Optional<PlatformModule> findByCode(String moduleCode);
    PlatformModule create(Connection conn, PlatformModule module);
    boolean updateStatus(Connection conn, long moduleId, String status, String updatedBy);
}
