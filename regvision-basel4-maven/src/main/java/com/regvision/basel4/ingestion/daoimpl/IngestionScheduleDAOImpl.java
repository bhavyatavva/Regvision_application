package com.regvision.basel4.ingestion.daoimpl;

import com.regvision.basel4.ingestion.dao.IngestionScheduleDAO;
import com.regvision.basel4.ingestion.entity.IngestionSchedule;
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

public class IngestionScheduleDAOImpl implements IngestionScheduleDAO {

    private static final String BASE_SELECT =
        "SELECT schedule_id, feed_id, schedule_run_id, schedule_expression, time_zone, "
            + "next_expected_at, last_run_at, status, created_by, created_at, updated_by, updated_at "
            + "FROM INGESTION_SCHEDULES";

    @Override
    public IngestionSchedule create(IngestionSchedule schedule) {
        validateForPersist(schedule, true);

        String effectiveTz = isBlank(schedule.getTimeZone()) ? "UTC" : schedule.getTimeZone().trim();
        IngestionSchedule.ScheduleStatus effectiveStatus =
            schedule.getStatus() != null
                ? schedule.getStatus()
                : IngestionSchedule.ScheduleStatus.ACTIVE;

        String sql =
            "INSERT INTO INGESTION_SCHEDULES "
                + "(feed_id, schedule_run_id, schedule_expression, time_zone, "
                + "next_expected_at, last_run_at, status, created_by, updated_by, updated_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
                + "RETURNING schedule_id, created_at";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, schedule.getFeedId());
            setNullableLong(ps, 2, schedule.getScheduleRunId());
            ps.setString(3, schedule.getScheduleExpression().trim());
            ps.setString(4, effectiveTz);
            setNullableTimestamp(ps, 5, schedule.getNextExpectedAt());
            setNullableTimestamp(ps, 6, schedule.getLastRunAt());
            ps.setString(7, effectiveStatus.name());
            ps.setString(8, schedule.getCreatedBy().trim());
            setNullableLong(ps, 9, schedule.getUpdatedBy());
            setNullableTimestamp(ps, 10, schedule.getUpdatedAt());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    schedule.setScheduleId(rs.getLong("schedule_id"));
                    schedule.setCreatedAt(toOffsetDateTime(rs.getTimestamp("created_at")));
                    schedule.setTimeZone(effectiveTz);
                    schedule.setStatus(effectiveStatus);
                }
            }
            return schedule;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to create INGESTION_SCHEDULES record.", ex);
        }
    }

    @Override
    public Optional<IngestionSchedule> findById(long scheduleId) {
        String sql = BASE_SELECT + " WHERE schedule_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, scheduleId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to find INGESTION_SCHEDULES id=" + scheduleId, ex);
        }
    }

    @Override
    public Optional<IngestionSchedule> findByFeedAndExpression(long feedId, String scheduleExpression) {
        if (isBlank(scheduleExpression)) {
            return Optional.empty();
        }
        String sql = BASE_SELECT + " WHERE feed_id = ? AND schedule_expression = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, feedId);
            ps.setString(2, scheduleExpression.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw translateSqlException(
                "Failed to find INGESTION_SCHEDULES for feed_id=" + feedId,
                ex
            );
        }
    }

    @Override
    public List<IngestionSchedule> findAll() {
        String sql = BASE_SELECT + " ORDER BY schedule_id ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<IngestionSchedule> results = new ArrayList<>();
            while (rs.next()) {
                results.add(mapRow(rs));
            }
            return results;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to list all INGESTION_SCHEDULES.", ex);
        }
    }

    @Override
    public List<IngestionSchedule> findByFeedId(long feedId) {
        String sql = BASE_SELECT + " WHERE feed_id = ? ORDER BY schedule_id ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, feedId);
            try (ResultSet rs = ps.executeQuery()) {
                List<IngestionSchedule> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to list INGESTION_SCHEDULES for feed_id=" + feedId, ex);
        }
    }

    @Override
    public List<IngestionSchedule> findByStatus(IngestionSchedule.ScheduleStatus status) {
        if (status == null) {
            throw new ValidationException("status must not be null.");
        }
        String sql = BASE_SELECT + " WHERE status = ? ORDER BY next_expected_at ASC NULLS LAST, schedule_id ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            try (ResultSet rs = ps.executeQuery()) {
                List<IngestionSchedule> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to find INGESTION_SCHEDULES by status=" + status, ex);
        }
    }

    @Override
    public List<IngestionSchedule> findDueSchedules(OffsetDateTime asOf) {
        OffsetDateTime effectiveCutoff = asOf != null ? asOf : OffsetDateTime.now(ZoneOffset.UTC);
        String sql =
            BASE_SELECT
                + " WHERE status = 'ACTIVE' AND next_expected_at IS NOT NULL AND next_expected_at <= ? "
                + "ORDER BY next_expected_at ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.from(effectiveCutoff.toInstant()));
            try (ResultSet rs = ps.executeQuery()) {
                List<IngestionSchedule> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to query due INGESTION_SCHEDULES.", ex);
        }
    }

    @Override
    public boolean update(IngestionSchedule schedule) {
        if (schedule == null || schedule.getScheduleId() == null) {
            throw new ValidationException("scheduleId must not be null for update.");
        }
        validateForPersist(schedule, false);

        String effectiveTz = isBlank(schedule.getTimeZone()) ? "UTC" : schedule.getTimeZone().trim();
        IngestionSchedule.ScheduleStatus effectiveStatus =
            schedule.getStatus() != null
                ? schedule.getStatus()
                : IngestionSchedule.ScheduleStatus.ACTIVE;

        String sql =
            "UPDATE INGESTION_SCHEDULES "
                + "SET feed_id = ?, schedule_run_id = ?, schedule_expression = ?, time_zone = ?, "
                + "next_expected_at = ?, last_run_at = ?, status = ?, updated_by = ?, "
                + "updated_at = COALESCE(?::timestamptz, CURRENT_TIMESTAMP) "
                + "WHERE schedule_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, schedule.getFeedId());
            setNullableLong(ps, 2, schedule.getScheduleRunId());
            ps.setString(3, schedule.getScheduleExpression().trim());
            ps.setString(4, effectiveTz);
            setNullableTimestamp(ps, 5, schedule.getNextExpectedAt());
            setNullableTimestamp(ps, 6, schedule.getLastRunAt());
            ps.setString(7, effectiveStatus.name());
            setNullableLong(ps, 8, schedule.getUpdatedBy());
            setNullableTimestamp(ps, 9, schedule.getUpdatedAt());
            ps.setLong(10, schedule.getScheduleId());
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw translateSqlException(
                "Failed to update INGESTION_SCHEDULES id=" + schedule.getScheduleId(),
                ex
            );
        }
    }

    @Override
    public boolean updateStatus(
            long scheduleId,
            IngestionSchedule.ScheduleStatus status,
            Long updatedBy) {
        if (status == null) {
            throw new ValidationException("status must not be null.");
        }
        String sql =
            "UPDATE INGESTION_SCHEDULES "
                + "SET status = ?, updated_by = ?, updated_at = CURRENT_TIMESTAMP "
                + "WHERE schedule_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            setNullableLong(ps, 2, updatedBy);
            ps.setLong(3, scheduleId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw translateSqlException(
                "Failed to update status for INGESTION_SCHEDULES id=" + scheduleId,
                ex
            );
        }
    }

    @Override
    public boolean updateExecutionPointer(
            long scheduleId,
            Long scheduleRunId,
            OffsetDateTime lastRunAt,
            OffsetDateTime nextExpectedAt,
            Long updatedBy) {
        String sql =
            "UPDATE INGESTION_SCHEDULES "
                + "SET schedule_run_id = ?, last_run_at = ?, next_expected_at = ?, "
                + "updated_by = ?, updated_at = CURRENT_TIMESTAMP "
                + "WHERE schedule_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            setNullableLong(ps, 1, scheduleRunId);
            setNullableTimestamp(ps, 2, lastRunAt);
            setNullableTimestamp(ps, 3, nextExpectedAt);
            setNullableLong(ps, 4, updatedBy);
            ps.setLong(5, scheduleId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw translateSqlException(
                "Failed to update execution pointer for INGESTION_SCHEDULES id=" + scheduleId,
                ex
            );
        }
    }

    @Override
    public boolean deleteById(long scheduleId) {
        String sql = "DELETE FROM INGESTION_SCHEDULES WHERE schedule_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, scheduleId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            if ("23503".equals(ex.getSQLState())) {
                throw new DataAccessException(
                    "Cannot delete INGESTION_SCHEDULES id=" + scheduleId
                        + " because INGESTION_SCHEDULE_RUNS records exist (ON DELETE RESTRICT).",
                    ex.getSQLState(),
                    ex
                );
            }
            throw translateSqlException("Failed to delete INGESTION_SCHEDULES id=" + scheduleId, ex);
        }
    }

    @Override
    public Map<String, Long> countByStatus() {
        String sql =
            "SELECT status, COUNT(*) AS total_count "
                + "FROM INGESTION_SCHEDULES GROUP BY status ORDER BY status";
        Map<String, Long> counts = new LinkedHashMap<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(rs.getString("status"), rs.getLong("total_count"));
            }
            return counts;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to count INGESTION_SCHEDULES by status.", ex);
        }
    }

    private void validateForPersist(IngestionSchedule s, boolean requireCreatedBy) {
        if (s == null) {
            throw new ValidationException("IngestionSchedule must not be null.");
        }
        if (s.getFeedId() == null || s.getFeedId() <= 0) {
            throw new ValidationException("feedId is mandatory and must be positive.");
        }
        if (isBlank(s.getScheduleExpression()) || s.getScheduleExpression().trim().length() > 120) {
            throw new ValidationException("scheduleExpression is mandatory and must be <= 120 characters.");
        }
        if (!isBlank(s.getTimeZone()) && s.getTimeZone().trim().length() > 100) {
            throw new ValidationException("timeZone must be <= 100 characters.");
        }
        if (requireCreatedBy && (isBlank(s.getCreatedBy()) || s.getCreatedBy().trim().length() > 200)) {
            throw new ValidationException("createdBy is mandatory and must be <= 200 characters.");
        }
    }

    private IngestionSchedule mapRow(ResultSet rs) throws SQLException {
        IngestionSchedule entity = new IngestionSchedule();
        entity.setScheduleId(rs.getLong("schedule_id"));
        entity.setFeedId(rs.getLong("feed_id"));
        long runId = rs.getLong("schedule_run_id");
        entity.setScheduleRunId(rs.wasNull() ? null : runId);
        entity.setScheduleExpression(rs.getString("schedule_expression"));
        entity.setTimeZone(rs.getString("time_zone"));
        entity.setNextExpectedAt(toOffsetDateTime(rs.getTimestamp("next_expected_at")));
        entity.setLastRunAt(toOffsetDateTime(rs.getTimestamp("last_run_at")));
        entity.setStatus(IngestionSchedule.ScheduleStatus.fromValue(rs.getString("status")));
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
                message + " Schedule already exists for (feed_id, schedule_expression).",
                state,
                ex
            );
        }
        if ("23503".equals(state)) {
            return new ValidationException(
                message + " Invalid foreign key reference (feed_id, schedule_run_id, or updated_by).",
                ex
            );
        }
        if ("23514".equals(state) || "23502".equals(state)) {
            return new ValidationException(message + " Constraint violation: " + ex.getMessage(), ex);
        }
        return new DataAccessException(message, state, ex);
    }
}
