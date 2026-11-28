package com.regvision.basel4.validation.daoimpl;

import com.regvision.basel4.validation.dao.DqValidationRunDAO;
import com.regvision.basel4.validation.entity.DqValidationRun;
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

public class DqValidationRunDAOImpl implements DqValidationRunDAO {

    private static final String BASE_SELECT =
        "SELECT validation_run_id, file_id, start_time, end_time, run_status, "
            + "records_processed, records_passed, records_failed, initiated_by, created_at "
            + "FROM DQ_VALIDATION_RUNS";

    @Override
    public DqValidationRun create(DqValidationRun run) {
        validateForCreate(run);

        long processed = run.getRecordsProcessed() != null ? run.getRecordsProcessed() : 0L;
        long passed = run.getRecordsPassed() != null ? run.getRecordsPassed() : 0L;
        long failed = run.getRecordsFailed() != null ? run.getRecordsFailed() : 0L;

        String sql =
            "INSERT INTO DQ_VALIDATION_RUNS "
                + "(file_id, start_time, end_time, run_status, records_processed, "
                + "records_passed, records_failed, initiated_by) "
                + "VALUES (?, COALESCE(?::timestamptz, CURRENT_TIMESTAMP), ?, ?, ?, ?, ?, ?) "
                + "RETURNING validation_run_id, start_time, created_at";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, run.getFileId());
            setNullableTimestamp(ps, 2, run.getStartTime());
            setNullableTimestamp(ps, 3, run.getEndTime());
            ps.setString(4, run.getRunStatus().name());
            ps.setLong(5, processed);
            ps.setLong(6, passed);
            ps.setLong(7, failed);
            ps.setLong(8, run.getInitiatedBy());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    run.setValidationRunId(rs.getLong("validation_run_id"));
                    run.setStartTime(toOffsetDateTime(rs.getTimestamp("start_time")));
                    run.setCreatedAt(toOffsetDateTime(rs.getTimestamp("created_at")));
                    run.setRecordsProcessed(processed);
                    run.setRecordsPassed(passed);
                    run.setRecordsFailed(failed);
                }
            }
            return run;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to create DQ_VALIDATION_RUNS record.", ex);
        }
    }

    @Override
    public Optional<DqValidationRun> findById(long validationRunId) {
        String sql = BASE_SELECT + " WHERE validation_run_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, validationRunId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to find DQ_VALIDATION_RUNS id=" + validationRunId, ex);
        }
    }

    @Override
    public List<DqValidationRun> findByFileId(long fileId) {
        String sql = BASE_SELECT + " WHERE file_id = ? ORDER BY start_time DESC, validation_run_id DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, fileId);
            try (ResultSet rs = ps.executeQuery()) {
                List<DqValidationRun> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to list DQ_VALIDATION_RUNS for file_id=" + fileId, ex);
        }
    }

    @Override
    public Optional<DqValidationRun> findLatestByFileId(long fileId) {
        String sql =
            BASE_SELECT + " WHERE file_id = ? ORDER BY start_time DESC, validation_run_id DESC LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, fileId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw translateSqlException(
                "Failed to fetch latest DQ_VALIDATION_RUNS for file_id=" + fileId,
                ex
            );
        }
    }

    @Override
    public List<DqValidationRun> findByRunStatus(DqValidationRun.RunStatus runStatus) {
        if (runStatus == null) {
            throw new ValidationException("runStatus must not be null.");
        }
        String sql = BASE_SELECT + " WHERE run_status = ? ORDER BY start_time DESC, validation_run_id DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, runStatus.name());
            try (ResultSet rs = ps.executeQuery()) {
                List<DqValidationRun> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to list DQ_VALIDATION_RUNS by run_status.", ex);
        }
    }

    @Override
    public List<DqValidationRun> findRecentRuns(int limit) {
        if (limit <= 0) {
            throw new ValidationException("limit must be > 0.");
        }
        String sql = BASE_SELECT + " ORDER BY created_at DESC, validation_run_id DESC LIMIT ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<DqValidationRun> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to list recent DQ_VALIDATION_RUNS.", ex);
        }
    }

    @Override
    public boolean completeRun(
            long validationRunId,
            DqValidationRun.RunStatus runStatus,
            OffsetDateTime endTime,
            long recordsProcessed,
            long recordsPassed,
            long recordsFailed) {

        validateStatusAndCounts(runStatus, recordsProcessed, recordsPassed, recordsFailed);

        String sql =
            "UPDATE DQ_VALIDATION_RUNS "
                + "SET run_status = ?, end_time = COALESCE(?::timestamptz, CURRENT_TIMESTAMP), "
                + "records_processed = ?, records_passed = ?, records_failed = ? "
                + "WHERE validation_run_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, runStatus.name());
            setNullableTimestamp(ps, 2, endTime);
            ps.setLong(3, recordsProcessed);
            ps.setLong(4, recordsPassed);
            ps.setLong(5, recordsFailed);
            ps.setLong(6, validationRunId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw translateSqlException(
                "Failed to complete DQ_VALIDATION_RUNS id=" + validationRunId,
                ex
            );
        }
    }

    @Override
    public boolean updateStatus(long validationRunId, DqValidationRun.RunStatus runStatus) {
        if (runStatus == null) {
            throw new ValidationException("runStatus must not be null.");
        }
        String sql = "UPDATE DQ_VALIDATION_RUNS SET run_status = ? WHERE validation_run_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, runStatus.name());
            ps.setLong(2, validationRunId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw translateSqlException(
                "Failed to update status for DQ_VALIDATION_RUNS id=" + validationRunId,
                ex
            );
        }
    }

    @Override
    public boolean deleteById(long validationRunId) {
        String sql = "DELETE FROM DQ_VALIDATION_RUNS WHERE validation_run_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, validationRunId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            if ("23503".equals(ex.getSQLState())) {
                throw new DataAccessException(
                    "Cannot delete DQ_VALIDATION_RUNS id=" + validationRunId
                        + " because revalidations, readiness, or risk input records exist (ON DELETE RESTRICT).",
                    ex.getSQLState(),
                    ex
                );
            }
            throw translateSqlException("Failed to delete DQ_VALIDATION_RUNS id=" + validationRunId, ex);
        }
    }

    @Override
    public Map<String, Long> countByRunStatus() {
        String sql =
            "SELECT run_status, COUNT(*) AS total_count "
                + "FROM DQ_VALIDATION_RUNS GROUP BY run_status ORDER BY run_status";
        Map<String, Long> counts = new LinkedHashMap<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(rs.getString("run_status"), rs.getLong("total_count"));
            }
            return counts;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to count DQ_VALIDATION_RUNS by status.", ex);
        }
    }

    private void validateForCreate(DqValidationRun r) {
        if (r == null) {
            throw new ValidationException("DqValidationRun must not be null.");
        }
        if (r.getFileId() == null || r.getFileId() <= 0) {
            throw new ValidationException("fileId is mandatory and must be positive.");
        }
        if (r.getInitiatedBy() == null || r.getInitiatedBy() <= 0) {
            throw new ValidationException("initiatedBy is mandatory and must be positive.");
        }
        if (r.getStartTime() != null && r.getEndTime() != null && r.getEndTime().isBefore(r.getStartTime())) {
            throw new ValidationException("endTime must be >= startTime (CK_DQ_RUN_DATES).");
        }
        long processed = r.getRecordsProcessed() != null ? r.getRecordsProcessed() : 0L;
        long passed = r.getRecordsPassed() != null ? r.getRecordsPassed() : 0L;
        long failed = r.getRecordsFailed() != null ? r.getRecordsFailed() : 0L;
        validateStatusAndCounts(r.getRunStatus(), processed, passed, failed);
    }

    private void validateStatusAndCounts(
            DqValidationRun.RunStatus status,
            long processed,
            long passed,
            long failed) {
        if (status == null) {
            throw new ValidationException("runStatus is mandatory.");
        }
        if (processed < 0 || passed < 0 || failed < 0) {
            throw new ValidationException("Record counts must all be >= 0.");
        }
        if ((status == DqValidationRun.RunStatus.COMPLETED || status == DqValidationRun.RunStatus.PASSED)
                && processed != passed + failed) {
            throw new ValidationException(
                "For COMPLETED/PASSED runs, recordsProcessed must equal recordsPassed + recordsFailed."
            );
        }
        if (status == DqValidationRun.RunStatus.PASSED && failed != 0) {
            throw new ValidationException("For PASSED runs, recordsFailed must be 0.");
        }
    }

    private DqValidationRun mapRow(ResultSet rs) throws SQLException {
        DqValidationRun entity = new DqValidationRun();
        entity.setValidationRunId(rs.getLong("validation_run_id"));
        entity.setFileId(rs.getLong("file_id"));
        entity.setStartTime(toOffsetDateTime(rs.getTimestamp("start_time")));
        entity.setEndTime(toOffsetDateTime(rs.getTimestamp("end_time")));
        entity.setRunStatus(DqValidationRun.RunStatus.fromValue(rs.getString("run_status")));
        entity.setRecordsProcessed(rs.getLong("records_processed"));
        entity.setRecordsPassed(rs.getLong("records_passed"));
        entity.setRecordsFailed(rs.getLong("records_failed"));
        entity.setInitiatedBy(rs.getLong("initiated_by"));
        entity.setCreatedAt(toOffsetDateTime(rs.getTimestamp("created_at")));
        return entity;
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

    private RuntimeException translateSqlException(String message, SQLException ex) {
        String state = ex.getSQLState();
        if ("23503".equals(state)) {
            return new ValidationException(
                message + " Invalid foreign key reference (file_id or initiated_by).",
                ex
            );
        }
        if ("23514".equals(state) || "23502".equals(state)) {
            return new ValidationException(message + " Constraint violation: " + ex.getMessage(), ex);
        }
        return new DataAccessException(message, state, ex);
    }
}
