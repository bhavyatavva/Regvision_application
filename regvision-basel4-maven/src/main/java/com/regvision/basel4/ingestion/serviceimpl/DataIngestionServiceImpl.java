package com.regvision.basel4.ingestion.serviceimpl;

import com.regvision.basel4.audit.service.AuditService;
import com.regvision.basel4.audit.serviceimpl.AuditServiceImpl;
import com.regvision.basel4.common.dto.SessionUser;
import com.regvision.basel4.common.exception.BusinessRuleException;
import com.regvision.basel4.common.exception.ValidationException;
import com.regvision.basel4.common.util.ChecksumUtil;
import com.regvision.basel4.common.util.CsvPayloadStore;
import com.regvision.basel4.common.util.CsvParserUtil;
import com.regvision.basel4.common.util.ValidationUtil;
import com.regvision.basel4.configmgmt.dao.BankDAO;
import com.regvision.basel4.configmgmt.daoimpl.BankDAOImpl;
import com.regvision.basel4.configmgmt.entity.Bank;
import com.regvision.basel4.ingestion.dao.DataFeedDAO;
import com.regvision.basel4.ingestion.dao.DataSubmissionDAO;
import com.regvision.basel4.ingestion.dao.IngestionScheduleDAO;
import com.regvision.basel4.ingestion.dao.IngestionScheduleRunDAO;
import com.regvision.basel4.ingestion.dao.SourceSystemDAO;
import com.regvision.basel4.ingestion.daoimpl.DataFeedDAOImpl;
import com.regvision.basel4.ingestion.daoimpl.DataSubmissionDAOImpl;
import com.regvision.basel4.ingestion.daoimpl.IngestionScheduleDAOImpl;
import com.regvision.basel4.ingestion.daoimpl.IngestionScheduleRunDAOImpl;
import com.regvision.basel4.ingestion.daoimpl.SourceSystemDAOImpl;
import com.regvision.basel4.ingestion.entity.DataFeed;
import com.regvision.basel4.ingestion.entity.DataSubmission;
import com.regvision.basel4.ingestion.entity.IngestionSchedule;
import com.regvision.basel4.ingestion.entity.IngestionScheduleRun;
import com.regvision.basel4.ingestion.entity.SourceSystem;
import com.regvision.basel4.ingestion.service.DataIngestionService;
import com.regvision.basel4.useraccess.dao.UserDAO;
import com.regvision.basel4.useraccess.dao.UserNotificationDAO;
import com.regvision.basel4.useraccess.daoimpl.UserDAOImpl;
import com.regvision.basel4.useraccess.daoimpl.UserNotificationDAOImpl;
import com.regvision.basel4.useraccess.entity.User;
import com.regvision.basel4.useraccess.entity.UserNotification;
import com.regvision.basel4.validation.dao.DqFileDAO;
import com.regvision.basel4.validation.daoimpl.DqFileDAOImpl;
import com.regvision.basel4.validation.entity.DqFile;

