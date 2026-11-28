package com.regvision.basel4.configmgmt.entity;

import java.time.OffsetDateTime;

public class ReportTemplateVersion {
    private long templateVersionId;
    private String templateCode;
    private String templateName;
    private String description;
    private String versionNo;
    private String templateContent;
    private String status;
    private OffsetDateTime effectiveFrom;
    private OffsetDateTime effectiveTo;
    private boolean isLatest;
    private String createdBy;
    private OffsetDateTime createdAt;

    public ReportTemplateVersion() {
    }

    public long getTemplateVersionId() { return templateVersionId; }
    public void setTemplateVersionId(long templateVersionId) { this.templateVersionId = templateVersionId; }

    public String getTemplateCode() { return templateCode; }
    public void setTemplateCode(String templateCode) { this.templateCode = templateCode; }

    public String getTemplateName() { return templateName; }
    public void setTemplateName(String templateName) { this.templateName = templateName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getVersionNo() { return versionNo; }
    public void setVersionNo(String versionNo) { this.versionNo = versionNo; }

    public String getTemplateContent() { return templateContent; }
    public void setTemplateContent(String templateContent) { this.templateContent = templateContent; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public OffsetDateTime getEffectiveFrom() { return effectiveFrom; }
    public void setEffectiveFrom(OffsetDateTime effectiveFrom) { this.effectiveFrom = effectiveFrom; }

    public OffsetDateTime getEffectiveTo() { return effectiveTo; }
    public void setEffectiveTo(OffsetDateTime effectiveTo) { this.effectiveTo = effectiveTo; }

    public boolean isLatest() { return isLatest; }
    public void setLatest(boolean latest) { isLatest = latest; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
