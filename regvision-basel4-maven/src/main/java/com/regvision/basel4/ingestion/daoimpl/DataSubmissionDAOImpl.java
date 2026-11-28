package com.regvision.basel4.ingestion.daoimpl;

import com.regvision.basel4.ingestion.dao.DataSubmissionDAO;
import com.regvision.basel4.ingestion.entity.DataSubmission;
import com.regvision.basel4.ingestion.entity.IngestionScheduleRun;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.common.exception.DuplicateRecordException;
import com.regvision.basel4.common.exception.ValidationException;
import com.regvision.basel4.common.config.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class DataSubmissionDAOImpl implements DataSubmissionDAO {

    private static final String BASE_SELECT =
        "SELECT submission_id, feed_id, idempotency_key, file_checksum, submission_type, "
            + "file_name, source_file_name, source_record_count, reporting_period, "
            + "submission_time, status, created_by "
            + "FROM DATA_SUBMISSIONS";

    @Override
    public DataSubmission create(DataSubmission submission) {
        validateForCreate(submission);
        try (Connection conn = DBConnection.getConnection()) {
            return insertInternal(conn, submission);
        } catch (SQLException ex) {
            throw translateSqlException("Failed to create DATA_SUBMISSIONS record.", ex);
        }
    }

    @Override
    public DataSubmission recordSubmissionAndLinkRun(
            DataSubmission submission,
            Long scheduleRunId,
            IngestionScheduleRun.RunStatus targetRunStatus,
            Long updatedBy) {

        validateForCreate(submission);

        Connection conn = null;
        boolean originalAutoCommit = true;
        try {
            conn = DBConnection.getConnection();
            originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);

            DataSubmission inserted = insertInternal(conn, submission);

            if (scheduleRunId != null) {
                IngestionScheduleRun.RunStatus effectiveRunStatus =
                    targetRunStatus != null
                        ? targetRunStatus
                        : IngestionScheduleRun.RunStatus.COMPLETED;

                String updateRunSql =
                    "UPDATE INGESTION_SCHEDULE_RUNS "
                        + "SET submission_id = ?, run_status = ?, "
                        + "completed_at = COALESCE(completed_at, CURRENT_TIMESTAMP), "
                        + "updated_by = ?, updated_at = CURRENT_TIMESTAMP "
                        + "WHERE schedule_run_id = ?";

                try (PreparedStatement ps = conn.prepareStatement(updateRunSql)) {
                    ps.setLong(1, inserted.getSubmissionId());
                    ps.setString(2, effectiveRunStatus.name());
                    setNullableLong(ps, 3, updatedBy);
                    ps.setLong(4, scheduleRunId);

                    int updatedRows = ps.executeUpdate();
                    if (updatedRows == 0) {
                        throw new ValidationException(
                            "Target INGESTION_SCHEDULE_RUNS not found for schedule_run_id="
                                + scheduleRunId
                        );
                    }
                }
            }

            conn.commit();
            return inserted;
        } catch (SQLException ex) {
            DBConnection.rollbackQuietly(conn);
            throw translateSqlException("Failed transactional recordSubmissionAndLinkRun.", ex);
        } catch (RuntimeException ex) {
            DBConnection.rollbackQuietly(conn);
            throw ex;
        } finally {
            DBConnection.restoreAutoCommitQuietly(conn, originalAutoCommit);
            if (conn != null) {
                try {
                    conn.close();
                } catch (SQLException ignored) {
                    // Closed cleanly.
                }
            }
        }
    }

    @Override
    public Optional<DataSubmission> findById(long submissionId) {
        String sql = BASE_SELECT + " WHERE submission_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, submissionId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to find DATA_SUBMISSIONS id=" + submissionId, ex);
        }
    }

    @Override
    public Optional<DataSubmission> findByFeedAndIdempotencyKey(long feedId, String idempotencyKey) {
        if (isBlank(idempotencyKey)) {
            return Optional.empty();
        }
        String sql = BASE_SELECT + " WHERE feed_id = ? AND idempotency_key = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, feedId);
            ps.setString(2, idempotencyKey.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw translateSqlException(
                "Failed to find DATA_SUBMISSIONS for feed_id=" + feedId + " and idempotency_key.",
                ex
            );
        }
    }

    @Override
    public List<DataSubmission> findAll() {
        String sql = BASE_SELECT + " ORDER BY submission_time DESC, submission_id DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<DataSubmission> results = new ArrayList<>();
            while (rs.next()) {
                results.add(mapRow(rs));
            }
            return results;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to list all DATA_SUBMISSIONS.", ex);
        }
    }

    @Override
    public List<DataSubmission> findByFeedId(long feedId) {
        return findByFilters(feedId, null, null, null);
    }

    @Override
    public List<DataSubmission> findByReportingPeriod(String reportingPeriod) {
        if (isBlank(reportingPeriod)) {
            throw new ValidationException("reportingPeriod must not be null or blank.");
        }
        return findByFilters(null, reportingPeriod.trim(), null, null);
    }

    @Override
    public List<DataSubmission> findByStatus(DataSubmission.Status status) {
        if (status == null) {
            throw new ValidationException("status must not be null.");
        }
        return findByFilters(null, null, null, status);
    }

    @Override
    public List<DataSubmission> findByFilters(
            Long feedId,
            String reportingPeriod,
            DataSubmission.SubmissionType submissionType,
            DataSubmission.Status status) {

        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (feedId != null) {
            sql.append(" AND feed_id = ?");
            params.add(feedId);
        }
        if (!isBlank(reportingPeriod)) {
            sql.append(" AND reporting_period = ?");
            params.add(reportingPeriod.trim());
        }
        if (submissionType != null) {
            sql.append(" AND submission_type = ?");
            params.add(submissionType.name());
        }
        if (status != null) {
            sql.append(" AND status = ?");
            params.add(status.name());
        }
        sql.append(" ORDER BY submission_time DESC, submission_id DESC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<DataSubmission> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to filter DATA_SUBMISSIONS.", ex);
        }
    }

    @Override
    public boolean updateStatus(long submissionId, DataSubmission.Status status) {
        if (status == null) {
            throw new ValidationException("status must not be null.");
        }
        String sql = "UPDATE DATA_SUBMISSIONS SET status = ? WHERE submission_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setLong(2, submissionId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw translateSqlException(
                "Failed to update DATA_SUBMISSIONS status for submission_id=" + submissionId,
                ex
            );
        }
    }

    @Override
    public boolean updateMetadataAndStatus(DataSubmission submission) {
        if (submission == null || submission.getSubmissionId() == null) {
            throw new ValidationException("submissionId must not be null for update.");
        }
        if (submission.getSubmissionType() == null || submission.getStatus() == null) {
            throw new ValidationException("submissionType and status are mandatory.");
        }
        if (submission.getSourceRecordCount() != null && submission.getSourceRecordCount() < 0) {
            throw new ValidationException("sourceRecordCount must be >= 0.");
        }
        if (isBlank(submission.getReportingPeriod())
                || submission.getReportingPeriod().trim().length() > 30) {
            throw new ValidationException("reportingPeriod is mandatory and must be <= 30 characters.");
        }
        validateOptionalLength(submission.getFileName(), 255, "fileName");
        validateOptionalLength(submission.getSourceFileName(), 255, "sourceFileName");

        String sql =
            "UPDATE DATA_SUBMISSIONS "
                + "SET submission_type = ?, file_name = ?, source_file_name = ?, "
                + "source_record_count = ?, reporting_period = ?, status = ? "
                + "WHERE submission_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, submission.getSubmissionType().name());
            setNullableString(ps, 2, submission.getFileName());
            setNullableString(ps, 3, submission.getSourceFileName());
            setNullableLong(ps, 4, submission.getSourceRecordCount());
            ps.setString(5, submission.getReportingPeriod().trim());
            ps.setString(6, submission.getStatus().name());
            ps.setLong(7, submission.getSubmissionId());
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw translateSqlException(
                "Failed to update DATA_SUBMISSIONS id=" + submission.getSubmissionId(),
                ex
            );
        }
    }

    @Override
    public boolean deleteById(long submissionId) {
        String sql = "DELETE FROM DATA_SUBMISSIONS WHERE submission_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, submissionId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            if ("23503".equals(ex.getSQLState())) {
                throw new DataAccessException(
                    "Cannot delete DATA_SUBMISSIONS id=" + submissionId
                        + " because downstream DQ/Exception/Report records reference it (ON DELETE RESTRICT).",
                    ex.getSQLState(),
                    ex
                );
            }
            throw translateSqlException("Failed to delete DATA_SUBMISSIONS id=" + submissionId, ex);
        }
    }

    @Override
    public boolean existsByFeedAndIdempotencyKey(long feedId, String idempotencyKey) {
        if (isBlank(idempotencyKey)) {
            return false;
        }
        String sql = "SELECT 1 FROM DATA_SUBMISSIONS WHERE feed_id = ? AND idempotency_key = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, feedId);
            ps.setString(2, idempotencyKey.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            throw translateSqlException(
                "Failed to check idempotency key existence for feed_id=" + feedId,
                ex
            );
        }
    }

    @Override
    public Map<String, Long> countByStatus() {
        String sql =
            "SELECT status, COUNT(*) AS total_count FROM DATA_SUBMISSIONS GROUP BY status ORDER BY status";
        Map<String, Long> counts = new LinkedHashMap<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(rs.getString("status"), rs.getLong("total_count"));
            }
            return counts;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to count DATA_SUBMISSIONS by status.", ex);
        }
    }

    @Override
    public long sumSourceRecordCountByReportingPeriod(String reportingPeriod) {
        if (isBlank(reportingPeriod)) {
            throw new ValidationException("reportingPeriod must not be null or blank.");
        }
        String sql =
            "SELECT COALESCE(SUM(source_record_count), 0) AS total_records "
                + "FROM DATA_SUBMISSIONS WHERE reporting_period = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, reportingPeriod.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong("total_records");
                }
                return 0L;
            }
        } catch (SQLException ex) {
            throw translateSqlException(
                "Failed to sum source_record_count for reporting_period=" + reportingPeriod,
                ex
            );
        }
    }

    private DataSubmission insertInternal(Connection conn, DataSubmission submission)
            throws SQLException {

        String sql =
            "INSERT INTO DATA_SUBMISSIONS "
                + "(feed_id, idempotency_key, file_checksum, submission_type, file_name, "
                + "source_file_name, source_record_count, reporting_period, submission_time, "
                + "status, created_by) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, COALESCE(?::timestamptz, CURRENT_TIMESTAMP), ?, ?) "
                + "RETURNING submission_id, submission_time";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, submission.getFeedId());
            ps.setString(2, submission.getIdempotencyKey().trim());
            ps.setString(3, submission.getFileChecksum().trim());
            ps.setString(4, submission.getSubmissionType().name());
            setNullableString(ps, 5, submission.getFileName());
            setNullableString(ps, 6, submission.getSourceFileName());
            setNullableLong(ps, 7, submission.getSourceRecordCount());
            ps.setString(8, submission.getReportingPeriod().trim());
            setNullableTimestamp(ps, 9, submission.getSubmissionTime());
            ps.setString(10, submission.getStatus().name());
            ps.setString(11, submission.getCreatedBy().trim());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    submission.setSubmissionId(rs.getLong("submission_id"));
                    submission.setSubmissionTime(toOffsetDateTime(rs.getTimestamp("submission_time")));
                }
            }
        }
        return submission;
    }

    private void validateForCreate(DataSubmission s) {
        if (s == null) {
            throw new ValidationException("DataSubmission must not be null.");
        }
        if (s.getFeedId() == null || s.getFeedId() <= 0) {
            throw new ValidationException("feedId is mandatory and must be positive.");
        }
        if (isBlank(s.getIdempotencyKey()) || s.getIdempotencyKey().trim().length() > 120) {
            throw new ValidationException("idempotencyKey is mandatory and must be <= 120 characters.");
        }
        if (isBlank(s.getFileChecksum()) || s.getFileChecksum().trim().length() > 128) {
            throw new ValidationException(
                "fileChecksum is mandatory, non-empty after trim, and <= 128 characters."
            );
        }
        if (s.getSubmissionType() == null) {
            throw new ValidationException("submissionType is mandatory.");
        }
        validateOptionalLength(s.getFileName(), 255, "fileName");
        validateOptionalLength(s.getSourceFileName(), 255, "sourceFileName");
        if (s.getSourceRecordCount() != null && s.getSourceRecordCount() < 0) {
            throw new ValidationException("sourceRecordCount must be >= 0 when provided.");
        }
        if (isBlank(s.getReportingPeriod()) || s.getReportingPeriod().trim().length() > 30) {
            throw new ValidationException("reportingPeriod is mandatory and must be <= 30 characters.");
        }
        if (s.getStatus() == null) {
            throw new ValidationException("status is mandatory for DATA_SUBMISSIONS (no DB default).");
        }
        if (isBlank(s.getCreatedBy()) || s.getCreatedBy().trim().length() > 200) {
            throw new ValidationException("createdBy is mandatory and must be <= 200 characters.");
        }
    }

    private void validateOptionalLength(String val, int maxLen, String fieldName) {
        if (val != null && val.length() > maxLen) {
            throw new ValidationException(fieldName + " must be <= " + maxLen + " characters.");
        }
    }

    private DataSubmission mapRow(ResultSet rs) throws SQLException {
        DataSubmission entity = new DataSubmission();
        entity.setSubmissionId(rs.getLong("submission_id"));
        entity.setFeedId(rs.getLong("feed_id"));
        entity.setIdempotencyKey(rs.getString("idempotency_key"));
        entity.setFileChecksum(rs.getString("file_checksum"));
        entity.setSubmissionType(
            DataSubmission.SubmissionType.fromValue(rs.getString("submission_type"))
        );
        entity.setFileName(rs.getString("file_name"));
        entity.setSourceFileName(rs.getString("source_file_name"));
        long count = rs.getLong("source_record_count");
        entity.setSourceRecordCount(rs.wasNull() ? null : count);
        entity.setReportingPeriod(rs.getString("reporting_period"));
        entity.setSubmissionTime(toOffsetDateTime(rs.getTimestamp("submission_time")));
        entity.setStatus(DataSubmission.Status.fromValue(rs.getString("status")));
        entity.setCreatedBy(rs.getString("created_by"));
        return entity;
    }

    private void setNullableLong(PreparedStatement ps, int index, Long value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.BIGINT);
        } else {
            ps.setLong(index, value);
        }
    }

    private void setNullableString(PreparedStatement ps, int index, String value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.VARCHAR);
        } else {
            ps.setString(index, value);
        }
    }

    private void setNullableTimestamp(PreparedStatement ps, int index, OffsetDateTime value)
            throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.TIMESTAMP_WITH_TIMEZONE);
        } else {
            ps.setTimestamp(index, Timestamp.from(value.toInstant()));
        }
    }

    private OffsetDateTime toOffsetDateTime(Timestamp ts) {
        return ts == null ? null : OffsetDateTime.ofInstant(ts.toInstant(), ZoneOffset.UTC);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private RuntimeException translateSqlException(String message, SQLException ex) {
        String state = ex.getSQLState();
        if ("23505".equals(state)) {
            return new DuplicateRecordException(
                message + " Duplicate (feed_id, idempotency_key).",
                state,
                ex
            );
        }
        if ("23503".equals(state)) {
            return new ValidationException(message + " Referenced feed_id does not exist in DATA_FEEDS.", ex);
        }
        if ("23514".equals(state) || "23502".equals(state)) {
            return new ValidationException(message + " Constraint violation: " + ex.getMessage(), ex);
        }
        return new DataAccessException(message, state, ex);
    }
}
