package com.regvision.basel4.workflow.dao;

import com.regvision.basel4.workflow.entity.WorkflowApproval;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface WorkflowApprovalDAO {
    WorkflowApproval create(Connection conn, WorkflowApproval approval);
    int findMaxSequenceForRequest(Connection conn, long reportRequestId);
    List<WorkflowApproval> findByInstanceId(long workflowInstanceId);
    Optional<WorkflowApproval> findByInstanceAndStage(Connection conn, long workflowInstanceId, long stageId);
    boolean recordDecision(Connection conn, long approvalId, String status, String decision, long decidedBy, String comments);
    void resetAllToPending(Connection conn, long workflowInstanceId, long updatedBy);
    void cancelPendingForInstance(Connection conn, long workflowInstanceId, long updatedBy);
}
