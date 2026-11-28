package com.regvision.basel4.audit.dao;

import com.regvision.basel4.audit.entity.AuditTrail;
import java.sql.Connection;
import java.util.List;

public interface AuditTrailDAO {
    long insert(AuditTrail entry);
    long insert(Connection conn, AuditTrail entry);
    List<AuditTrail> findAll(String moduleCode, String actionType, String search, int limit);
}
