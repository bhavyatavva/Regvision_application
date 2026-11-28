package com.regvision.basel4.validation.daoimpl;

import com.regvision.basel4.validation.dao.DqValidationFailureDAO;
import com.regvision.basel4.validation.entity.DqValidationFailure;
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

public class DqValidationFailureDAOImpl implements DqValidationFailureDAO {

    private static final String BASE_SELECT =
        "SELECT failure_id, result_id, validation_run_id, rule_id, file_id, submission_id, "
            + "failure_scope, field_name, record_key, error_code, error_message, detected_at "
            + "FROM DQ_VALIDATION_FAILURES";

    @Override
    public DqValidationFailure create(DqValidationFailure failure) {
        validateForCreate(failure);
        try (Connection conn = DBConnection.getConnection()) {
            return insertInternal(conn, failure);
        } catch (SQLException ex) {
            throw translateSqlException("Failed to create DQ_VALIDATION_FAILURES record.", ex);
        }
    }

    @Override
    public DqValidationFailure recordFailureAndLinkResult(DqValidationFailure failure) {
        validateForCreate(failure);

        Connection conn = null;
        boolean originalAutoCommit = true;
        try {
            conn = DBConnection.getConnection();
            originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);

            DqValidationFailure inserted = insertInternal(conn, failure);

            String updateResultSql =
                "UPDATE DQ_VALIDATION_RESULTS SET failure_id = ? WHERE result_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateResultSql)) {
                ps.setLong(1, inserted.getFailureId());
                ps.setLong(2, inserted.getResultId());
                ps.executeUpdate();
            }

