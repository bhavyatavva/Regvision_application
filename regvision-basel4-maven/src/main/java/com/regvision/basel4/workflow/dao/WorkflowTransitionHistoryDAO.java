package com.regvision.basel4.workflow.dao;

import com.regvision.basel4.workflow.entity.WorkflowTransitionHistory;

import java.util.List;

public interface WorkflowTransitionHistoryDAO {
    List<WorkflowTransitionHistory> findByInstanceId(long workflowInstanceId);
    List<WorkflowTransitionHistory> findByRequestId(long reportRequestId);
}
