package com.regvision.basel4.audit.service;

import com.regvision.basel4.audit.entity.AuditTrail;
import com.regvision.basel4.common.dto.SessionUser;
import java.sql.Connection;
import java.util.List;

public interface AuditService {
    void log(SessionUser actor, String moduleCode, String actionType, String entityType,
             String entityId, String oldVal, String newVal, String status, String remarks, String ip);

    void logInTransaction(Connection conn, SessionUser actor, String moduleCode, String actionType,
                          String entityType, String entityId, String oldVal, String newVal,
                          String status, String remarks, String ip);

    List<AuditTrail> searchLogs(String moduleCode, String actionType, String search, int limit);
}
