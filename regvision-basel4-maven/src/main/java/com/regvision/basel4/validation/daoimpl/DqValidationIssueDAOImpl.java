package com.regvision.basel4.validation.daoimpl;

import com.regvision.basel4.validation.dao.DqValidationIssueDAO;
import com.regvision.basel4.validation.entity.DqValidationIssue;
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

public class DqValidationIssueDAOImpl implements DqValidationIssueDAO {

    private static final String BASE_SELECT =
        "SELECT issue_id, result_id, failure_id, file_id, submission_id, issue_category, "
            + "issue_description, issue_status, issue_priority, issue_created_at, issue_closed_at "
            + "FROM DQ_VALIDATION_ISSUES";

    @Override
    public DqValidationIssue create(DqValidationIssue issue) {
        validateForCreate(issue);
        try (Connection conn = DBConnection.getConnection()) {
            return insertInternal(conn, issue);
        } catch (SQLException ex) {
            throw translateSqlException("Failed to create DQ_VALIDATION_ISSUES record.", ex);
        }
    }

    @Override
    public DqValidationIssue createIssueAndLinkResult(DqValidationIssue issue) {
        validateForCreate(issue);

        Connection conn = null;
        boolean originalAutoCommit = true;
        try {
            conn = DBConnection.getConnection();
            originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);

            DqValidationIssue inserted = insertInternal(conn, issue);

            String updateResultSql =
                "UPDATE DQ_VALIDATION_RESULTS SET issue_id = ? WHERE result_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateResultSql)) {
                ps.setLong(1, inserted.getIssueId());
                ps.setLong(2, inserted.getResultId());
                ps.executeUpdate();
            }

