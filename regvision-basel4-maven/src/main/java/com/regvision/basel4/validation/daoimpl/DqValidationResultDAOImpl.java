package com.regvision.basel4.validation.daoimpl;

import com.regvision.basel4.validation.dao.DqValidationResultDAO;
import com.regvision.basel4.validation.entity.DqValidationResult;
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

public class DqValidationResultDAOImpl implements DqValidationResultDAO {

    private static final String BASE_SELECT =
        "SELECT result_id, validation_run_id, rule_id, file_id, submission_id, failure_id, "
            + "issue_id, revalidation_id, result_status, affected_records, error_message, "
            + "record_key, field_name, before_value, after_value, corrected_by, corrected_at, "
            + "correction_notes, created_at "
            + "FROM DQ_VALIDATION_RESULTS";

    @Override
    public DqValidationResult create(DqValidationResult result) {
        validateForCreate(result);
        long affected = result.getAffectedRecords() != null ? result.getAffectedRecords() : 0L;

        String sql =
            "INSERT INTO DQ_VALIDATION_RESULTS "
                + "(validation_run_id, rule_id, file_id, submission_id, failure_id, issue_id, "
                + "revalidation_id, result_status, affected_records, error_message, record_key, "
                + "field_name, before_value, after_value, corrected_by, corrected_at, correction_notes) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
                + "RETURNING result_id, created_at";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, result.getValidationRunId());
            ps.setLong(2, result.getRuleId());
            ps.setLong(3, result.getFileId());
            ps.setLong(4, result.getSubmissionId());
            setNullableLong(ps, 5, result.getFailureId());
            setNullableLong(ps, 6, result.getIssueId());
            setNullableLong(ps, 7, result.getRevalidationId());
            ps.setString(8, result.getResultStatus().name());
            ps.setLong(9, affected);
            setNullableString(ps, 10, result.getErrorMessage());
            setNullableString(ps, 11, result.getRecordKey());
            setNullableString(ps, 12, result.getFieldName());
            setNullableString(ps, 13, result.getBeforeValue());
            setNullableString(ps, 14, result.getAfterValue());
            setNullableLong(ps, 15, result.getCorrectedBy());
            setNullableTimestamp(ps, 16, result.getCorrectedAt());
            setNullableString(ps, 17, result.getCorrectionNotes());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    result.setResultId(rs.getLong("result_id"));
                    result.setCreatedAt(toOffsetDateTime(rs.getTimestamp("created_at")));
                    result.setAffectedRecords(affected);
                }
            }
            return result;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to create DQ_VALIDATION_RESULTS record.", ex);
        }
    }

    @Override
    public Optional<DqValidationResult> findById(long resultId) {
        String sql = BASE_SELECT + " WHERE result_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, resultId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to find DQ_VALIDATION_RESULTS id=" + resultId, ex);
        }
    }

    @Override
    public Optional<DqValidationResult> findByRunAndRule(long validationRunId, long ruleId) {
        String sql = BASE_SELECT + " WHERE validation_run_id = ? AND rule_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, validationRunId);
            ps.setLong(2, ruleId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw translateSqlException(
                "Failed to find DQ_VALIDATION_RESULTS for validation_run_id=" + validationRunId,
                ex
            );
        }
    }

    @Override
    public List<DqValidationResult> findByValidationRunId(long validationRunId) {
        String sql = BASE_SELECT + " WHERE validation_run_id = ? ORDER BY result_id ASC";
        return queryBySingleLong(sql, validationRunId, "validation_run_id");
    }

    @Override
    public List<DqValidationResult> findByFileId(long fileId) {
        String sql = BASE_SELECT + " WHERE file_id = ? ORDER BY created_at DESC, result_id DESC";
        return queryBySingleLong(sql, fileId, "file_id");
    }

    @Override
    public List<DqValidationResult> findBySubmissionId(long submissionId) {
        String sql = BASE_SELECT + " WHERE submission_id = ? ORDER BY created_at DESC, result_id DESC";
        return queryBySingleLong(sql, submissionId, "submission_id");
    }

    @Override
    public List<DqValidationResult> findByResultStatus(
            long validationRunId,
            DqValidationResult.ResultStatus resultStatus) {
        if (resultStatus == null) {
            throw new ValidationException("resultStatus must not be null.");
        }
        String sql =
            BASE_SELECT + " WHERE validation_run_id = ? AND result_status = ? ORDER BY result_id ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, validationRunId);
            ps.setString(2, resultStatus.name());
            try (ResultSet rs = ps.executeQuery()) {
                List<DqValidationResult> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to list DQ_VALIDATION_RESULTS by status.", ex);
        }
    }

    @Override
    public boolean applyInlineCorrection(
            long resultId,
            String afterValue,
            long correctedBy,
            String correctionNotes) {
        if (afterValue == null) {
            throw new ValidationException("afterValue must not be null when recording correction.");
        }
        if (correctedBy <= 0) {
            throw new ValidationException("correctedBy must be positive.");
        }
        if (correctionNotes != null && correctionNotes.length() > 1000) {
            throw new ValidationException("correctionNotes must be <= 1000 characters.");
        }

        String sql =
            "UPDATE DQ_VALIDATION_RESULTS "
                + "SET after_value = ?, corrected_by = ?, corrected_at = CURRENT_TIMESTAMP, "
                + "correction_notes = ? "
                + "WHERE result_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, afterValue);
            ps.setLong(2, correctedBy);
            setNullableString(ps, 3, correctionNotes);
            ps.setLong(4, resultId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to apply correction to DQ_VALIDATION_RESULTS id=" + resultId, ex);
        }
    }

    @Override
    public boolean updateLinks(long resultId, Long failureId, Long issueId, Long revalidationId) {
        String sql =
            "UPDATE DQ_VALIDATION_RESULTS "
                + "SET failure_id = COALESCE(?, failure_id), "
                + "issue_id = COALESCE(?, issue_id), "
                + "revalidation_id = COALESCE(?, revalidation_id) "
                + "WHERE result_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            setNullableLong(ps, 1, failureId);
            setNullableLong(ps, 2, issueId);
            setNullableLong(ps, 3, revalidationId);
            ps.setLong(4, resultId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to update links on DQ_VALIDATION_RESULTS id=" + resultId, ex);
        }
    }

    @Override
    public boolean deleteById(long resultId) {
        String sql = "DELETE FROM DQ_VALIDATION_RESULTS WHERE result_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, resultId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to delete DQ_VALIDATION_RESULTS id=" + resultId, ex);
        }
    }

    @Override
    public Map<String, Long> countByStatusForRun(long validationRunId) {
        String sql =
            "SELECT result_status, COUNT(*) AS total_count "
                + "FROM DQ_VALIDATION_RESULTS WHERE validation_run_id = ? "
                + "GROUP BY result_status ORDER BY result_status";
        Map<String, Long> counts = new LinkedHashMap<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, validationRunId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    counts.put(rs.getString("result_status"), rs.getLong("total_count"));
                }
            }
            return counts;
        } catch (SQLException ex) {
            throw translateSqlException(
                "Failed to count DQ_VALIDATION_RESULTS by status for validation_run_id=" + validationRunId,
                ex
            );
        }
    }

    private List<DqValidationResult> queryBySingleLong(String sql, long id, String label) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                List<DqValidationResult> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to query DQ_VALIDATION_RESULTS by " + label + "=" + id, ex);
        }
    }

    private void validateForCreate(DqValidationResult r) {
        if (r == null) {
            throw new ValidationException("DqValidationResult must not be null.");
        }
        if (r.getValidationRunId() == null || r.getValidationRunId() <= 0) {
            throw new ValidationException("validationRunId is mandatory and must be positive.");
        }
        if (r.getRuleId() == null || r.getRuleId() <= 0) {
            throw new ValidationException("ruleId is mandatory and must be positive.");
        }
        if (r.getFileId() == null || r.getFileId() <= 0) {
            throw new ValidationException("fileId is mandatory and must be positive.");
        }
        if (r.getSubmissionId() == null || r.getSubmissionId() <= 0) {
            throw new ValidationException("submissionId is mandatory and must be positive.");
        }
        if (r.getResultStatus() == null) {
            throw new ValidationException("resultStatus is mandatory.");
        }
        if (r.getAffectedRecords() != null && r.getAffectedRecords() < 0) {
            throw new ValidationException("affectedRecords must be >= 0.");
        }
        if (r.getErrorMessage() != null && r.getErrorMessage().length() > 500) {
            throw new ValidationException("errorMessage must be <= 500 characters.");
        }
        if (r.getRecordKey() != null && r.getRecordKey().length() > 255) {
            throw new ValidationException("recordKey must be <= 255 characters.");
        }
        if (r.getFieldName() != null && r.getFieldName().length() > 150) {
            throw new ValidationException("fieldName must be <= 150 characters.");
        }
        if (r.getCorrectionNotes() != null && r.getCorrectionNotes().length() > 1000) {
            throw new ValidationException("correctionNotes must be <= 1000 characters.");
        }
        boolean allNullCorrection =
            r.getAfterValue() == null && r.getCorrectedBy() == null && r.getCorrectedAt() == null;
        boolean allPresentCorrection =
            r.getAfterValue() != null && r.getCorrectedBy() != null && r.getCorrectedAt() != null;
        if (!allNullCorrection && !allPresentCorrection) {
            throw new ValidationException(
                "afterValue, correctedBy, and correctedAt must either all be null or all be provided."
            );
        }
    }

    private DqValidationResult mapRow(ResultSet rs) throws SQLException {
        DqValidationResult entity = new DqValidationResult();
        entity.setResultId(rs.getLong("result_id"));
        entity.setValidationRunId(rs.getLong("validation_run_id"));
        entity.setRuleId(rs.getLong("rule_id"));
        entity.setFileId(rs.getLong("file_id"));
        entity.setSubmissionId(rs.getLong("submission_id"));
        entity.setFailureId(getNullableLong(rs, "failure_id"));
        entity.setIssueId(getNullableLong(rs, "issue_id"));
        entity.setRevalidationId(getNullableLong(rs, "revalidation_id"));
        entity.setResultStatus(DqValidationResult.ResultStatus.fromValue(rs.getString("result_status")));
        entity.setAffectedRecords(rs.getLong("affected_records"));
        entity.setErrorMessage(rs.getString("error_message"));
        entity.setRecordKey(rs.getString("record_key"));
        entity.setFieldName(rs.getString("field_name"));
        entity.setBeforeValue(rs.getString("before_value"));
        entity.setAfterValue(rs.getString("after_value"));
        entity.setCorrectedBy(getNullableLong(rs, "corrected_by"));
        entity.setCorrectedAt(toOffsetDateTime(rs.getTimestamp("corrected_at")));
        entity.setCorrectionNotes(rs.getString("correction_notes"));
        entity.setCreatedAt(toOffsetDateTime(rs.getTimestamp("created_at")));
        return entity;
    }

    private Long getNullableLong(ResultSet rs, String column) throws SQLException {
        long val = rs.getLong(column);
        return rs.wasNull() ? null : val;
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

    private RuntimeException translateSqlException(String message, SQLException ex) {
        String state = ex.getSQLState();
        if ("23505".equals(state)) {
            return new DuplicateRecordException(
                message + " Duplicate (validation_run_id, rule_id) result.",
                state,
                ex
            );
        }
        if ("23503".equals(state)) {
            return new ValidationException(message + " Invalid foreign key reference: " + ex.getMessage(), ex);
        }
        if ("23514".equals(state) || "23502".equals(state)) {
            return new ValidationException(message + " Constraint violation: " + ex.getMessage(), ex);
        }
        return new DataAccessException(message, state, ex);
    }
}
