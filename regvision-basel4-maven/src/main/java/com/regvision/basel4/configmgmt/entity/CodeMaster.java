package com.regvision.basel4.configmgmt.entity;

import java.time.OffsetDateTime;

public class CodeMaster {
    private long codeMasterId;
    private String codeMasterType;
    private String codeMasterCode;
    private String codeMasterValue;
    private String status;
    private String createdBy;
    private OffsetDateTime createdDate;
    private String updatedBy;
    private OffsetDateTime updatedDate;

    public CodeMaster() {
    }

    public long getCodeMasterId() { return codeMasterId; }
    public void setCodeMasterId(long codeMasterId) { this.codeMasterId = codeMasterId; }

    public String getCodeMasterType() { return codeMasterType; }
    public void setCodeMasterType(String codeMasterType) { this.codeMasterType = codeMasterType; }

    public String getCodeMasterCode() { return codeMasterCode; }
    public void setCodeMasterCode(String codeMasterCode) { this.codeMasterCode = codeMasterCode; }

    public String getCodeMasterValue() { return codeMasterValue; }
    public void setCodeMasterValue(String codeMasterValue) { this.codeMasterValue = codeMasterValue; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public OffsetDateTime getCreatedDate() { return createdDate; }
    public void setCreatedDate(OffsetDateTime createdDate) { this.createdDate = createdDate; }

    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }

    public OffsetDateTime getUpdatedDate() { return updatedDate; }
    public void setUpdatedDate(OffsetDateTime updatedDate) { this.updatedDate = updatedDate; }
}
