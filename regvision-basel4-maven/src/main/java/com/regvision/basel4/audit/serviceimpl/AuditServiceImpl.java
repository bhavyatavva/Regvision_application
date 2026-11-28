package com.regvision.basel4.audit.serviceimpl;

import com.regvision.basel4.audit.dao.AuditTrailDAO;
import com.regvision.basel4.audit.daoimpl.AuditTrailDAOImpl;
import com.regvision.basel4.audit.entity.AuditTrail;
import com.regvision.basel4.audit.service.AuditService;
import com.regvision.basel4.common.dto.SessionUser;

import java.sql.Connection;
import java.util.List;
import java.util.UUID;

public class AuditServiceImpl implements AuditService {
    private final AuditTrailDAO auditDAO = new AuditTrailDAOImpl();

    @Override
    public void log(SessionUser actor, String moduleCode, String actionType, String entityType,
                    String entityId, String oldVal, String newVal, String status, String remarks, String ip) {
        auditDAO.insert(buildEntry(actor, moduleCode, actionType, entityType, entityId, oldVal, newVal, status, remarks, ip));
    }

    @Override
    public void logInTransaction(Connection conn, SessionUser actor, String moduleCode, String actionType,
                                 String entityType, String entityId, String oldVal, String newVal,
                                 String status, String remarks, String ip) {
        auditDAO.insert(conn, buildEntry(actor, moduleCode, actionType, entityType, entityId, oldVal, newVal, status, remarks, ip));
    }

    @Override
    public List<AuditTrail> searchLogs(String moduleCode, String actionType, String search, int limit) {
        return auditDAO.findAll(moduleCode, actionType, search, limit);
    }

    private AuditTrail buildEntry(SessionUser actor, String moduleCode, String actionType, String entityType,
                                  String entityId, String oldVal, String newVal, String status, String remarks, String ip) {
        AuditTrail entry = new AuditTrail();
        entry.setModuleCode(moduleCode);
        entry.setReferenceId(entityId);
        entry.setActorUserId(actor == null ? null : actor.getUserId());
        entry.setTargetEntityType(entityType);
        entry.setTargetEntityId(entityId);
        entry.setBankId(actor == null ? null : actor.getBankId());
        entry.setCorrelationId(UUID.randomUUID().toString());
        entry.setIpAddress(ip);
        entry.setActionType(actionType);
        entry.setOldValue(oldVal);
        entry.setNewValue(newVal);
        entry.setActionBy(actor == null ? "SYSTEM" : actor.getEmployeeId() + " (" + actor.getFullName() + ")");
        entry.setStatus(status == null ? "SUCCESS" : status);
        entry.setRemarks(remarks);
        return entry;
    }
}
