package com.regvision.basel4.validation.daoimpl;

import com.regvision.basel4.validation.dao.DqFileDAO;
import com.regvision.basel4.validation.entity.DqFile;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.common.exception.DuplicateRecordException;
import com.regvision.basel4.common.exception.ValidationException;
import com.regvision.basel4.common.config.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class DqFileDAOImpl implements DqFileDAO {

    private static final String BASE_SELECT =
        "SELECT file_id, submission_id, feed_name, source_system, file_name, "
            + "record_count, received_timestamp, validation_status, created_by, created_at "
            + "FROM DQ_FILES";

    @Override
    public DqFile create(DqFile dqFile) {
        validateForCreate(dqFile);

        String sql =
            "INSERT INTO DQ_FILES "
                + "(submission_id, feed_name, source_system, file_name, record_count, "
                + "received_timestamp, validation_status, created_by) "
                + "VALUES (?, ?, ?, ?, ?, COALESCE(?::timestamptz, CURRENT_TIMESTAMP), ?, ?) "
                + "RETURNING file_id, received_timestamp, created_at";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, dqFile.getSubmissionId());
            ps.setString(2, dqFile.getFeedName().trim());
            ps.setString(3, dqFile.getSourceSystem().trim());
            ps.setString(4, dqFile.getFileName().trim());
            ps.setLong(5, dqFile.getRecordCount());
            if (dqFile.getReceivedTimestamp() == null) {
                ps.setNull(6, java.sql.Types.TIMESTAMP_WITH_TIMEZONE);
            } else {
                ps.setTimestamp(6, Timestamp.from(dqFile.getReceivedTimestamp().toInstant()));
            }
            ps.setString(7, dqFile.getValidationStatus().trim());
            ps.setString(8, dqFile.getCreatedBy().trim());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    dqFile.setFileId(rs.getLong("file_id"));
                    dqFile.setReceivedTimestamp(toOffsetDateTime(rs.getTimestamp("received_timestamp")));
                    dqFile.setCreatedAt(toOffsetDateTime(rs.getTimestamp("created_at")));
                }
            }
            return dqFile;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to create DQ_FILES record.", ex);
        }
    }

    @Override
    public Optional<DqFile> findById(long fileId) {
        String sql = BASE_SELECT + " WHERE file_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, fileId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to find DQ_FILES id=" + fileId, ex);
        }
    }

    @Override
    public Optional<DqFile> findBySubmissionId(long submissionId) {
        String sql = BASE_SELECT + " WHERE submission_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, submissionId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to find DQ_FILES by submission_id=" + submissionId, ex);
        }
    }

    @Override
    public List<DqFile> findAll() {
        String sql = BASE_SELECT + " ORDER BY received_timestamp DESC, file_id DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<DqFile> results = new ArrayList<>();
            while (rs.next()) {
                results.add(mapRow(rs));
            }
            return results;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to list DQ_FILES.", ex);
        }
    }

    @Override
    public List<DqFile> findByValidationStatus(String validationStatus) {
        if (isBlank(validationStatus)) {
            throw new ValidationException("validationStatus must not be blank.");
        }
        String sql = BASE_SELECT + " WHERE validation_status = ? ORDER BY received_timestamp DESC, file_id DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, validationStatus.trim());
            try (ResultSet rs = ps.executeQuery()) {
                List<DqFile> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to filter DQ_FILES by validation_status.", ex);
        }
    }

    @Override
    public List<DqFile> findBySourceSystem(String sourceSystem) {
        if (isBlank(sourceSystem)) {
            throw new ValidationException("sourceSystem must not be blank.");
        }
        String sql = BASE_SELECT + " WHERE source_system = ? ORDER BY received_timestamp DESC, file_id DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sourceSystem.trim());
            try (ResultSet rs = ps.executeQuery()) {
                List<DqFile> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to filter DQ_FILES by source_system.", ex);
        }
    }

    @Override
    public boolean updateValidationStatus(long fileId, String validationStatus) {
        if (isBlank(validationStatus) || validationStatus.trim().length() > 30) {
            throw new ValidationException("validationStatus is mandatory and must be <= 30 characters.");
        }
        String sql = "UPDATE DQ_FILES SET validation_status = ? WHERE file_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, validationStatus.trim());
            ps.setLong(2, fileId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to update DQ_FILES validation_status for file_id=" + fileId, ex);
        }
    }

    @Override
    public boolean deleteById(long fileId) {
        String sql = "DELETE FROM DQ_FILES WHERE file_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, fileId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            if ("23503".equals(ex.getSQLState())) {
                throw new DataAccessException(
                    "Cannot delete DQ_FILES id=" + fileId
                        + " because validation runs, results, or readiness records exist (ON DELETE RESTRICT).",
                    ex.getSQLState(),
                    ex
                );
            }
            throw translateSqlException("Failed to delete DQ_FILES id=" + fileId, ex);
        }
    }

    @Override
    public boolean existsBySubmissionId(long submissionId) {
        String sql = "SELECT 1 FROM DQ_FILES WHERE submission_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, submissionId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to check DQ_FILES existence for submission_id=" + submissionId, ex);
        }
    }

    @Override
    public Map<String, Long> countByValidationStatus() {
        String sql =
            "SELECT validation_status, COUNT(*) AS total_count "
                + "FROM DQ_FILES GROUP BY validation_status ORDER BY validation_status";
        Map<String, Long> counts = new LinkedHashMap<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(rs.getString("validation_status"), rs.getLong("total_count"));
            }
            return counts;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to count DQ_FILES by validation_status.", ex);
        }
    }

    private void validateForCreate(DqFile f) {
        if (f == null) {
            throw new ValidationException("DqFile must not be null.");
        }
        if (f.getSubmissionId() == null || f.getSubmissionId() <= 0) {
            throw new ValidationException("submissionId is mandatory and must be positive.");
        }
        if (isBlank(f.getFeedName()) || f.getFeedName().trim().length() > 100) {
            throw new ValidationException("feedName is mandatory and must be <= 100 characters.");
        }
        if (isBlank(f.getSourceSystem()) || f.getSourceSystem().trim().length() > 100) {
            throw new ValidationException("sourceSystem is mandatory and must be <= 100 characters.");
        }
        if (isBlank(f.getFileName()) || f.getFileName().trim().length() > 200) {
            throw new ValidationException("fileName is mandatory and must be <= 200 characters.");
        }
        if (f.getRecordCount() == null || f.getRecordCount() < 0) {
            throw new ValidationException("recordCount is mandatory and must be >= 0.");
        }
        if (isBlank(f.getValidationStatus()) || f.getValidationStatus().trim().length() > 30) {
            throw new ValidationException("validationStatus is mandatory and must be <= 30 characters.");
        }
        if (isBlank(f.getCreatedBy()) || f.getCreatedBy().trim().length() > 200) {
            throw new ValidationException("createdBy is mandatory and must be <= 200 characters.");
        }
    }

    private DqFile mapRow(ResultSet rs) throws SQLException {
        DqFile entity = new DqFile();
        entity.setFileId(rs.getLong("file_id"));
        entity.setSubmissionId(rs.getLong("submission_id"));
        entity.setFeedName(rs.getString("feed_name"));
        entity.setSourceSystem(rs.getString("source_system"));
        entity.setFileName(rs.getString("file_name"));
        entity.setRecordCount(rs.getLong("record_count"));
        entity.setReceivedTimestamp(toOffsetDateTime(rs.getTimestamp("received_timestamp")));
        entity.setValidationStatus(rs.getString("validation_status"));
        entity.setCreatedBy(rs.getString("created_by"));
        entity.setCreatedAt(toOffsetDateTime(rs.getTimestamp("created_at")));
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
        if ("23505".equals(state)) {
            return new DuplicateRecordException(message + " Duplicate submission_id in DQ_FILES.", state, ex);
        }
        if ("23503".equals(state)) {
            return new ValidationException(message + " Referenced submission_id does not exist in DATA_SUBMISSIONS.", ex);
        }
        if ("23514".equals(state) || "23502".equals(state)) {
            return new ValidationException(message + " Constraint violation: " + ex.getMessage(), ex);
        }
        return new DataAccessException(message, state, ex);
    }
}
