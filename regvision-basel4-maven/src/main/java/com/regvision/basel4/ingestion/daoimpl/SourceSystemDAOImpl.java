package com.regvision.basel4.ingestion.daoimpl;

import com.regvision.basel4.ingestion.dao.SourceSystemDAO;
import com.regvision.basel4.ingestion.entity.SourceSystem;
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

public class SourceSystemDAOImpl implements SourceSystemDAO {

    private static final String BASE_SELECT =
        "SELECT source_id, bank_id, source_code, source_name, source_type, "
            + "submission_channel, status, created_at, created_by "
            + "FROM SOURCE_SYSTEMS";

    @Override
    public SourceSystem create(SourceSystem sourceSystem) {
        validateForPersist(sourceSystem, true);
        SourceSystem.Status effectiveStatus =
            sourceSystem.getStatus() != null ? sourceSystem.getStatus() : SourceSystem.Status.ACTIVE;

        String sql =
            "INSERT INTO SOURCE_SYSTEMS "
                + "(bank_id, source_code, source_name, source_type, submission_channel, status, created_by) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?) "
                + "RETURNING source_id, created_at";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, sourceSystem.getBankId());
            ps.setString(2, sourceSystem.getSourceCode().trim());
            ps.setString(3, sourceSystem.getSourceName().trim());
            ps.setString(4, sourceSystem.getSourceType().name());
            ps.setString(5, sourceSystem.getSubmissionChannel().name());
            ps.setString(6, effectiveStatus.name());
            ps.setString(7, sourceSystem.getCreatedBy().trim());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    sourceSystem.setSourceId(rs.getLong("source_id"));
                    sourceSystem.setCreatedAt(toOffsetDateTime(rs.getTimestamp("created_at")));
                    sourceSystem.setStatus(effectiveStatus);
                }
            }
            return sourceSystem;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to create SOURCE_SYSTEMS record.", ex);
        }
    }

    @Override
    public Optional<SourceSystem> findById(long sourceId) {
        String sql = BASE_SELECT + " WHERE source_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, sourceId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to find SOURCE_SYSTEMS by source_id=" + sourceId, ex);
        }
    }

    @Override
    public Optional<SourceSystem> findByCode(String sourceCode) {
        if (isBlank(sourceCode)) {
            return Optional.empty();
        }
        String sql = BASE_SELECT + " WHERE source_code = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sourceCode.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to find SOURCE_SYSTEMS by source_code=" + sourceCode, ex);
        }
    }

    @Override
    public List<SourceSystem> findAll() {
        String sql = BASE_SELECT + " ORDER BY source_id ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<SourceSystem> results = new ArrayList<>();
            while (rs.next()) {
                results.add(mapRow(rs));
            }
            return results;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to list all SOURCE_SYSTEMS.", ex);
        }
    }

    @Override
    public List<SourceSystem> findByBankId(long bankId) {
        String sql = BASE_SELECT + " WHERE bank_id = ? ORDER BY source_name ASC, source_id ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, bankId);
            try (ResultSet rs = ps.executeQuery()) {
                List<SourceSystem> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to list SOURCE_SYSTEMS for bank_id=" + bankId, ex);
        }
    }

    @Override
    public List<SourceSystem> findByStatus(SourceSystem.Status status) {
        if (status == null) {
            throw new ValidationException("status must not be null.");
        }
        return findByFilters(null, null, null, status);
    }

    @Override
    public List<SourceSystem> findByFilters(
            Long bankId,
            SourceSystem.SourceType sourceType,
            SourceSystem.SubmissionChannel submissionChannel,
            SourceSystem.Status status) {

        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (bankId != null) {
            sql.append(" AND bank_id = ?");
            params.add(bankId);
        }
        if (sourceType != null) {
            sql.append(" AND source_type = ?");
            params.add(sourceType.name());
        }
        if (submissionChannel != null) {
            sql.append(" AND submission_channel = ?");
            params.add(submissionChannel.name());
        }
        if (status != null) {
            sql.append(" AND status = ?");
            params.add(status.name());
        }
        sql.append(" ORDER BY source_name ASC, source_id ASC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<SourceSystem> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to filter SOURCE_SYSTEMS.", ex);
        }
    }

    @Override
    public boolean update(SourceSystem sourceSystem) {
        if (sourceSystem == null || sourceSystem.getSourceId() == null) {
            throw new ValidationException("sourceId must not be null for update.");
        }
        validateForPersist(sourceSystem, false);

        SourceSystem.Status effectiveStatus =
            sourceSystem.getStatus() != null ? sourceSystem.getStatus() : SourceSystem.Status.ACTIVE;

        String sql =
            "UPDATE SOURCE_SYSTEMS "
                + "SET bank_id = ?, source_code = ?, source_name = ?, source_type = ?, "
                + "submission_channel = ?, status = ? "
                + "WHERE source_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, sourceSystem.getBankId());
            ps.setString(2, sourceSystem.getSourceCode().trim());
            ps.setString(3, sourceSystem.getSourceName().trim());
            ps.setString(4, sourceSystem.getSourceType().name());
            ps.setString(5, sourceSystem.getSubmissionChannel().name());
            ps.setString(6, effectiveStatus.name());
            ps.setLong(7, sourceSystem.getSourceId());
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to update SOURCE_SYSTEMS id=" + sourceSystem.getSourceId(), ex);
        }
    }

    @Override
    public boolean updateStatus(long sourceId, SourceSystem.Status status) {
        if (status == null) {
            throw new ValidationException("status must not be null.");
        }
        String sql = "UPDATE SOURCE_SYSTEMS SET status = ? WHERE source_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setLong(2, sourceId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to update SOURCE_SYSTEMS status for source_id=" + sourceId, ex);
        }
    }

    @Override
    public boolean deleteById(long sourceId) {
        String sql = "DELETE FROM SOURCE_SYSTEMS WHERE source_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, sourceId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            if ("23503".equals(ex.getSQLState())) {
                throw new DataAccessException(
                    "Cannot delete SOURCE_SYSTEMS id=" + sourceId
                        + " because child DATA_FEEDS records exist (ON DELETE RESTRICT). Deactivate instead.",
                    ex.getSQLState(),
                    ex
                );
            }
            throw translateSqlException("Failed to delete SOURCE_SYSTEMS id=" + sourceId, ex);
        }
    }

    @Override
    public boolean existsByCode(String sourceCode) {
        if (isBlank(sourceCode)) {
            return false;
        }
        String sql = "SELECT 1 FROM SOURCE_SYSTEMS WHERE source_code = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sourceCode.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to check existence for source_code=" + sourceCode, ex);
        }
    }

    @Override
    public Map<String, Long> countByStatus() {
        String sql = "SELECT status, COUNT(*) AS total_count FROM SOURCE_SYSTEMS GROUP BY status ORDER BY status";
        Map<String, Long> counts = new LinkedHashMap<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(rs.getString("status"), rs.getLong("total_count"));
            }
            return counts;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to count SOURCE_SYSTEMS by status.", ex);
        }
    }

    private void validateForPersist(SourceSystem s, boolean requireCreatedBy) {
        if (s == null) {
            throw new ValidationException("SourceSystem must not be null.");
        }
        if (s.getBankId() == null || s.getBankId() <= 0) {
            throw new ValidationException("bankId is mandatory and must be positive.");
        }
        if (isBlank(s.getSourceCode()) || s.getSourceCode().trim().length() > 50) {
            throw new ValidationException("sourceCode is mandatory and must be <= 50 characters.");
        }
        if (isBlank(s.getSourceName()) || s.getSourceName().trim().length() > 100) {
            throw new ValidationException("sourceName is mandatory and must be <= 100 characters.");
        }
        if (s.getSourceType() == null) {
            throw new ValidationException("sourceType is mandatory.");
        }
        if (s.getSubmissionChannel() == null) {
            throw new ValidationException("submissionChannel is mandatory.");
        }
        if (requireCreatedBy && (isBlank(s.getCreatedBy()) || s.getCreatedBy().trim().length() > 200)) {
            throw new ValidationException("createdBy is mandatory and must be <= 200 characters.");
        }
    }

    private SourceSystem mapRow(ResultSet rs) throws SQLException {
        SourceSystem entity = new SourceSystem();
        entity.setSourceId(rs.getLong("source_id"));
        entity.setBankId(rs.getLong("bank_id"));
        entity.setSourceCode(rs.getString("source_code"));
        entity.setSourceName(rs.getString("source_name"));
        entity.setSourceType(SourceSystem.SourceType.fromValue(rs.getString("source_type")));
        entity.setSubmissionChannel(
            SourceSystem.SubmissionChannel.fromValue(rs.getString("submission_channel"))
        );
        entity.setStatus(SourceSystem.Status.fromValue(rs.getString("status")));
        entity.setCreatedAt(toOffsetDateTime(rs.getTimestamp("created_at")));
        entity.setCreatedBy(rs.getString("created_by"));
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
            return new DuplicateRecordException(message + " Duplicate source_code.", state, ex);
        }
        if ("23503".equals(state)) {
            return new ValidationException(message + " Referenced bank_id does not exist in BANKS.", ex);
        }
        if ("23514".equals(state) || "23502".equals(state)) {
            return new ValidationException(message + " Constraint violation: " + ex.getMessage(), ex);
        }
        return new DataAccessException(message, state, ex);
    }
}
