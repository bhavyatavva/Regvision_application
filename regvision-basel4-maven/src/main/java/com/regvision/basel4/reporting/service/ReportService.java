package com.regvision.basel4.reporting.service;

import com.regvision.basel4.common.dto.SessionUser;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface ReportService {
    final class ExportPayload {
        private final String fileName;
        private final String contentType;
        private final byte[] content;
        private final long exportId;

        public ExportPayload(String fileName, String contentType, byte[] content, long exportId) {
            this.fileName = fileName;
            this.contentType = contentType;
            this.content = content;
            this.exportId = exportId;
        }

        public String getFileName() { return fileName; }
        public String getContentType() { return contentType; }
        public byte[] getContent() { return content; }
        public long getExportId() { return exportId; }
    }

    Map<String, Object> getGenerationOptions(SessionUser actor);

    Map<String, Object> listReports(SessionUser actor, String status, String bankName, String period, String search, boolean viewOnly);

    Map<String, Object> getReportDetail(SessionUser actor, long reportId);

    Map<String, Object> generateReport(SessionUser actor, List<Long> calculationIds, Long reportRequestId,
                                       String bankName, String reportName, String reportType,
                                       String reportingPeriod, LocalDate businessDate,
                                       String regenerationReason, boolean submitWorkflow, String ip);

    Map<String, Object> publishReport(SessionUser actor, long reportId, String comments, String ip);

    Map<String, Object> archiveReport(SessionUser actor, long reportId, String ip);

    Map<String, Object> updateAccessAssignment(SessionUser actor, long reportId, long assignedUserId,
                                               String permissionType, String assignmentStatus, String ip);

    ExportPayload exportReport(SessionUser actor, long reportId, String format, String ip);
}
