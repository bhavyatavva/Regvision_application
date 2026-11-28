package com.regvision.basel4.reconciliation.entity;

import java.time.OffsetDateTime;

public class RootCauseMaster {
    private long rootCauseId;
    private String rootCauseCode;
    private String rootCauseType;
    private String rootCauseName;
    private String description;
    private String status;
    private String createdBy;
    private OffsetDateTime createdAt;
    private Long updatedBy;
    private OffsetDateTime updatedAt;

    public RootCauseMaster() {
    }

    public long getRootCauseId() { return rootCauseId; }
    public void setRootCauseId(long rootCauseId) { this.rootCauseId = rootCauseId; }

    public String getRootCauseCode() { return rootCauseCode; }
    public void setRootCauseCode(String rootCauseCode) { this.rootCauseCode = rootCauseCode; }

    public String getRootCauseType() { return rootCauseType; }
    public void setRootCauseType(String rootCauseType) { this.rootCauseType = rootCauseType; }

    public String getRootCauseName() { return rootCauseName; }
    public void setRootCauseName(String rootCauseName) { this.rootCauseName = rootCauseName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }

    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
