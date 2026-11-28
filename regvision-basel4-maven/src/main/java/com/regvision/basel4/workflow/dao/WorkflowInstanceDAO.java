package com.regvision.basel4.workflow.dao;

import com.regvision.basel4.workflow.entity.WorkflowInstance;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface WorkflowInstanceDAO {
    WorkflowInstance create(Connection conn, WorkflowInstance instance);
    Optional<WorkflowInstance> findById(long workflowInstanceId);
    Optional<WorkflowInstance> findActiveByRequestId(Connection conn, long reportRequestId);
    Optional<WorkflowInstance> findLatestByRequestId(long reportRequestId);
    int findMaxVersionByRequestId(Connection conn, long reportRequestId);
    List<WorkflowInstance> findAll();
    boolean updateState(Connection conn, long workflowInstanceId, String workflowStatus, long currentStageId, long assignedRoleId, Long assignedUserId, String remarks, long updatedBy);
}