import java.io.IOException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public class DataIngestionServiceImpl implements DataIngestionService {
    private final SourceSystemDAO sourceSystemDAO;
    private final DataFeedDAO dataFeedDAO;
    private final IngestionScheduleDAO scheduleDAO;
    private final IngestionScheduleRunDAO scheduleRunDAO;
    private final DataSubmissionDAO submissionDAO;
    private final DqFileDAO dqFileDAO;
    private final BankDAO bankDAO;
    private final AuditService auditService;
    private final UserDAO userDAO;
    private final UserNotificationDAO notificationDAO;

    public DataIngestionServiceImpl() {
        this(
            new SourceSystemDAOImpl(),
            new DataFeedDAOImpl(),
            new IngestionScheduleDAOImpl(),
            new IngestionScheduleRunDAOImpl(),
            new DataSubmissionDAOImpl(),
            new DqFileDAOImpl(),
            new BankDAOImpl(),
            new AuditServiceImpl(),
            new UserDAOImpl(),
            new UserNotificationDAOImpl()
        );
    }

    public DataIngestionServiceImpl(
            SourceSystemDAO sourceSystemDAO,
            DataFeedDAO dataFeedDAO,
            IngestionScheduleDAO scheduleDAO,
            IngestionScheduleRunDAO scheduleRunDAO,
            DataSubmissionDAO submissionDAO,
            DqFileDAO dqFileDAO,
            BankDAO bankDAO,
            AuditService auditService,
            UserDAO userDAO,
            UserNotificationDAO notificationDAO) {
        this.sourceSystemDAO = sourceSystemDAO;
        this.dataFeedDAO = dataFeedDAO;
        this.scheduleDAO = scheduleDAO;
        this.scheduleRunDAO = scheduleRunDAO;
        this.submissionDAO = submissionDAO;
        this.dqFileDAO = dqFileDAO;
        this.bankDAO = bankDAO;
        this.auditService = auditService;
        this.userDAO = userDAO;
        this.notificationDAO = notificationDAO;
    }

    @Override
    public SourceSystem registerSourceSystem(SourceSystem sourceSystem) {
        return sourceSystemDAO.create(sourceSystem);
    }

    @Override
    public SourceSystem registerSourceSystem(SessionUser actor, long bankId, String sourceCode, String sourceName,
                                             String sourceType, String submissionChannel, String ip) {
        String name = ValidationUtil.safeTrim(sourceName);
        if (name.isEmpty()) {
            throw new ValidationException("Source system name is required.");
        }
        long resolvedBankId = bankId > 0 ? bankId : (actor.getBankId() != null ? actor.getBankId() : resolveDefaultBankId());
        String code = ValidationUtil.safeTrim(sourceCode).toUpperCase(Locale.ROOT);
        if (code.isEmpty()) {
            code = "SRC" + String.format("%03d", sourceSystemDAO.findAll().size() + 1);
        }

        SourceSystem ss = new SourceSystem();
        ss.setBankId(resolvedBankId);
        ss.setSourceCode(code);
        ss.setSourceName(name);
        ss.setSourceType(parseSourceType(sourceType));
        ss.setSubmissionChannel(parseChannel(submissionChannel));
        ss.setStatus(SourceSystem.Status.ACTIVE);
        ss.setCreatedBy(actor.getUsername());

        SourceSystem created = sourceSystemDAO.create(ss);
        auditService.log(
            actor, "DATA_INGESTION", "CREATE", "SOURCE_SYSTEM",
            created.getSourceCode(), null, created.getSourceName() + " (" + created.getStatus() + ")",
            "SUCCESS", "Registered source system " + created.getSourceName(), ip
        );
        return created;
    }

    @Override
    public List<SourceSystem> listSourceSystems() {
        return sourceSystemDAO.findAll();
    }

    @Override
    public boolean updateSourceSystemStatus(long sourceId, SourceSystem.Status status) {
        return sourceSystemDAO.updateStatus(sourceId, status);
    }

    @Override
    public SourceSystem toggleSourceSystemStatus(SessionUser actor, long sourceId, String status, String ip) {
        SourceSystem existing = sourceSystemDAO.findById(sourceId)
            .orElseThrow(() -> new BusinessRuleException("Source system not found: " + sourceId));

        SourceSystem.Status nextStatus;
        if (status != null && !status.trim().isEmpty()) {
            nextStatus = SourceSystem.Status.fromValue(status);
        } else {
            nextStatus = existing.getStatus() == SourceSystem.Status.ACTIVE
                ? SourceSystem.Status.INACTIVE
                : SourceSystem.Status.ACTIVE;
        }

        String oldVal = existing.getStatus().name();
        sourceSystemDAO.updateStatus(sourceId, nextStatus);
        existing.setStatus(nextStatus);

        auditService.log(
            actor, "DATA_INGESTION", "UPDATE", "SOURCE_SYSTEM",
            existing.getSourceCode(), oldVal, nextStatus.name(),
            "SUCCESS", "Source connection updated for " + existing.getSourceName(), ip
        );
        return existing;
    }

    @Override
    public DataFeed createDataFeed(DataFeed dataFeed) {
        return dataFeedDAO.create(dataFeed);
    }

    @Override
    public DataFeed createDataFeed(SessionUser actor, long sourceId, String feedCode, String feedName,
                                   String feedFormat, String frequency, String ip) {
        String name = ValidationUtil.safeTrim(feedName);
        if (sourceId <= 0 || name.isEmpty()) {
            throw new ValidationException("Source system and feed name are required.");
        }
        String code = ValidationUtil.safeTrim(feedCode).toUpperCase(Locale.ROOT);
        if (code.isEmpty()) {
            code = "FD" + String.format("%03d", dataFeedDAO.findAll().size() + 1);
        }

        DataFeed feed = new DataFeed();
        feed.setSourceId(sourceId);
        feed.setFeedCode(code);
        feed.setFeedName(name);
        feed.setFeedFormat(parseFeedFormat(feedFormat));
        feed.setFrequency(parseFeedFrequency(frequency));
        feed.setStatus(DataFeed.Status.ACTIVE);
        feed.setCreatedBy(actor.getUsername());

        DataFeed created = dataFeedDAO.create(feed);
        auditService.log(
            actor, "DATA_INGESTION", "CREATE", "DATA_FEED",
            created.getFeedCode(), null, created.getFeedName() + " (" + created.getFeedFormat() + "/" + created.getFrequency() + ")",
            "SUCCESS", "Created data feed " + created.getFeedName(), ip
        );
        return created;
    }

    @Override
    public List<DataFeed> listDataFeeds() {
        return dataFeedDAO.findAll();
    }

    @Override
    public List<DataFeed> listFeedsBySource(long sourceId) {
        return dataFeedDAO.findBySourceId(sourceId);
    }

    @Override
    public List<IngestionSchedule> listAllSchedules() {
        return scheduleDAO.findAll();
    }

    @Override
    public IngestionSchedule saveOrUpdateSchedule(
            long feedId,
            String scheduleExpression,
            String timeZone,
            OffsetDateTime nextExpectedAt,
            String createdBy,
            Long updatedBy) {
        Optional<IngestionSchedule> existing =
            scheduleDAO.findByFeedAndExpression(feedId, scheduleExpression);
        if (existing.isPresent()) {
            IngestionSchedule schedule = existing.get();
            schedule.setTimeZone(timeZone != null ? timeZone : schedule.getTimeZone());
            schedule.setNextExpectedAt(nextExpectedAt);
            schedule.setStatus(IngestionSchedule.ScheduleStatus.ACTIVE);
            schedule.setUpdatedBy(updatedBy);
            scheduleDAO.update(schedule);
            return schedule;
        }
        IngestionSchedule schedule = new IngestionSchedule();
        schedule.setFeedId(feedId);
        schedule.setScheduleExpression(scheduleExpression);
        schedule.setTimeZone(timeZone != null ? timeZone : "UTC");
        schedule.setNextExpectedAt(nextExpectedAt);
        schedule.setStatus(IngestionSchedule.ScheduleStatus.ACTIVE);
        schedule.setCreatedBy(createdBy);
        return scheduleDAO.create(schedule);
    }

    @Override
    public IngestionSchedule saveOrUpdateSchedule(SessionUser actor, long feedId, String frequencyOrCron,
                                                  String timeZone, String ip) {
        DataFeed feed = dataFeedDAO.findById(feedId)
            .orElseThrow(() -> new ValidationException("Unknown feed ID: " + feedId));

        String raw = ValidationUtil.safeTrim(frequencyOrCron);
        String cron = mapFrequencyToCron(raw);
        OffsetDateTime nextExpected = OffsetDateTime.now(ZoneOffset.UTC).plusHours(24);
        if ("HOURLY".equalsIgnoreCase(raw)) {
            nextExpected = OffsetDateTime.now(ZoneOffset.UTC).plusHours(1);
        }

        // Also update the feed's configured frequency if a frequency keyword was passed
        DataFeed.FeedFrequency parsedFreq = tryParseFrequency(raw);
        if (parsedFreq != null && parsedFreq != feed.getFrequency()) {
            feed.setFrequency(parsedFreq);
            dataFeedDAO.update(feed);
        }

        IngestionSchedule saved = saveOrUpdateSchedule(
            feedId, cron, ValidationUtil.safeTrim(timeZone).isEmpty() ? "UTC" : timeZone.trim(),
            nextExpected, actor.getUsername(), actor.getUserId()
        );
        auditService.log(
            actor, "DATA_INGESTION", "UPDATE", "INGESTION_SCHEDULE",
            feed.getFeedCode(), null, cron,
            "SUCCESS", "Saved ingestion schedule for " + feed.getFeedName(), ip
        );
        return saved;
    }

    @Override
    public DataSubmission ingestFileSubmission(
            long feedId,
            String idempotencyKey,
            DataSubmission.SubmissionType submissionType,
            String fileName,
            String sourceFileName,
            String reportingPeriod,
            byte[] fileBytes,
            String createdBy,
            Long scheduleRunId,
            boolean autoRegisterForDq) {
        if (fileBytes == null || fileBytes.length == 0) {
            throw new ValidationException("Uploaded file content must not be empty.");
        }
        Optional<DataSubmission> existing =
            submissionDAO.findByFeedAndIdempotencyKey(feedId, idempotencyKey);
        if (existing.isPresent()) {
            return existing.get();
        }
        DataFeed feed = dataFeedDAO.findById(feedId)
            .orElseThrow(() -> new ValidationException("Unknown feed_id=" + feedId));
        SourceSystem source = sourceSystemDAO.findById(feed.getSourceId())
            .orElseThrow(() -> new ValidationException("Unknown source_id=" + feed.getSourceId()));

        String checksum = ChecksumUtil.sha256Hex(fileBytes);
        long recordCount = (feed.getFeedFormat() == DataFeed.FeedFormat.CSV ||
            (fileName != null && fileName.toLowerCase(Locale.ROOT).endsWith(".csv")))
            ? CsvParserUtil.countDataRows(fileBytes)
            : 0L;

        DataSubmission submission = new DataSubmission();
        submission.setFeedId(feedId);
        submission.setIdempotencyKey(idempotencyKey);
        submission.setFileChecksum(checksum);
        submission.setSubmissionType(submissionType != null ? submissionType : DataSubmission.SubmissionType.INITIAL);
        submission.setFileName(fileName);
        submission.setSourceFileName(sourceFileName != null ? sourceFileName : fileName);
        submission.setSourceRecordCount(recordCount);
        submission.setReportingPeriod(reportingPeriod != null && !reportingPeriod.trim().isEmpty()
            ? reportingPeriod.trim() : LocalDate.now().toString());
        submission.setStatus(DataSubmission.Status.RECEIVED);
        submission.setCreatedBy(createdBy);

        DataSubmission persisted = submissionDAO.recordSubmissionAndLinkRun(
            submission,
            scheduleRunId,
            IngestionScheduleRun.RunStatus.COMPLETED,
            null
        );

        try {
            CsvPayloadStore.saveSubmissionPayload(persisted.getSubmissionId(), fileBytes);
        } catch (IOException e) {
            throw new BusinessRuleException("Failed to stage uploaded CSV payload: " + e.getMessage());
        }

        if (autoRegisterForDq && !dqFileDAO.existsBySubmissionId(persisted.getSubmissionId())) {
            DqFile dqFile = new DqFile();
            dqFile.setSubmissionId(persisted.getSubmissionId());
            dqFile.setFeedName(feed.getFeedName());
            dqFile.setSourceSystem(source.getSourceName());
            dqFile.setFileName(fileName != null ? fileName : feed.getFeedCode() + ".csv");
            dqFile.setRecordCount(recordCount);
            dqFile.setValidationStatus("PENDING");
            dqFile.setCreatedBy(createdBy);
            dqFileDAO.create(dqFile);
        }
        return persisted;
    }

    @Override
    public DataSubmission ingestUploadedFile(SessionUser actor, long feedId, String idempotencyKey,
                                             String submissionType, String fileName, String reportingPeriod,
                                             byte[] fileBytes, String ip) {
        String key = ValidationUtil.safeTrim(idempotencyKey);
        if (key.isEmpty()) {
            key = ChecksumUtil.sha256Hex(fileBytes) + "-" + System.currentTimeMillis();
        }
        DataSubmission.SubmissionType type = DataSubmission.SubmissionType.INITIAL;
        if (submissionType != null && !submissionType.trim().isEmpty()) {
            type = DataSubmission.SubmissionType.fromValue(submissionType);
        }
        String period = ValidationUtil.safeTrim(reportingPeriod).isEmpty()
            ? LocalDate.now().toString()
            : reportingPeriod.trim();

        DataSubmission sub = ingestFileSubmission(
            feedId, key, type, fileName, fileName, period, fileBytes, actor.getUsername(), null, true
        );
        auditService.log(
            actor, "DATA_INGESTION", "UPLOAD", "DATA_SUBMISSION",
            String.valueOf(sub.getSubmissionId()), null,
            sub.getFileName() + " (" + sub.getSourceRecordCount() + " rows)",
            "SUCCESS", "Ingested file " + sub.getFileName() + " and registered for DQ validation", ip
        );
        notifyDqaOnNewFile(sub);
        return sub;
    }

    @Override
    public IngestionScheduleRun startScheduledRun(
            long scheduleId,
            long feedId,
            OffsetDateTime expectedAt,
            OffsetDateTime nextExpectedAt,
            String createdBy,
            Long updatedBy) {
        IngestionScheduleRun run = new IngestionScheduleRun();
        run.setScheduleId(scheduleId);
        run.setFeedId(feedId);
        run.setExpectedAt(expectedAt != null ? expectedAt : OffsetDateTime.now(ZoneOffset.UTC));
        run.setStartedAt(OffsetDateTime.now(ZoneOffset.UTC));
        run.setRunStatus(IngestionScheduleRun.RunStatus.RUNNING);
        run.setCreatedBy(createdBy);
        return scheduleRunDAO.startScheduleRun(run, nextExpectedAt, updatedBy);
    }

    @Override
    public boolean completeScheduledRun(
            long scheduleRunId,
            IngestionScheduleRun.RunStatus runStatus,
            Long submissionId,
            String errorMessage,
            Long updatedBy) {
        return scheduleRunDAO.updateStatusAndCompletion(
            scheduleRunId,
            runStatus,
            null,
            OffsetDateTime.now(ZoneOffset.UTC),
            errorMessage,
            submissionId,
            updatedBy
        );
    }

    @Override
    public IngestionScheduleRun triggerManualFeedRun(SessionUser actor, long feedId, String ip) {
        DataFeed feed = dataFeedDAO.findById(feedId)
            .orElseThrow(() -> new BusinessRuleException("Data feed not found: " + feedId));
        SourceSystem source = sourceSystemDAO.findById(feed.getSourceId())
            .orElseThrow(() -> new BusinessRuleException("Source system not found: " + feed.getSourceId()));

        List<IngestionSchedule> schedules = scheduleDAO.findByFeedId(feedId);
        IngestionSchedule schedule = schedules.isEmpty()
            ? saveOrUpdateSchedule(feedId, mapFrequencyToCron(feed.getFrequency().name()), "UTC",
                OffsetDateTime.now(ZoneOffset.UTC).plusDays(1), actor.getUsername(), actor.getUserId())
            : schedules.get(0);

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        IngestionScheduleRun run = startScheduledRun(
            schedule.getScheduleId(), feedId, now, now.plusDays(1), actor.getUsername(), actor.getUserId()
        );

        if (source.getStatus() != SourceSystem.Status.ACTIVE) {
            String err = "Source connection unavailable for " + source.getSourceName();
            completeScheduledRun(run.getScheduleRunId(), IngestionScheduleRun.RunStatus.FAILED, null, err, actor.getUserId());
            run.setRunStatus(IngestionScheduleRun.RunStatus.FAILED);
            run.setErrorMessage(err);
            run.setCompletedAt(OffsetDateTime.now(ZoneOffset.UTC));
            auditService.log(
                actor, "DATA_INGESTION", "RUN", "INGESTION_SCHEDULE_RUN",
                String.valueOf(run.getScheduleRunId()), "RUNNING", "FAILED",
                "FAILED", err, ip
            );
            notifyDoaOnFailure(feed, err);
            return run;
        }

        completeScheduledRun(run.getScheduleRunId(), IngestionScheduleRun.RunStatus.COMPLETED, null, null, actor.getUserId());
        run.setRunStatus(IngestionScheduleRun.RunStatus.COMPLETED);
        run.setCompletedAt(OffsetDateTime.now(ZoneOffset.UTC));
        auditService.log(
            actor, "DATA_INGESTION", "RUN", "INGESTION_SCHEDULE_RUN",
            String.valueOf(run.getScheduleRunId()), "RUNNING", "COMPLETED",
            "SUCCESS", "Executed feed " + feed.getFeedName(), ip
        );
        return run;
    }

    @Override
    public List<IngestionScheduleRun> listRecentRuns(int limit) {
        return scheduleRunDAO.findRecentRuns(limit);
    }

    @Override
    public List<DataSubmission> listSubmissions() {
        return submissionDAO.findAll();
    }

    @Override
    public Optional<DataSubmission> findSubmissionByIdempotencyKey(long feedId, String idempotencyKey) {
        return submissionDAO.findByFeedAndIdempotencyKey(feedId, idempotencyKey);
    }

    @Override
    public Map<String, Object> getFeedStatusDashboardSummary(String reportingPeriod) {
        Map<String, Long> sourceStatusCounts = sourceSystemDAO.countByStatus();
        Map<String, Long> feedStatusCounts = dataFeedDAO.countByStatus();
        Map<String, Long> runStatusCounts = scheduleRunDAO.countRunsByStatus();
        Map<String, Long> submissionStatusCounts = submissionDAO.countByStatus();
        long totalRuns = runStatusCounts.values().stream().mapToLong(Long::longValue).sum();
        long successRuns = runStatusCounts.getOrDefault("SUCCESS", 0L)
            + runStatusCounts.getOrDefault("COMPLETED", 0L);
        double healthPct = totalRuns == 0 ? 100.0 : (successRuns * 100.0) / totalRuns;
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("registeredSources", sourceStatusCounts.values().stream().mapToLong(Long::longValue).sum());
        summary.put("activeFeeds", feedStatusCounts.getOrDefault("ACTIVE", 0L));
        summary.put("recordsReceived", submissionDAO.sumSourceRecordCountByReportingPeriod(reportingPeriod));
        summary.put("feedHealthPct", Math.round(healthPct * 100.0) / 100.0);
        summary.put("runStatusDistribution", runStatusCounts);
        summary.put("submissionStatusDistribution", submissionStatusCounts);
        return summary;
    }

    private long resolveDefaultBankId() {
        List<Bank> banks = bankDAO.findAllActive();
        if (banks.isEmpty()) {
            throw new BusinessRuleException("No active bank record found in BANKS master table.");
        }
        return banks.get(0).getBankId();
    }

    private SourceSystem.SourceType parseSourceType(String raw) {
        String norm = ValidationUtil.safeTrim(raw).toUpperCase(Locale.ROOT).replace(" ", "_");
        switch (norm) {
            case "CORE_BANKING": return SourceSystem.SourceType.CORE_BANKING;
            case "LOANS":
            case "RISK_ENGINE": return SourceSystem.SourceType.RISK_ENGINE;
            case "TREASURY": return SourceSystem.SourceType.TREASURY;
            case "FINANCE":
            case "GL_LEDGER": return SourceSystem.SourceType.GL_LEDGER;
            case "DATA_WAREHOUSE": return SourceSystem.SourceType.DATA_WAREHOUSE;
            case "EXTERNAL_VENDOR": return SourceSystem.SourceType.EXTERNAL_VENDOR;
            default: return SourceSystem.SourceType.CORE_BANKING;
        }
    }

    private SourceSystem.SubmissionChannel parseChannel(String raw) {
        String norm = ValidationUtil.safeTrim(raw).toUpperCase(Locale.ROOT).replace(" ", "_");
        switch (norm) {
            case "DATABASE":
            case "BATCH_ETL": return SourceSystem.SubmissionChannel.BATCH_ETL;
            case "API":
            case "REST_API": return SourceSystem.SubmissionChannel.REST_API;
            case "SFTP": return SourceSystem.SubmissionChannel.SFTP;
            case "KAFKA": return SourceSystem.SubmissionChannel.KAFKA;
            case "OBJECT_STORAGE": return SourceSystem.SubmissionChannel.OBJECT_STORAGE;
            case "MANUAL_UPLOAD": return SourceSystem.SubmissionChannel.MANUAL_UPLOAD;
            default: return SourceSystem.SubmissionChannel.MANUAL_UPLOAD;
        }
    }

    private DataFeed.FeedFormat parseFeedFormat(String raw) {
        String norm = ValidationUtil.safeTrim(raw).toUpperCase(Locale.ROOT).replace(" ", "_");
        if (norm.isEmpty()) return DataFeed.FeedFormat.CSV;
        return DataFeed.FeedFormat.fromValue(norm);
    }

    private DataFeed.FeedFrequency parseFeedFrequency(String raw) {
        DataFeed.FeedFrequency parsed = tryParseFrequency(raw);
        return parsed != null ? parsed : DataFeed.FeedFrequency.DAILY;
    }

    private DataFeed.FeedFrequency tryParseFrequency(String raw) {
        String norm = ValidationUtil.safeTrim(raw).toUpperCase(Locale.ROOT).replace("-", "_").replace(" ", "_");
        switch (norm) {
            case "REAL_TIME":
            case "HOURLY":
            case "DAILY":
            case "WEEKLY":
            case "MONTHLY":
            case "QUARTERLY":
            case "ON_DEMAND":
                return DataFeed.FeedFrequency.valueOf(norm);
            default:
                return null;
        }
    }

    private String mapFrequencyToCron(String freq) {
        String norm = ValidationUtil.safeTrim(freq).toUpperCase(Locale.ROOT);
        switch (norm) {
            case "HOURLY": return "0 * * * *";
            case "WEEKLY": return "0 2 * * 1";
            case "MONTHLY": return "0 2 1 * *";
            case "QUARTERLY": return "0 2 1 */3 *";
            case "DAILY": return "0 2 * * *";
            default: return norm.isEmpty() ? "0 2 * * *" : norm;
        }
    }

    private void notifyDoaOnFailure(DataFeed feed, String err) {
        for (User u : userDAO.findAll()) {
            if ("ACTIVE".equalsIgnoreCase(u.getStatus()) && "doa".equalsIgnoreCase(u.getRoleCode())) {
                UserNotification n = new UserNotification();
                n.setUserId(u.getUserId());
                n.setNotificationType("SYSTEM_ALERT");
                n.setNotificationTitle("Feed Execution Failed: " + feed.getFeedName());
                n.setNotificationMessage(err);
                n.setPriority("HIGH");
                n.setRelatedEntityType("DATA_FEED");
                n.setRelatedEntityId(feed.getFeedId());
                notificationDAO.create(n);
            }
        }
    }

    private void notifyDqaOnNewFile(DataSubmission sub) {
        for (User u : userDAO.findAll()) {
            if ("ACTIVE".equalsIgnoreCase(u.getStatus()) && "dqa".equalsIgnoreCase(u.getRoleCode())) {
                UserNotification n = new UserNotification();
                n.setUserId(u.getUserId());
                n.setNotificationType("DQ_ALERT");
                n.setNotificationTitle("New File Ready for DQ Validation: " + sub.getFileName());
                n.setNotificationMessage("Submission #" + sub.getSubmissionId() + " (" + sub.getSourceRecordCount() + " rows) staged for validation.");
                n.setPriority("NORMAL");
                n.setRelatedEntityType("DATA_SUBMISSION");
                n.setRelatedEntityId(sub.getSubmissionId());
                notificationDAO.create(n);
            }
        }
    }
}
