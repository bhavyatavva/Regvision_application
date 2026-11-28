package com.regvision.basel4.queries.service;

import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.reconciliation.entity.EvidenceDocument;

import java.io.InputStream;
import java.util.List;
import java.util.Map;

public interface QueryService {
    Map<String, Object> getOptions(SessionUser actor);

    Map<String, Object> listQueries(String status, String priority, String search);

    Map<String, Object> getQueryDetail(long queryId);

    Map<String, Object> createQuery(SessionUser actor, Long reportId, String reportName,
                                    Long assignedToUserId, String assignedToTeam,
                                    String priority, String description,
                                    String attachmentName, String mimeType,
                                    long attachmentSize, InputStream attachmentStream, String ip);

    Map<String, Object> addResponse(SessionUser actor, long queryId, String responseText,
                                    String responseType, String decision, String targetStatus,
                                    String attachmentName, String mimeType,
                                    long attachmentSize, InputStream attachmentStream, String ip);

    Map<String, Object> updateStatus(SessionUser actor, long queryId, String newStatus,
                                     String resolutionSummary, String ip);

    EvidenceDocument getAttachmentForDownload(long evidenceId);

    List<Map<String, Object>> listAssignableUsers();
}
