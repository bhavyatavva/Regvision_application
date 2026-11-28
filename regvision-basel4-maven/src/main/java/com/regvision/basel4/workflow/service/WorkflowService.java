package com.regvision.basel4.workflow.service;

import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.workflow.entity.WorkflowStageMaster;

import java.sql.Connection;
import java.util.List;
import java.util.Map;

public interface WorkflowService {
    List<WorkflowStageMaster> listStages();
    List<Map<String, Object>> listInstances();
    Map<String, Object> getInstanceDetail(long workflowInstanceId);
    Map<String, Object> initiateForReport(SessionUser actor, long reportId, String remarks, String ip);
    long initiateOrResubmitInTransaction(Connection conn, SessionUser actor, long reportRequestId, long reportId, String remarks);
    Map<String, Object> approveStage(SessionUser actor, long workflowInstanceId, String comments, boolean publishImmediately, String ip);
    Map<String, Object> sendToRework(SessionUser actor, long workflowInstanceId, String comments, String ip);
    Map<String, Object> rejectWorkflow(SessionUser actor, long workflowInstanceId, String comments, String ip);
    Map<String, Object> resubmitWorkflow(SessionUser actor, long workflowInstanceId, String comments, String ip);
}
