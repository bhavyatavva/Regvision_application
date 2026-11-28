package com.regvision.basel4.workflow.dao;

import com.regvision.basel4.workflow.entity.WorkflowStageMaster;

import java.util.List;
import java.util.Optional;

public interface WorkflowStageMasterDAO {
    List<WorkflowStageMaster> findActiveByDefinition(String definitionCode);
    Optional<WorkflowStageMaster> findById(long stageId);
}