            conn.commit();
            return inserted;
        } catch (SQLException ex) {
            DBConnection.rollbackQuietly(conn);
            throw translateSqlException("Failed transactional createIssueAndLinkResult.", ex);
        } catch (RuntimeException ex) {
            DBConnection.rollbackQuietly(conn);
            throw ex;
        } finally {
            DBConnection.restoreAutoCommitQuietly(conn, originalAutoCommit);
            DBConnection.closeQuietly(conn);
        }
    }

    @Override
    public Optional<DqValidationIssue> findById(long issueId) {
        String sql = BASE_SELECT + " WHERE issue_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, issueId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to find DQ_VALIDATION_ISSUES id=" + issueId, ex);
        }
    }

    @Override
    public List<DqValidationIssue> findByFileId(long fileId) {
        String sql = BASE_SELECT + " WHERE file_id = ? ORDER BY issue_created_at DESC, issue_id DESC";
        return queryBySingleLong(sql, fileId, "file_id");
    }

    @Override
    public List<DqValidationIssue> findBySubmissionId(long submissionId) {
        String sql = BASE_SELECT + " WHERE submission_id = ? ORDER BY issue_created_at DESC, issue_id DESC";
        return queryBySingleLong(sql, submissionId, "submission_id");
    }

    @Override
    public List<DqValidationIssue> findByFilters(
            DqValidationIssue.IssueStatus status,
            DqValidationIssue.IssuePriority priority) {

        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (status != null) {
            sql.append(" AND issue_status = ?");
            params.add(status.name());
        }
        if (priority != null) {
            sql.append(" AND issue_priority = ?");
            params.add(priority.name());
        }
        sql.append(" ORDER BY issue_created_at DESC, issue_id DESC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<DqValidationIssue> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to filter DQ_VALIDATION_ISSUES.", ex);
        }
    }

    @Override
    public boolean updateStatus(
            long issueId,
            DqValidationIssue.IssueStatus status,
            OffsetDateTime closedAt) {
        if (status == null) {
            throw new ValidationException("status must not be null.");
        }
        String sql =
            "UPDATE DQ_VALIDATION_ISSUES "
                + "SET issue_status = ?, issue_closed_at = ? "
                + "WHERE issue_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            if (closedAt == null) {
                ps.setNull(2, Types.TIMESTAMP_WITH_TIMEZONE);
            } else {
                ps.setTimestamp(2, Timestamp.from(closedAt.toInstant()));
            }
            ps.setLong(3, issueId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to update DQ_VALIDATION_ISSUES id=" + issueId, ex);
        }
    }

    @Override
    public boolean deleteById(long issueId) {
        String sql = "DELETE FROM DQ_VALIDATION_ISSUES WHERE issue_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, issueId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to delete DQ_VALIDATION_ISSUES id=" + issueId, ex);
        }
    }

    @Override
    public Map<String, Long> countByStatus() {
        String sql =
            "SELECT issue_status, COUNT(*) AS total_count "
                + "FROM DQ_VALIDATION_ISSUES GROUP BY issue_status ORDER BY issue_status";
        Map<String, Long> counts = new LinkedHashMap<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(rs.getString("issue_status"), rs.getLong("total_count"));
            }
            return counts;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to count DQ_VALIDATION_ISSUES by status.", ex);
        }
    }

    private DqValidationIssue insertInternal(Connection conn, DqValidationIssue issue)
            throws SQLException {

        DqValidationIssue.IssueStatus status =
            issue.getIssueStatus() != null
                ? issue.getIssueStatus()
                : DqValidationIssue.IssueStatus.OPEN;

        String sql =
            "INSERT INTO DQ_VALIDATION_ISSUES "
                + "(result_id, failure_id, file_id, submission_id, issue_category, "
                + "issue_description, issue_status, issue_priority, issue_closed_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) "
                + "RETURNING issue_id, issue_created_at";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, issue.getResultId());
            if (issue.getFailureId() == null) {
                ps.setNull(2, Types.BIGINT);
            } else {
                ps.setLong(2, issue.getFailureId());
            }
            ps.setLong(3, issue.getFileId());
            ps.setLong(4, issue.getSubmissionId());
            ps.setString(5, issue.getIssueCategory().trim());
            ps.setString(6, issue.getIssueDescription().trim());
            ps.setString(7, status.name());
            ps.setString(8, issue.getIssuePriority().name());
            if (issue.getIssueClosedAt() == null) {
                ps.setNull(9, Types.TIMESTAMP_WITH_TIMEZONE);
            } else {
                ps.setTimestamp(9, Timestamp.from(issue.getIssueClosedAt().toInstant()));
            }

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    issue.setIssueId(rs.getLong("issue_id"));
                    issue.setIssueCreatedAt(toOffsetDateTime(rs.getTimestamp("issue_created_at")));
                    issue.setIssueStatus(status);
                }
            }
        }
        return issue;
    }

    private List<DqValidationIssue> queryBySingleLong(String sql, long id, String label) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                List<DqValidationIssue> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to query DQ_VALIDATION_ISSUES by " + label + "=" + id, ex);
        }
    }

    private void validateForCreate(DqValidationIssue i) {
        if (i == null) {
            throw new ValidationException("DqValidationIssue must not be null.");
        }
        if (i.getResultId() == null || i.getResultId() <= 0) {
            throw new ValidationException("resultId is mandatory and must be positive.");
        }
        if (i.getFileId() == null || i.getFileId() <= 0) {
            throw new ValidationException("fileId is mandatory and must be positive.");
        }
        if (i.getSubmissionId() == null || i.getSubmissionId() <= 0) {
            throw new ValidationException("submissionId is mandatory and must be positive.");
        }
        if (isBlank(i.getIssueCategory()) || i.getIssueCategory().trim().length() > 100) {
            throw new ValidationException("issueCategory is mandatory and must be <= 100 characters.");
        }
        if (isBlank(i.getIssueDescription()) || i.getIssueDescription().trim().length() > 500) {
            throw new ValidationException("issueDescription is mandatory and must be <= 500 characters.");
        }
        if (i.getIssuePriority() == null) {
            throw new ValidationException("issuePriority is mandatory.");
        }
    }

    private DqValidationIssue mapRow(ResultSet rs) throws SQLException {
        DqValidationIssue entity = new DqValidationIssue();
        entity.setIssueId(rs.getLong("issue_id"));
        entity.setResultId(rs.getLong("result_id"));
        long failId = rs.getLong("failure_id");
        entity.setFailureId(rs.wasNull() ? null : failId);
        entity.setFileId(rs.getLong("file_id"));
        entity.setSubmissionId(rs.getLong("submission_id"));
        entity.setIssueCategory(rs.getString("issue_category"));
        entity.setIssueDescription(rs.getString("issue_description"));
        entity.setIssueStatus(DqValidationIssue.IssueStatus.fromValue(rs.getString("issue_status")));
        entity.setIssuePriority(
            DqValidationIssue.IssuePriority.fromValue(rs.getString("issue_priority"))
        );
        entity.setIssueCreatedAt(toOffsetDateTime(rs.getTimestamp("issue_created_at")));
        entity.setIssueClosedAt(toOffsetDateTime(rs.getTimestamp("issue_closed_at")));
        return entity;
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
