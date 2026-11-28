package com.regvision.basel4.validation.daoimpl;

import com.regvision.basel4.validation.dao.DqReportingReadinessDAO;
import com.regvision.basel4.validation.entity.DqReportingReadiness;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.common.exception.DuplicateRecordException;
import com.regvision.basel4.common.exception.ValidationException;
import com.regvision.basel4.common.config.DBConnection;

import java.math.BigDecimal;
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

public class DqReportingReadinessDAOImpl implements DqReportingReadinessDAO {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private static final String BASE_SELECT =
        "SELECT readiness_id, file_id, validation_run_id, version_no, is_latest, readiness_status, "
            + "dq_score, blocked_reason, approved_by, decision_comments, decided_at, "
            + "decision_history::text AS decision_history, created_at "
            + "FROM DQ_REPORTING_READINESS";

    @Override
    public DqReportingReadiness create(DqReportingReadiness readiness) {
        validateForCreate(readiness);
        try (Connection conn = DBConnection.getConnection()) {
            return insertInternal(conn, readiness);
        } catch (SQLException ex) {
            throw translateSqlException("Failed to create DQ_REPORTING_READINESS record.", ex);
        }
    }

    @Override
    public DqReportingReadiness createNewLatestVersion(DqReportingReadiness readiness) {
        validateForCreate(readiness);
        readiness.setIsLatest(Boolean.TRUE);

        Connection conn = null;
        boolean originalAutoCommit = true;
        try {
            conn = DBConnection.getConnection();
            originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);

            String clearLatestSql =
                "UPDATE DQ_REPORTING_READINESS SET is_latest = FALSE "
                    + "WHERE file_id = ? AND is_latest = TRUE";
            try (PreparedStatement ps = conn.prepareStatement(clearLatestSql)) {
                ps.setLong(1, readiness.getFileId());
                ps.executeUpdate();
            }

            if (readiness.getVersionNo() == null) {
                String nextVerSql =
                    "SELECT COALESCE(MAX(version_no), 0) + 1 AS next_ver "
                        + "FROM DQ_REPORTING_READINESS WHERE file_id = ?";
                try (PreparedStatement ps = conn.prepareStatement(nextVerSql)) {
                    ps.setLong(1, readiness.getFileId());
                    try (ResultSet rs = ps.executeQuery()) {
                        readiness.setVersionNo(rs.next() ? rs.getInt("next_ver") : 1);
                    }
                }
            }

            DqReportingReadiness inserted = insertInternal(conn, readiness);
            conn.commit();
            return inserted;
        } catch (SQLException ex) {
            DBConnection.rollbackQuietly(conn);
            throw translateSqlException("Failed transactional createNewLatestVersion.", ex);
        } catch (RuntimeException ex) {
            DBConnection.rollbackQuietly(conn);
            throw ex;
        } finally {
            DBConnection.restoreAutoCommitQuietly(conn, originalAutoCommit);
            DBConnection.closeQuietly(conn);
        }
    }

    @Override
    public Optional<DqReportingReadiness> findById(long readinessId) {
        String sql = BASE_SELECT + " WHERE readiness_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, readinessId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to find DQ_REPORTING_READINESS id=" + readinessId, ex);
        }
    }

    @Override
    public Optional<DqReportingReadiness> findByValidationRunId(long validationRunId) {
        String sql = BASE_SELECT + " WHERE validation_run_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, validationRunId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw translateSqlException(
                "Failed to find DQ_REPORTING_READINESS by validation_run_id=" + validationRunId,
                ex
            );
        }
    }

    @Override
    public Optional<DqReportingReadiness> findLatestByFileId(long fileId) {
        String sql = BASE_SELECT + " WHERE file_id = ? AND is_latest = TRUE";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, fileId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw translateSqlException(
                "Failed to find latest DQ_REPORTING_READINESS for file_id=" + fileId,
                ex
            );
        }
    }

    @Override
    public List<DqReportingReadiness> findHistoryByFileId(long fileId) {
        String sql = BASE_SELECT + " WHERE file_id = ? ORDER BY version_no DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, fileId);
            try (ResultSet rs = ps.executeQuery()) {
                List<DqReportingReadiness> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException(
                "Failed to fetch DQ_REPORTING_READINESS history for file_id=" + fileId,
                ex
            );
        }
    }

    @Override
    public List<DqReportingReadiness> findAllLatest() {
        String sql = BASE_SELECT + " WHERE is_latest = TRUE ORDER BY created_at DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<DqReportingReadiness> results = new ArrayList<>();
            while (rs.next()) {
                results.add(mapRow(rs));
            }
            return results;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to fetch latest DQ_REPORTING_READINESS records.", ex);
        }
    }

    @Override
    public List<DqReportingReadiness> findByReadinessStatus(
            DqReportingReadiness.ReadinessStatus readinessStatus) {
        if (readinessStatus == null) {
            throw new ValidationException("readinessStatus must not be null.");
        }
        String sql =
            BASE_SELECT + " WHERE readiness_status = ? AND is_latest = TRUE ORDER BY created_at DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, readinessStatus.name());
            try (ResultSet rs = ps.executeQuery()) {
                List<DqReportingReadiness> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to list DQ_REPORTING_READINESS by status.", ex);
        }
    }

    @Override
    public boolean recordDecision(
            long readinessId,
            DqReportingReadiness.ReadinessStatus status,
            Long approvedBy,
            String decisionComments,
            String updatedDecisionHistoryJson) {

        if (status == null) {
            throw new ValidationException("status must not be null.");
        }
        if (status.requiresDecisionTracking() && (approvedBy == null || approvedBy <= 0)) {
            throw new ValidationException(
                "approvedBy is mandatory when readinessStatus is APPROVED, OVERRIDDEN, or REJECTED."
            );
        }
        if (decisionComments != null && decisionComments.length() > 1000) {
            throw new ValidationException("decisionComments must be <= 1000 characters.");
        }

        String sql =
            "UPDATE DQ_REPORTING_READINESS "
                + "SET readiness_status = ?, approved_by = ?, decision_comments = ?, "
                + "decided_at = CASE WHEN ? IN ('APPROVED', 'OVERRIDDEN', 'REJECTED') "
                + "THEN CURRENT_TIMESTAMP ELSE decided_at END, "
                + "decision_history = COALESCE(?::jsonb, decision_history) "
                + "WHERE readiness_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            if (approvedBy == null) {
                ps.setNull(2, Types.BIGINT);
            } else {
                ps.setLong(2, approvedBy);
            }
            if (decisionComments == null) {
                ps.setNull(3, Types.VARCHAR);
            } else {
                ps.setString(3, decisionComments);
            }
            ps.setString(4, status.name());
            if (updatedDecisionHistoryJson == null) {
                ps.setNull(5, Types.VARCHAR);
            } else {
                ps.setString(5, updatedDecisionHistoryJson);
            }
            ps.setLong(6, readinessId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw translateSqlException(
                "Failed to record decision on DQ_REPORTING_READINESS id=" + readinessId,
                ex
            );
        }
    }

    @Override
    public Map<String, Long> countLatestByStatus() {
        String sql =
            "SELECT readiness_status, COUNT(*) AS total_count "
                + "FROM DQ_REPORTING_READINESS WHERE is_latest = TRUE "
                + "GROUP BY readiness_status ORDER BY readiness_status";
        Map<String, Long> counts = new LinkedHashMap<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(rs.getString("readiness_status"), rs.getLong("total_count"));
            }
            return counts;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to count latest DQ_REPORTING_READINESS by status.", ex);
        }
    }

    private DqReportingReadiness insertInternal(Connection conn, DqReportingReadiness r)
            throws SQLException {

        int versionNo = r.getVersionNo() != null ? r.getVersionNo() : 1;
        boolean isLatest = r.getIsLatest() == null || r.getIsLatest();
        String historyJson =
            (r.getDecisionHistory() != null && !r.getDecisionHistory().trim().isEmpty())
                ? r.getDecisionHistory()
                : "[]";

        String sql =
            "INSERT INTO DQ_REPORTING_READINESS "
                + "(file_id, validation_run_id, version_no, is_latest, readiness_status, dq_score, "
                + "blocked_reason, approved_by, decision_comments, decided_at, decision_history) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?::jsonb) "
                + "RETURNING readiness_id, created_at";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, r.getFileId());
            ps.setLong(2, r.getValidationRunId());
            ps.setInt(3, versionNo);
            ps.setBoolean(4, isLatest);
            ps.setString(5, r.getReadinessStatus().name());
            ps.setBigDecimal(6, r.getDqScore());
            setNullableString(ps, 7, r.getBlockedReason());
            if (r.getApprovedBy() == null) {
                ps.setNull(8, Types.BIGINT);
            } else {
                ps.setLong(8, r.getApprovedBy());
            }
            setNullableString(ps, 9, r.getDecisionComments());
            if (r.getDecidedAt() == null) {
                ps.setNull(10, Types.TIMESTAMP_WITH_TIMEZONE);
            } else {
                ps.setTimestamp(10, Timestamp.from(r.getDecidedAt().toInstant()));
            }
            ps.setString(11, historyJson);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    r.setReadinessId(rs.getLong("readiness_id"));
                    r.setCreatedAt(toOffsetDateTime(rs.getTimestamp("created_at")));
                    r.setVersionNo(versionNo);
                    r.setIsLatest(isLatest);
                    r.setDecisionHistory(historyJson);
                }
            }
        }
        return r;
    }

    private void validateForCreate(DqReportingReadiness r) {
        if (r == null) {
            throw new ValidationException("DqReportingReadiness must not be null.");
        }
        if (r.getFileId() == null || r.getFileId() <= 0) {
            throw new ValidationException("fileId is mandatory and must be positive.");
        }
        if (r.getValidationRunId() == null || r.getValidationRunId() <= 0) {
            throw new ValidationException("validationRunId is mandatory and must be positive.");
        }
        if (r.getVersionNo() != null && r.getVersionNo() <= 0) {
            throw new ValidationException("versionNo must be > 0.");
        }
        if (r.getReadinessStatus() == null) {
            throw new ValidationException("readinessStatus is mandatory.");
        }
        if (r.getDqScore() == null
                || r.getDqScore().compareTo(ZERO) < 0
                || r.getDqScore().compareTo(HUNDRED) > 0) {
            throw new ValidationException("dqScore is mandatory and must be between 0 and 100.");
        }
        if (r.getBlockedReason() != null && r.getBlockedReason().length() > 500) {
            throw new ValidationException("blockedReason must be <= 500 characters.");
        }
        if (r.getDecisionComments() != null && r.getDecisionComments().length() > 1000) {
            throw new ValidationException("decisionComments must be <= 1000 characters.");
        }
        if (r.getReadinessStatus().requiresDecisionTracking()
                && (r.getApprovedBy() == null || r.getDecidedAt() == null)) {
            throw new ValidationException(
                "approvedBy and decidedAt are mandatory when readinessStatus is APPROVED, OVERRIDDEN, or REJECTED."
            );
        }
    }

    private DqReportingReadiness mapRow(ResultSet rs) throws SQLException {
        DqReportingReadiness entity = new DqReportingReadiness();
        entity.setReadinessId(rs.getLong("readiness_id"));
        entity.setFileId(rs.getLong("file_id"));
        entity.setValidationRunId(rs.getLong("validation_run_id"));
        entity.setVersionNo(rs.getInt("version_no"));
        entity.setIsLatest(rs.getBoolean("is_latest"));
        entity.setReadinessStatus(
            DqReportingReadiness.ReadinessStatus.fromValue(rs.getString("readiness_status"))
        );
        entity.setDqScore(rs.getBigDecimal("dq_score"));
        entity.setBlockedReason(rs.getString("blocked_reason"));
        long approvedBy = rs.getLong("approved_by");
        entity.setApprovedBy(rs.wasNull() ? null : approvedBy);
        entity.setDecisionComments(rs.getString("decision_comments"));
        entity.setDecidedAt(toOffsetDateTime(rs.getTimestamp("decided_at")));
        entity.setDecisionHistory(rs.getString("decision_history"));
        entity.setCreatedAt(toOffsetDateTime(rs.getTimestamp("created_at")));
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

    private RuntimeException translateSqlException(String message, SQLException ex) {
        String state = ex.getSQLState();
        if ("23505".equals(state)) {
            return new DuplicateRecordException(
                message + " Duplicate validation_run_id, (file_id, version_no), or multiple is_latest=TRUE rows.",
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
