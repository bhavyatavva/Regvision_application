package com.regvision.basel4.validation.daoimpl;

import com.regvision.basel4.validation.dao.DqRevalidationDAO;
import com.regvision.basel4.validation.entity.DqRevalidation;
import com.regvision.basel4.validation.entity.DqValidationIssue;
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
import java.util.List;
import java.util.Optional;

public class DqRevalidationDAOImpl implements DqRevalidationDAO {

    private static final String BASE_SELECT =
        "SELECT revalidation_id, issue_id, validation_run_id, attempt_no, revalidation_status, "
            + "validation_result, revalidated_by, revalidation_date "
            + "FROM DQ_REVALIDATIONS";

    @Override
    public DqRevalidation create(DqRevalidation revalidation) {
        validateForCreate(revalidation);
        try (Connection conn = DBConnection.getConnection()) {
            return insertInternal(conn, revalidation);
        } catch (SQLException ex) {
            throw translateSqlException("Failed to create DQ_REVALIDATIONS record.", ex);
        }
    }

    @Override
    public DqRevalidation recordRevalidationAndSyncLinks(
            DqRevalidation revalidation,
            Long resultId,
            DqValidationIssue.IssueStatus newIssueStatus) {

        validateForCreate(revalidation);

        Connection conn = null;
        boolean originalAutoCommit = true;
        try {
            conn = DBConnection.getConnection();
            originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);

            DqRevalidation inserted = insertInternal(conn, revalidation);

            if (resultId != null) {
                String updateResultSql =
                    "UPDATE DQ_VALIDATION_RESULTS SET revalidation_id = ? WHERE result_id = ?";
                try (PreparedStatement ps = conn.prepareStatement(updateResultSql)) {
                    ps.setLong(1, inserted.getRevalidationId());
                    ps.setLong(2, resultId);
                    ps.executeUpdate();
                }
            }

            if (newIssueStatus != null) {
                String updateIssueSql =
                    "UPDATE DQ_VALIDATION_ISSUES "
                        + "SET issue_status = ?, "
                        + "issue_closed_at = CASE WHEN ? IN ('RESOLVED', 'CLOSED', 'WAIVED') "
                        + "THEN COALESCE(issue_closed_at, CURRENT_TIMESTAMP) ELSE NULL END "
                        + "WHERE issue_id = ?";
                try (PreparedStatement ps = conn.prepareStatement(updateIssueSql)) {
                    ps.setString(1, newIssueStatus.name());
                    ps.setString(2, newIssueStatus.name());
                    ps.setLong(3, inserted.getIssueId());
                    ps.executeUpdate();
                }
            }

            conn.commit();
            return inserted;
        } catch (SQLException ex) {
            DBConnection.rollbackQuietly(conn);
            throw translateSqlException("Failed transactional recordRevalidationAndSyncLinks.", ex);
        } catch (RuntimeException ex) {
            DBConnection.rollbackQuietly(conn);
            throw ex;
        } finally {
            DBConnection.restoreAutoCommitQuietly(conn, originalAutoCommit);
            DBConnection.closeQuietly(conn);
        }
    }

    @Override
    public Optional<DqRevalidation> findById(long revalidationId) {
        String sql = BASE_SELECT + " WHERE revalidation_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, revalidationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to find DQ_REVALIDATIONS id=" + revalidationId, ex);
        }
    }

    @Override
    public Optional<DqRevalidation> findByIssueAndAttempt(long issueId, int attemptNo) {
        String sql = BASE_SELECT + " WHERE issue_id = ? AND attempt_no = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, issueId);
            ps.setInt(2, attemptNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw translateSqlException(
                "Failed to find DQ_REVALIDATIONS for issue_id=" + issueId + ", attempt_no=" + attemptNo,
                ex
            );
        }
    }

    @Override
    public List<DqRevalidation> findByIssueId(long issueId) {
        String sql = BASE_SELECT + " WHERE issue_id = ? ORDER BY attempt_no ASC";
        return queryBySingleLong(sql, issueId, "issue_id");
    }

    @Override
    public List<DqRevalidation> findByValidationRunId(long validationRunId) {
        String sql = BASE_SELECT + " WHERE validation_run_id = ? ORDER BY revalidation_id ASC";
        return queryBySingleLong(sql, validationRunId, "validation_run_id");
    }

    @Override
    public List<DqRevalidation> findAll(int limit) {
        String sql = BASE_SELECT + " ORDER BY revalidation_date DESC, revalidation_id DESC LIMIT ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit > 0 ? limit : 100);
            try (ResultSet rs = ps.executeQuery()) {
                List<DqRevalidation> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to list DQ_REVALIDATIONS.", ex);
        }
    }

    @Override
    public boolean updateResult(
            long revalidationId,
            DqRevalidation.RevalidationStatus revalidationStatus,
            DqRevalidation.ValidationResult validationResult) {
        if (revalidationStatus == null) {
            throw new ValidationException("revalidationStatus must not be null.");
        }
        String sql =
            "UPDATE DQ_REVALIDATIONS "
                + "SET revalidation_status = ?, validation_result = ?, "
                + "revalidation_date = CURRENT_TIMESTAMP "
                + "WHERE revalidation_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, revalidationStatus.name());
            if (validationResult == null) {
                ps.setNull(2, Types.VARCHAR);
            } else {
                ps.setString(2, validationResult.name());
            }
            ps.setLong(3, revalidationId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to update DQ_REVALIDATIONS id=" + revalidationId, ex);
        }
    }

    @Override
    public int findNextAttemptNumber(long issueId) {
        String sql = "SELECT COALESCE(MAX(attempt_no), 0) + 1 AS next_attempt FROM DQ_REVALIDATIONS WHERE issue_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, issueId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("next_attempt") : 1;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to determine next attempt_no for issue_id=" + issueId, ex);
        }
    }

    private DqRevalidation insertInternal(Connection conn, DqRevalidation r) throws SQLException {
        String sql =
            "INSERT INTO DQ_REVALIDATIONS "
                + "(issue_id, validation_run_id, attempt_no, revalidation_status, "
                + "validation_result, revalidated_by, revalidation_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, COALESCE(?::timestamptz, CURRENT_TIMESTAMP)) "
                + "RETURNING revalidation_id, revalidation_date";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, r.getIssueId());
            ps.setLong(2, r.getValidationRunId());
            ps.setInt(3, r.getAttemptNo());
            ps.setString(4, r.getRevalidationStatus().name());
            if (r.getValidationResult() == null) {
                ps.setNull(5, Types.VARCHAR);
            } else {
                ps.setString(5, r.getValidationResult().name());
            }
            ps.setLong(6, r.getRevalidatedBy());
            if (r.getRevalidationDate() == null) {
                ps.setNull(7, Types.TIMESTAMP_WITH_TIMEZONE);
            } else {
                ps.setTimestamp(7, Timestamp.from(r.getRevalidationDate().toInstant()));
            }

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    r.setRevalidationId(rs.getLong("revalidation_id"));
                    r.setRevalidationDate(toOffsetDateTime(rs.getTimestamp("revalidation_date")));
                }
            }
        }
        return r;
    }

    private List<DqRevalidation> queryBySingleLong(String sql, long id, String label) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                List<DqRevalidation> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to query DQ_REVALIDATIONS by " + label + "=" + id, ex);
        }
    }

    private void validateForCreate(DqRevalidation r) {
        if (r == null) {
            throw new ValidationException("DqRevalidation must not be null.");
        }
        if (r.getIssueId() == null || r.getIssueId() <= 0) {
            throw new ValidationException("issueId is mandatory and must be positive.");
        }
        if (r.getValidationRunId() == null || r.getValidationRunId() <= 0) {
            throw new ValidationException("validationRunId is mandatory and must be positive.");
        }
        if (r.getAttemptNo() == null || r.getAttemptNo() <= 0) {
            throw new ValidationException("attemptNo is mandatory and must be > 0.");
        }
        if (r.getRevalidationStatus() == null) {
            throw new ValidationException("revalidationStatus is mandatory.");
        }
        if (r.getRevalidatedBy() == null || r.getRevalidatedBy() <= 0) {
            throw new ValidationException("revalidatedBy is mandatory and must be positive.");
        }
    }

    private DqRevalidation mapRow(ResultSet rs) throws SQLException {
        DqRevalidation entity = new DqRevalidation();
        entity.setRevalidationId(rs.getLong("revalidation_id"));
        entity.setIssueId(rs.getLong("issue_id"));
        entity.setValidationRunId(rs.getLong("validation_run_id"));
        entity.setAttemptNo(rs.getInt("attempt_no"));
        entity.setRevalidationStatus(
            DqRevalidation.RevalidationStatus.fromValue(rs.getString("revalidation_status"))
        );
        entity.setValidationResult(
            DqRevalidation.ValidationResult.fromValue(rs.getString("validation_result"))
        );
        entity.setRevalidatedBy(rs.getLong("revalidated_by"));
        entity.setRevalidationDate(toOffsetDateTime(rs.getTimestamp("revalidation_date")));
        return entity;
    }

    private OffsetDateTime toOffsetDateTime(Timestamp ts) {
        return ts == null ? null : OffsetDateTime.ofInstant(ts.toInstant(), ZoneOffset.UTC);
    }

    private RuntimeException translateSqlException(String message, SQLException ex) {
        String state = ex.getSQLState();
        if ("23505".equals(state)) {
            return new DuplicateRecordException(
                message + " Duplicate (issue_id, attempt_no) in DQ_REVALIDATIONS.",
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
