package com.regvision.basel4.workflow.entity;

import java.time.OffsetDateTime;

public class WorkflowStageMaster {
    private long stageId;
    private String workflowDefinitionCode = "BASEL_DAILY_REPORT";
    private String stageName;
    private int stageOrder;
    private long roleId;
    private String status = "ACTIVE";
    private long createdBy;
    private OffsetDateTime createdAt;
    private long updatedBy;
    private OffsetDateTime updatedAt;

    // Transient role info
    private String roleCode;
    private String roleName;

    public long getStageId() { return stageId; }
    public void setStageId(long stageId) { this.stageId = stageId; }
    public String getWorkflowDefinitionCode() { return workflowDefinitionCode; }
    public void setWorkflowDefinitionCode(String workflowDefinitionCode) { this.workflowDefinitionCode = workflowDefinitionCode; }
    public String getStageName() { return stageName; }
    public void setStageName(String stageName) { this.stageName = stageName; }
    public int getStageOrder() { return stageOrder; }
    public void setStageOrder(int stageOrder) { this.stageOrder = stageOrder; }
    public long getRoleId() { return roleId; }
    public void setRoleId(long roleId) { this.roleId = roleId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public long getCreatedBy() { return createdBy; }
    public void setCreatedBy(long createdBy) { this.createdBy = createdBy; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(long updatedBy) { this.updatedBy = updatedBy; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
    public String getRoleCode() { return roleCode; }
    public void setRoleCode(String roleCode) { this.roleCode = roleCode; }
    public String getRoleName() { return roleName; }
    public void setRoleName(String roleName) { this.roleName = roleName; }
}
