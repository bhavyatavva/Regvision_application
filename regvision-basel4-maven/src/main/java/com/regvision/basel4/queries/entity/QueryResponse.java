package com.regvision.basel4.queries.entity;

import java.time.OffsetDateTime;

public class QueryResponse {
    private long responseId;
    private String recordType = "RESPONSE";
    private Long queryId;
    private Long exceptionId;
    private Long commentId;
    private String responseType;
    private String commentType;
    private String responseText;
    private String commentText;
    private String decision;
    private Long submittedBy;
    private Long commentedBy;
    private String commentCreatedBy;
    private OffsetDateTime submittedAt;
    private OffsetDateTime commentedAt;
    private String commentStatus;
    private int sequenceNo;

    // Transient
    private String submittedByName;

    public long getResponseId() { return responseId; }
    public void setResponseId(long responseId) { this.responseId = responseId; }
    public String getRecordType() { return recordType; }
    public void setRecordType(String recordType) { this.recordType = recordType; }
    public Long getQueryId() { return queryId; }
    public void setQueryId(Long queryId) { this.queryId = queryId; }
    public Long getExceptionId() { return exceptionId; }
    public void setExceptionId(Long exceptionId) { this.exceptionId = exceptionId; }
    public Long getCommentId() { return commentId; }
    public void setCommentId(Long commentId) { this.commentId = commentId; }
    public String getResponseType() { return responseType; }
    public void setResponseType(String responseType) { this.responseType = responseType; }
    public String getCommentType() { return commentType; }
    public void setCommentType(String commentType) { this.commentType = commentType; }
    public String getResponseText() { return responseText; }
    public void setResponseText(String responseText) { this.responseText = responseText; }
    public String getCommentText() { return commentText; }
    public void setCommentText(String commentText) { this.commentText = commentText; }
    public String getDecision() { return decision; }
    public void setDecision(String decision) { this.decision = decision; }
    public Long getSubmittedBy() { return submittedBy; }
    public void setSubmittedBy(Long submittedBy) { this.submittedBy = submittedBy; }
    public Long getCommentedBy() { return commentedBy; }
    public void setCommentedBy(Long commentedBy) { this.commentedBy = commentedBy; }
    public String getCommentCreatedBy() { return commentCreatedBy; }
    public void setCommentCreatedBy(String commentCreatedBy) { this.commentCreatedBy = commentCreatedBy; }
    public OffsetDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(OffsetDateTime submittedAt) { this.submittedAt = submittedAt; }
    public OffsetDateTime getCommentedAt() { return commentedAt; }
    public void setCommentedAt(OffsetDateTime commentedAt) { this.commentedAt = commentedAt; }
    public String getCommentStatus() { return commentStatus; }
    public void setCommentStatus(String commentStatus) { this.commentStatus = commentStatus; }
    public int getSequenceNo() { return sequenceNo; }
    public void setSequenceNo(int sequenceNo) { this.sequenceNo = sequenceNo; }
    public String getSubmittedByName() { return submittedByName; }
    public void setSubmittedByName(String submittedByName) { this.submittedByName = submittedByName; }
}
