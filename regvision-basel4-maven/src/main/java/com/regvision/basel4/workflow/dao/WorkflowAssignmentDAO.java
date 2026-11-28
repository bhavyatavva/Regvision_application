package com.regvision.basel4.workflow.dao;

import com.regvision.basel4.workflow.entity.WorkflowAssignment;

import java.sql.Connection;

public interface WorkflowAssignmentDAO {
    WorkflowAssignment create(Connection conn, WorkflowAssignment assignment);
    void closeActiveAssignments(Connection conn, long workflowInstanceId, String terminalStatus, String reason, long updatedBy);
}
