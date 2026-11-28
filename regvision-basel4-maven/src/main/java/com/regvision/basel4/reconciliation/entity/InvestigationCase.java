package com.regvision.basel4.reconciliation.entity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class InvestigationCase {
    private long investigationId;
    private long exceptionId;
    private boolean allowMultipleInvestigations;
    private long ownerUserId;
    private String investigationStatus;
    private String rootCauseStatus;
    private int evidenceCount;
    private String verificationStatus;
    private OffsetDateTime createdAt;
    private Long rootCauseId;
    private String rootCauseType;
    private String rootCauseDescription;
    private String impactAssessment;
    private String remediationPlan;
    private Long identifiedBy;
    private OffsetDateTime identifiedAt;

    // Transient display helpers joined from EXCEPTION_MASTER / USERS / RISK_METRIC_MASTER
    private String riskCode;
    private String riskCategory;
    private String metricName;
    private BigDecimal variancePercentage;
    private String severity;
    private String ownerName;
    private String identifiedByName;

    public InvestigationCase() {
    }

    public long getInvestigationId() { return investigationId; }
    public void setInvestigationId(long investigationId) { this.investigationId = investigationId; }

    public long getExceptionId() { return exceptionId; }
    public void setExceptionId(long exceptionId) { this.exceptionId = exceptionId; }

    public boolean isAllowMultipleInvestigations() { return allowMultipleInvestigations; }
    public void setAllowMultipleInvestigations(boolean allowMultipleInvestigations) { this.allowMultipleInvestigations = allowMultipleInvestigations; }

    public long getOwnerUserId() { return ownerUserId; }
    public void setOwnerUserId(long ownerUserId) { this.ownerUserId = ownerUserId; }

    public String getInvestigationStatus() { return investigationStatus; }
    public void setInvestigationStatus(String investigationStatus) { this.investigationStatus = investigationStatus; }

    public String getRootCauseStatus() { return rootCauseStatus; }
    public void setRootCauseStatus(String rootCauseStatus) { this.rootCauseStatus = rootCauseStatus; }

    public int getEvidenceCount() { return evidenceCount; }
    public void setEvidenceCount(int evidenceCount) { this.evidenceCount = evidenceCount; }

    public String getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(String verificationStatus) { this.verificationStatus = verificationStatus; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    public Long getRootCauseId() { return rootCauseId; }
    public void setRootCauseId(Long rootCauseId) { this.rootCauseId = rootCauseId; }

    public String getRootCauseType() { return rootCauseType; }
    public void setRootCauseType(String rootCauseType) { this.rootCauseType = rootCauseType; }

    public String getRootCauseDescription() { return rootCauseDescription; }
    public void setRootCauseDescription(String rootCauseDescription) { this.rootCauseDescription = rootCauseDescription; }

    public String getImpactAssessment() { return impactAssessment; }
    public void setImpactAssessment(String impactAssessment) { this.impactAssessment = impactAssessment; }

    public String getRemediationPlan() { return remediationPlan; }
    public void setRemediationPlan(String remediationPlan) { this.remediationPlan = remediationPlan; }

    public Long getIdentifiedBy() { return identifiedBy; }
    public void setIdentifiedBy(Long identifiedBy) { this.identifiedBy = identifiedBy; }

    public OffsetDateTime getIdentifiedAt() { return identifiedAt; }
    public void setIdentifiedAt(OffsetDateTime identifiedAt) { this.identifiedAt = identifiedAt; }

    public String getRiskCode() { return riskCode; }
    public void setRiskCode(String riskCode) { this.riskCode = riskCode; }

    public String getRiskCategory() { return riskCategory; }
    public void setRiskCategory(String riskCategory) { this.riskCategory = riskCategory; }

    public String getMetricName() { return metricName; }
    public void setMetricName(String metricName) { this.metricName = metricName; }

    public BigDecimal getVariancePercentage() { return variancePercentage; }
    public void setVariancePercentage(BigDecimal variancePercentage) { this.variancePercentage = variancePercentage; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }

    public String getIdentifiedByName() { return identifiedByName; }
    public void setIdentifiedByName(String identifiedByName) { this.identifiedByName = identifiedByName; }
}
