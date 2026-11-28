package com.regvision.basel4.reporting.entity;

import java.time.OffsetDateTime;

public class ReportAccessAssignment {
    private long assignmentId;
    private long reportId;
    private String accessScope = "USER";
    private int precedenceRank = 1;
    private String permissionType = "VIEW";
    private long assignedUserId;
    private String assignmentStatus = "ACTIVE";
    private long assignedBy;
    private OffsetDateTime assignedAt;

    // Transient display fields
    private String assignedUserName;
    private String assignedEmployeeCode;
    private String assignedByName;

    public long getAssignmentId() { return assignmentId; }
    public void setAssignmentId(long assignmentId) { this.assignmentId = assignmentId; }
    public long getReportId() { return reportId; }
    public void setReportId(long reportId) { this.reportId = reportId; }
    public String getAccessScope() { return accessScope; }
    public void setAccessScope(String accessScope) { this.accessScope = accessScope; }
    public int getPrecedenceRank() { return precedenceRank; }
    public void setPrecedenceRank(int precedenceRank) { this.precedenceRank = precedenceRank; }
    public String getPermissionType() { return permissionType; }
    public void setPermissionType(String permissionType) { this.permissionType = permissionType; }
    public long getAssignedUserId() { return assignedUserId; }
    public void setAssignedUserId(long assignedUserId) { this.assignedUserId = assignedUserId; }
    public String getAssignmentStatus() { return assignmentStatus; }
    public void setAssignmentStatus(String assignmentStatus) { this.assignmentStatus = assignmentStatus; }
    public long getAssignedBy() { return assignedBy; }
    public void setAssignedBy(long assignedBy) { this.assignedBy = assignedBy; }
    public OffsetDateTime getAssignedAt() { return assignedAt; }
    public void setAssignedAt(OffsetDateTime assignedAt) { this.assignedAt = assignedAt; }
    public String getAssignedUserName() { return assignedUserName; }
    public void setAssignedUserName(String assignedUserName) { this.assignedUserName = assignedUserName; }
    public String getAssignedEmployeeCode() { return assignedEmployeeCode; }
    public void setAssignedEmployeeCode(String assignedEmployeeCode) { this.assignedEmployeeCode = assignedEmployeeCode; }
    public String getAssignedByName() { return assignedByName; }
    public void setAssignedByName(String assignedByName) { this.assignedByName = assignedByName; }
}