            conn.commit();
            return inserted;
        } catch (SQLException ex) {
            DBConnection.rollbackQuietly(conn);
            throw translateSqlException("Failed transactional recordFailureAndLinkResult.", ex);
        } catch (RuntimeException ex) {
            DBConnection.rollbackQuietly(conn);
            throw ex;
        } finally {
            DBConnection.restoreAutoCommitQuietly(conn, originalAutoCommit);
            DBConnection.closeQuietly(conn);
        }
    }

    @Override
    public Optional<DqValidationFailure> findById(long failureId) {
        String sql = BASE_SELECT + " WHERE failure_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, failureId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to find DQ_VALIDATION_FAILURES id=" + failureId, ex);
        }
    }

    @Override
    public List<DqValidationFailure> findByResultId(long resultId) {
        String sql = BASE_SELECT + " WHERE result_id = ? ORDER BY failure_id ASC";
        return queryBySingleLong(sql, resultId, "result_id");
    }

    @Override
    public List<DqValidationFailure> findByValidationRunId(long validationRunId) {
        String sql = BASE_SELECT + " WHERE validation_run_id = ? ORDER BY detected_at DESC, failure_id DESC";
        return queryBySingleLong(sql, validationRunId, "validation_run_id");
    }

    @Override
    public List<DqValidationFailure> findByFileId(long fileId) {
        String sql = BASE_SELECT + " WHERE file_id = ? ORDER BY detected_at DESC, failure_id DESC";
        return queryBySingleLong(sql, fileId, "file_id");
    }

    @Override
    public List<DqValidationFailure> findByScope(
            long validationRunId,
            DqValidationFailure.FailureScope scope) {
        if (scope == null) {
            throw new ValidationException("scope must not be null.");
        }
        String sql =
            BASE_SELECT + " WHERE validation_run_id = ? AND failure_scope = ? ORDER BY failure_id ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, validationRunId);
            ps.setString(2, scope.name());
            try (ResultSet rs = ps.executeQuery()) {
                List<DqValidationFailure> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to filter DQ_VALIDATION_FAILURES by scope.", ex);
        }
    }

    @Override
    public boolean deleteById(long failureId) {
        String sql = "DELETE FROM DQ_VALIDATION_FAILURES WHERE failure_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, failureId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to delete DQ_VALIDATION_FAILURES id=" + failureId, ex);
        }
    }

    @Override
    public Map<String, Long> countByScopeForRun(long validationRunId) {
        String sql =
            "SELECT failure_scope, COUNT(*) AS total_count "
                + "FROM DQ_VALIDATION_FAILURES WHERE validation_run_id = ? "
                + "GROUP BY failure_scope ORDER BY failure_scope";
        Map<String, Long> counts = new LinkedHashMap<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, validationRunId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    counts.put(rs.getString("failure_scope"), rs.getLong("total_count"));
                }
            }
            return counts;
        } catch (SQLException ex) {
            throw translateSqlException(
                "Failed to count DQ_VALIDATION_FAILURES by scope for validation_run_id=" + validationRunId,
                ex
            );
        }
    }

    private DqValidationFailure insertInternal(Connection conn, DqValidationFailure f)
            throws SQLException {
        String sql =
            "INSERT INTO DQ_VALIDATION_FAILURES "
                + "(result_id, validation_run_id, rule_id, file_id, submission_id, failure_scope, "
                + "field_name, record_key, error_code, error_message, detected_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, COALESCE(?::timestamptz, CURRENT_TIMESTAMP)) "
                + "RETURNING failure_id, detected_at";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, f.getResultId());
            ps.setLong(2, f.getValidationRunId());
            ps.setLong(3, f.getRuleId());
            ps.setLong(4, f.getFileId());
            ps.setLong(5, f.getSubmissionId());
            ps.setString(6, f.getFailureScope().name());
            setNullableString(ps, 7, f.getFieldName());
            setNullableString(ps, 8, f.getRecordKey());
            ps.setString(9, f.getErrorCode().trim());
            ps.setString(10, f.getErrorMessage().trim());
            if (f.getDetectedAt() == null) {
                ps.setNull(11, Types.TIMESTAMP_WITH_TIMEZONE);
            } else {
                ps.setTimestamp(11, Timestamp.from(f.getDetectedAt().toInstant()));
            }

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    f.setFailureId(rs.getLong("failure_id"));
                    f.setDetectedAt(toOffsetDateTime(rs.getTimestamp("detected_at")));
                }
            }
        }
        return f;
    }

    private List<DqValidationFailure> queryBySingleLong(String sql, long id, String label) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                List<DqValidationFailure> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to query DQ_VALIDATION_FAILURES by " + label + "=" + id, ex);
        }
    }

    private void validateForCreate(DqValidationFailure f) {
        if (f == null) {
            throw new ValidationException("DqValidationFailure must not be null.");
        }
        if (f.getResultId() == null || f.getResultId() <= 0) {
            throw new ValidationException("resultId is mandatory and must be positive.");
        }
        if (f.getValidationRunId() == null || f.getValidationRunId() <= 0) {
            throw new ValidationException("validationRunId is mandatory and must be positive.");
        }
        if (f.getRuleId() == null || f.getRuleId() <= 0) {
            throw new ValidationException("ruleId is mandatory and must be positive.");
        }
        if (f.getFileId() == null || f.getFileId() <= 0) {
            throw new ValidationException("fileId is mandatory and must be positive.");
        }
        if (f.getSubmissionId() == null || f.getSubmissionId() <= 0) {
            throw new ValidationException("submissionId is mandatory and must be positive.");
        }
        if (f.getFailureScope() == null) {
            throw new ValidationException("failureScope is mandatory.");
        }
        if (f.getFailureScope() == DqValidationFailure.FailureScope.RECORD && isBlank(f.getRecordKey())) {
            throw new ValidationException("recordKey is mandatory when failureScope is RECORD.");
        }
        if (f.getFailureScope() == DqValidationFailure.FailureScope.FIELD
                && (isBlank(f.getRecordKey()) || isBlank(f.getFieldName()))) {
            throw new ValidationException("recordKey and fieldName are mandatory when failureScope is FIELD.");
        }
        if (f.getFieldName() != null && f.getFieldName().length() > 150) {
            throw new ValidationException("fieldName must be <= 150 characters.");
        }
        if (f.getRecordKey() != null && f.getRecordKey().length() > 255) {
            throw new ValidationException("recordKey must be <= 255 characters.");
        }
        if (isBlank(f.getErrorCode()) || f.getErrorCode().trim().length() > 100) {
            throw new ValidationException("errorCode is mandatory and must be <= 100 characters.");
        }
        if (isBlank(f.getErrorMessage()) || f.getErrorMessage().trim().length() > 500) {
            throw new ValidationException("errorMessage is mandatory and must be <= 500 characters.");
        }
    }

    private DqValidationFailure mapRow(ResultSet rs) throws SQLException {
        DqValidationFailure entity = new DqValidationFailure();
        entity.setFailureId(rs.getLong("failure_id"));
        entity.setResultId(rs.getLong("result_id"));
        entity.setValidationRunId(rs.getLong("validation_run_id"));
        entity.setRuleId(rs.getLong("rule_id"));
        entity.setFileId(rs.getLong("file_id"));
        entity.setSubmissionId(rs.getLong("submission_id"));
        entity.setFailureScope(
            DqValidationFailure.FailureScope.fromValue(rs.getString("failure_scope"))
        );
        entity.setFieldName(rs.getString("field_name"));
        entity.setRecordKey(rs.getString("record_key"));
        entity.setErrorCode(rs.getString("error_code"));
        entity.setErrorMessage(rs.getString("error_message"));
        entity.setDetectedAt(toOffsetDateTime(rs.getTimestamp("detected_at")));
        return entity;
    }

    private void setNullableString(PreparedStatement ps, int index, String value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.VARCHAR);
        } else {
            ps.setString(index, value);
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
            return new ValidationException(message + " Invalid foreign key reference: " + ex.getMessage(), ex);
        }
        if ("23514".equals(state) || "23502".equals(state)) {
            return new ValidationException(message + " Constraint violation: " + ex.getMessage(), ex);
        }
        return new DataAccessException(message, state, ex);
    }
}
