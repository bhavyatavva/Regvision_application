package com.regvision.basel4.ingestion.daoimpl;

import com.regvision.basel4.ingestion.dao.IngestionScheduleRunDAO;
import com.regvision.basel4.ingestion.entity.IngestionScheduleRun;
import com.regvision.basel4.common.exception.DataAccessException;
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

public class IngestionScheduleRunDAOImpl implements IngestionScheduleRunDAO {

    private static final String BASE_SELECT =
        "SELECT schedule_run_id, schedule_id, feed_id, submission_id, expected_at, started_at, "
            + "completed_at, run_status, error_message, created_by, created_at, updated_by, updated_at "
            + "FROM INGESTION_SCHEDULE_RUNS";

    @Override
    public IngestionScheduleRun create(IngestionScheduleRun scheduleRun) {
        validateForCreate(scheduleRun);
        try (Connection conn = DBConnection.getConnection()) {
            return insertInternal(conn, scheduleRun);
        } catch (SQLException ex) {
            throw translateSqlException("Failed to create INGESTION_SCHEDULE_RUNS record.", ex);
        }
    }

    @Override
    public IngestionScheduleRun startScheduleRun(
            IngestionScheduleRun scheduleRun,
            OffsetDateTime nextExpectedAt,
            Long updatedBy) {

        validateForCreate(scheduleRun);

        Connection conn = null;
        boolean originalAutoCommit = true;
        try {
            conn = DBConnection.getConnection();
            originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);

            IngestionScheduleRun inserted = insertInternal(conn, scheduleRun);
            OffsetDateTime lastRunTimestamp =
                inserted.getStartedAt() != null ? inserted.getStartedAt() : inserted.getExpectedAt();

            String updateScheduleSql =
                "UPDATE INGESTION_SCHEDULES "
                    + "SET schedule_run_id = ?, last_run_at = ?, next_expected_at = ?, "
                    + "updated_by = ?, updated_at = CURRENT_TIMESTAMP "
                    + "WHERE schedule_id = ?";

            try (PreparedStatement ps = conn.prepareStatement(updateScheduleSql)) {
                ps.setLong(1, inserted.getScheduleRunId());
                setNullableTimestamp(ps, 2, lastRunTimestamp);
                setNullableTimestamp(ps, 3, nextExpectedAt);
                setNullableLong(ps, 4, updatedBy);
                ps.setLong(5, inserted.getScheduleId());

                int rows = ps.executeUpdate();
                if (rows == 0) {
                    throw new ValidationException(
                        "Target INGESTION_SCHEDULES not found for schedule_id=" + inserted.getScheduleId()
                    );
                }
            }

            conn.commit();
            return inserted;
        } catch (SQLException ex) {
            DBConnection.rollbackQuietly(conn);
            throw translateSqlException("Failed transactional startScheduleRun.", ex);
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
    public Optional<IngestionScheduleRun> findById(long scheduleRunId) {
        String sql = BASE_SELECT + " WHERE schedule_run_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, scheduleRunId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw translateSqlException(
                "Failed to find INGESTION_SCHEDULE_RUNS id=" + scheduleRunId,
                ex
            );
        }
    }

    @Override
    public List<IngestionScheduleRun> findByScheduleId(long scheduleId) {
        String sql = BASE_SELECT + " WHERE schedule_id = ? ORDER BY expected_at DESC, schedule_run_id DESC";
        return queryBySingleLong(sql, scheduleId, "schedule_id");
    }

    @Override
    public List<IngestionScheduleRun> findByFeedId(long feedId) {
        String sql = BASE_SELECT + " WHERE feed_id = ? ORDER BY expected_at DESC, schedule_run_id DESC";
        return queryBySingleLong(sql, feedId, "feed_id");
    }

    @Override
    public List<IngestionScheduleRun> findBySubmissionId(long submissionId) {
        String sql = BASE_SELECT + " WHERE submission_id = ? ORDER BY schedule_run_id DESC";
        return queryBySingleLong(sql, submissionId, "submission_id");
    }

    @Override
    public List<IngestionScheduleRun> findByRunStatus(IngestionScheduleRun.RunStatus runStatus) {
        if (runStatus == null) {
            throw new ValidationException("runStatus must not be null.");
        }
        String sql = BASE_SELECT + " WHERE run_status = ? ORDER BY expected_at DESC, schedule_run_id DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, runStatus.name());
            try (ResultSet rs = ps.executeQuery()) {
                List<IngestionScheduleRun> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException(
                "Failed to query INGESTION_SCHEDULE_RUNS by run_status=" + runStatus,
                ex
            );
        }
    }

    @Override
    public List<IngestionScheduleRun> findRecentRuns(int limit) {
        if (limit <= 0) {
            throw new ValidationException("limit must be greater than 0.");
        }
        String sql = BASE_SELECT + " ORDER BY created_at DESC, schedule_run_id DESC LIMIT ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<IngestionScheduleRun> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to fetch recent INGESTION_SCHEDULE_RUNS.", ex);
        }
    }

    @Override
    public boolean updateStatusAndCompletion(
            long scheduleRunId,
            IngestionScheduleRun.RunStatus runStatus,
            OffsetDateTime startedAt,
            OffsetDateTime completedAt,
            String errorMessage,
            Long submissionId,
            Long updatedBy) {

        if (runStatus == null) {
            throw new ValidationException("runStatus must not be null.");
        }
        validateDates(startedAt, completedAt);
        if (errorMessage != null && errorMessage.length() > 1000) {
            throw new ValidationException("errorMessage must be <= 1000 characters.");
        }

        String sql =
            "UPDATE INGESTION_SCHEDULE_RUNS "
                + "SET run_status = ?, started_at = COALESCE(?::timestamptz, started_at), "
                + "completed_at = ?, error_message = ?, "
                + "submission_id = COALESCE(?, submission_id), "
                + "updated_by = ?, updated_at = CURRENT_TIMESTAMP "
                + "WHERE schedule_run_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, runStatus.name());
            setNullableTimestamp(ps, 2, startedAt);
            setNullableTimestamp(ps, 3, completedAt);
            setNullableString(ps, 4, errorMessage);
            setNullableLong(ps, 5, submissionId);
            setNullableLong(ps, 6, updatedBy);
            ps.setLong(7, scheduleRunId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw translateSqlException(
                "Failed to update INGESTION_SCHEDULE_RUNS id=" + scheduleRunId,
                ex
            );
        }
    }

    @Override
    public boolean linkSubmission(long scheduleRunId, long submissionId, Long updatedBy) {
        String sql =
            "UPDATE INGESTION_SCHEDULE_RUNS "
                + "SET submission_id = ?, updated_by = ?, updated_at = CURRENT_TIMESTAMP "
                + "WHERE schedule_run_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, submissionId);
            setNullableLong(ps, 2, updatedBy);
            ps.setLong(3, scheduleRunId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw translateSqlException(
                "Failed to link submission_id=" + submissionId + " to schedule_run_id=" + scheduleRunId,
                ex
            );
        }
    }

    @Override
    public Map<String, Long> countRunsByStatus() {
        String sql =
            "SELECT run_status, COUNT(*) AS total_count "
                + "FROM INGESTION_SCHEDULE_RUNS GROUP BY run_status ORDER BY run_status";
        Map<String, Long> counts = new LinkedHashMap<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(rs.getString("run_status"), rs.getLong("total_count"));
            }
            return counts;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to count INGESTION_SCHEDULE_RUNS by status.", ex);
        }
    }

    @Override
    public Map<String, Long> countRunsByStatusForFeed(long feedId) {
        String sql =
            "SELECT run_status, COUNT(*) AS total_count "
                + "FROM INGESTION_SCHEDULE_RUNS WHERE feed_id = ? "
                + "GROUP BY run_status ORDER BY run_status";
        Map<String, Long> counts = new LinkedHashMap<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, feedId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    counts.put(rs.getString("run_status"), rs.getLong("total_count"));
                }
            }
            return counts;
        } catch (SQLException ex) {
            throw translateSqlException(
                "Failed to count INGESTION_SCHEDULE_RUNS by status for feed_id=" + feedId,
                ex
            );
        }
    }

    private IngestionScheduleRun insertInternal(Connection conn, IngestionScheduleRun run)
            throws SQLException {

        IngestionScheduleRun.RunStatus effectiveStatus =
            run.getRunStatus() != null ? run.getRunStatus() : IngestionScheduleRun.RunStatus.PENDING;

        String sql =
            "INSERT INTO INGESTION_SCHEDULE_RUNS "
                + "(schedule_id, feed_id, submission_id, expected_at, started_at, completed_at, "
                + "run_status, error_message, created_by, updated_by, updated_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
                + "RETURNING schedule_run_id, created_at";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, run.getScheduleId());
            ps.setLong(2, run.getFeedId());
            setNullableLong(ps, 3, run.getSubmissionId());
            ps.setTimestamp(4, Timestamp.from(run.getExpectedAt().toInstant()));
            setNullableTimestamp(ps, 5, run.getStartedAt());
            setNullableTimestamp(ps, 6, run.getCompletedAt());
            ps.setString(7, effectiveStatus.name());
            setNullableString(ps, 8, run.getErrorMessage());
            ps.setString(9, run.getCreatedBy().trim());
            setNullableLong(ps, 10, run.getUpdatedBy());
            setNullableTimestamp(ps, 11, run.getUpdatedAt());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    run.setScheduleRunId(rs.getLong("schedule_run_id"));
                    run.setCreatedAt(toOffsetDateTime(rs.getTimestamp("created_at")));
                    run.setRunStatus(effectiveStatus);
                }
            }
        }
        return run;
    }

    private List<IngestionScheduleRun> queryBySingleLong(String sql, long id, String paramLabel) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                List<IngestionScheduleRun> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException(
                "Failed to query INGESTION_SCHEDULE_RUNS by " + paramLabel + "=" + id,
                ex
            );
        }
    }

    private void validateForCreate(IngestionScheduleRun r) {
        if (r == null) {
            throw new ValidationException("IngestionScheduleRun must not be null.");
        }
        if (r.getScheduleId() == null || r.getScheduleId() <= 0) {
            throw new ValidationException("scheduleId is mandatory and must be positive.");
        }
        if (r.getFeedId() == null || r.getFeedId() <= 0) {
            throw new ValidationException("feedId is mandatory and must be positive.");
        }
        if (r.getExpectedAt() == null) {
            throw new ValidationException("expectedAt is mandatory.");
        }
        validateDates(r.getStartedAt(), r.getCompletedAt());
        if (r.getErrorMessage() != null && r.getErrorMessage().length() > 1000) {
            throw new ValidationException("errorMessage must be <= 1000 characters.");
        }
        if (isBlank(r.getCreatedBy()) || r.getCreatedBy().trim().length() > 200) {
            throw new ValidationException("createdBy is mandatory and must be <= 200 characters.");
        }
    }

    private void validateDates(OffsetDateTime startedAt, OffsetDateTime completedAt) {
        if (startedAt != null && completedAt != null && completedAt.isBefore(startedAt)) {
            throw new ValidationException(
                "completedAt must be greater than or equal to startedAt (CK_INGESTION_RUN_DATES)."
            );
        }
    }

    private IngestionScheduleRun mapRow(ResultSet rs) throws SQLException {
        IngestionScheduleRun entity = new IngestionScheduleRun();
        entity.setScheduleRunId(rs.getLong("schedule_run_id"));
        entity.setScheduleId(rs.getLong("schedule_id"));
        entity.setFeedId(rs.getLong("feed_id"));
        long subId = rs.getLong("submission_id");
        entity.setSubmissionId(rs.wasNull() ? null : subId);
        entity.setExpectedAt(toOffsetDateTime(rs.getTimestamp("expected_at")));
        entity.setStartedAt(toOffsetDateTime(rs.getTimestamp("started_at")));
        entity.setCompletedAt(toOffsetDateTime(rs.getTimestamp("completed_at")));
        entity.setRunStatus(IngestionScheduleRun.RunStatus.fromValue(rs.getString("run_status")));
        entity.setErrorMessage(rs.getString("error_message"));
        entity.setCreatedBy(rs.getString("created_by"));
        entity.setCreatedAt(toOffsetDateTime(rs.getTimestamp("created_at")));
        long updatedBy = rs.getLong("updated_by");
        entity.setUpdatedBy(rs.wasNull() ? null : updatedBy);
        entity.setUpdatedAt(toOffsetDateTime(rs.getTimestamp("updated_at")));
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
        if ("23503".equals(state)) {
            return new ValidationException(
                message + " Invalid foreign key reference (schedule_id, feed_id, submission_id, or updated_by).",
                ex
            );
        }
        if ("23514".equals(state) || "23502".equals(state)) {
            return new ValidationException(message + " Constraint violation: " + ex.getMessage(), ex);
        }
        return new DataAccessException(message, state, ex);
    }
}
