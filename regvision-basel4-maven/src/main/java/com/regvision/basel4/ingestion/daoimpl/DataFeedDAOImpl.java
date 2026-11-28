package com.regvision.basel4.ingestion.daoimpl;

import com.regvision.basel4.ingestion.dao.DataFeedDAO;
import com.regvision.basel4.ingestion.entity.DataFeed;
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

public class DataFeedDAOImpl implements DataFeedDAO {

    private static final String BASE_SELECT =
        "SELECT feed_id, source_id, feed_code, feed_name, feed_format, "
            + "frequency, status, created_at, created_by "
            + "FROM DATA_FEEDS";

    @Override
    public DataFeed create(DataFeed dataFeed) {
        validateForPersist(dataFeed, true);
        DataFeed.Status effectiveStatus =
            dataFeed.getStatus() != null ? dataFeed.getStatus() : DataFeed.Status.ACTIVE;

        String sql =
            "INSERT INTO DATA_FEEDS "
                + "(source_id, feed_code, feed_name, feed_format, frequency, status, created_by) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?) "
                + "RETURNING feed_id, created_at";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, dataFeed.getSourceId());
            ps.setString(2, dataFeed.getFeedCode().trim());
            ps.setString(3, dataFeed.getFeedName().trim());
            ps.setString(4, dataFeed.getFeedFormat().name());
            ps.setString(5, dataFeed.getFrequency().name());
            ps.setString(6, effectiveStatus.name());
            ps.setString(7, dataFeed.getCreatedBy().trim());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    dataFeed.setFeedId(rs.getLong("feed_id"));
                    dataFeed.setCreatedAt(toOffsetDateTime(rs.getTimestamp("created_at")));
                    dataFeed.setStatus(effectiveStatus);
                }
            }
            return dataFeed;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to create DATA_FEEDS record.", ex);
        }
    }

    @Override
    public Optional<DataFeed> findById(long feedId) {
        String sql = BASE_SELECT + " WHERE feed_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, feedId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to find DATA_FEEDS by feed_id=" + feedId, ex);
        }
    }

    @Override
    public Optional<DataFeed> findByCode(String feedCode) {
        if (isBlank(feedCode)) {
            return Optional.empty();
        }
        String sql = BASE_SELECT + " WHERE feed_code = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, feedCode.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to find DATA_FEEDS by feed_code=" + feedCode, ex);
        }
    }

    @Override
    public List<DataFeed> findAll() {
        String sql = BASE_SELECT + " ORDER BY feed_id ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<DataFeed> results = new ArrayList<>();
            while (rs.next()) {
                results.add(mapRow(rs));
            }
            return results;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to list all DATA_FEEDS.", ex);
        }
    }

    @Override
    public List<DataFeed> findBySourceId(long sourceId) {
        String sql = BASE_SELECT + " WHERE source_id = ? ORDER BY feed_name ASC, feed_id ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, sourceId);
            try (ResultSet rs = ps.executeQuery()) {
                List<DataFeed> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to list DATA_FEEDS for source_id=" + sourceId, ex);
        }
    }

    @Override
    public List<DataFeed> findByStatus(DataFeed.Status status) {
        if (status == null) {
            throw new ValidationException("status must not be null.");
        }
        return findByFilters(null, null, null, status);
    }

    @Override
    public List<DataFeed> findByFilters(
            Long sourceId,
            DataFeed.FeedFormat feedFormat,
            DataFeed.FeedFrequency frequency,
            DataFeed.Status status) {

        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (sourceId != null) {
            sql.append(" AND source_id = ?");
            params.add(sourceId);
        }
        if (feedFormat != null) {
            sql.append(" AND feed_format = ?");
            params.add(feedFormat.name());
        }
        if (frequency != null) {
            sql.append(" AND frequency = ?");
            params.add(frequency.name());
        }
        if (status != null) {
            sql.append(" AND status = ?");
            params.add(status.name());
        }
        sql.append(" ORDER BY feed_name ASC, feed_id ASC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<DataFeed> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to filter DATA_FEEDS.", ex);
        }
    }

    @Override
    public boolean update(DataFeed dataFeed) {
        if (dataFeed == null || dataFeed.getFeedId() == null) {
            throw new ValidationException("feedId must not be null for update.");
        }
        validateForPersist(dataFeed, false);

        DataFeed.Status effectiveStatus =
            dataFeed.getStatus() != null ? dataFeed.getStatus() : DataFeed.Status.ACTIVE;

        String sql =
            "UPDATE DATA_FEEDS "
                + "SET source_id = ?, feed_code = ?, feed_name = ?, feed_format = ?, "
                + "frequency = ?, status = ? "
                + "WHERE feed_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, dataFeed.getSourceId());
            ps.setString(2, dataFeed.getFeedCode().trim());
            ps.setString(3, dataFeed.getFeedName().trim());
            ps.setString(4, dataFeed.getFeedFormat().name());
            ps.setString(5, dataFeed.getFrequency().name());
            ps.setString(6, effectiveStatus.name());
            ps.setLong(7, dataFeed.getFeedId());
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to update DATA_FEEDS id=" + dataFeed.getFeedId(), ex);
        }
    }

    @Override
    public boolean updateStatus(long feedId, DataFeed.Status status) {
        if (status == null) {
            throw new ValidationException("status must not be null.");
        }
        String sql = "UPDATE DATA_FEEDS SET status = ? WHERE feed_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setLong(2, feedId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to update DATA_FEEDS status for feed_id=" + feedId, ex);
        }
    }

    @Override
    public boolean deleteById(long feedId) {
        String sql = "DELETE FROM DATA_FEEDS WHERE feed_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, feedId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            if ("23503".equals(ex.getSQLState())) {
                throw new DataAccessException(
                    "Cannot delete DATA_FEEDS id=" + feedId
                        + " because dependent schedules, runs, or submissions exist (ON DELETE RESTRICT).",
                    ex.getSQLState(),
                    ex
                );
            }
            throw translateSqlException("Failed to delete DATA_FEEDS id=" + feedId, ex);
        }
    }

    @Override
    public boolean existsByCode(String feedCode) {
        if (isBlank(feedCode)) {
            return false;
        }
        String sql = "SELECT 1 FROM DATA_FEEDS WHERE feed_code = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, feedCode.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to check existence for feed_code=" + feedCode, ex);
        }
    }

    @Override
    public Map<String, Long> countByStatus() {
        String sql = "SELECT status, COUNT(*) AS total_count FROM DATA_FEEDS GROUP BY status ORDER BY status";
        return aggregateCounts(sql, "status");
    }

    @Override
    public Map<String, Long> countByFormat() {
        String sql = "SELECT feed_format, COUNT(*) AS total_count FROM DATA_FEEDS GROUP BY feed_format ORDER BY feed_format";
        return aggregateCounts(sql, "feed_format");
    }

    private Map<String, Long> aggregateCounts(String sql, String keyColumn) {
        Map<String, Long> counts = new LinkedHashMap<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(rs.getString(keyColumn), rs.getLong("total_count"));
            }
            return counts;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to aggregate DATA_FEEDS counts by " + keyColumn, ex);
        }
    }

    private void validateForPersist(DataFeed f, boolean requireCreatedBy) {
        if (f == null) {
            throw new ValidationException("DataFeed must not be null.");
        }
        if (f.getSourceId() == null || f.getSourceId() <= 0) {
            throw new ValidationException("sourceId is mandatory and must be positive.");
        }
        if (isBlank(f.getFeedCode()) || f.getFeedCode().trim().length() > 50) {
            throw new ValidationException("feedCode is mandatory and must be <= 50 characters.");
        }
        if (isBlank(f.getFeedName()) || f.getFeedName().trim().length() > 100) {
            throw new ValidationException("feedName is mandatory and must be <= 100 characters.");
        }
        if (f.getFeedFormat() == null) {
            throw new ValidationException("feedFormat is mandatory.");
        }
        if (f.getFrequency() == null) {
            throw new ValidationException("frequency is mandatory.");
        }
        if (requireCreatedBy && (isBlank(f.getCreatedBy()) || f.getCreatedBy().trim().length() > 200)) {
            throw new ValidationException("createdBy is mandatory and must be <= 200 characters.");
        }
    }

    private DataFeed mapRow(ResultSet rs) throws SQLException {
        DataFeed entity = new DataFeed();
        entity.setFeedId(rs.getLong("feed_id"));
        entity.setSourceId(rs.getLong("source_id"));
        entity.setFeedCode(rs.getString("feed_code"));
        entity.setFeedName(rs.getString("feed_name"));
        entity.setFeedFormat(DataFeed.FeedFormat.fromValue(rs.getString("feed_format")));
        entity.setFrequency(DataFeed.FeedFrequency.fromValue(rs.getString("frequency")));
        entity.setStatus(DataFeed.Status.fromValue(rs.getString("status")));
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
            return new DuplicateRecordException(message + " Duplicate feed_code.", state, ex);
        }
        if ("23503".equals(state)) {
            return new ValidationException(message + " Referenced source_id does not exist in SOURCE_SYSTEMS.", ex);
        }
        if ("23514".equals(state) || "23502".equals(state)) {
            return new ValidationException(message + " Constraint violation: " + ex.getMessage(), ex);
        }
        return new DataAccessException(message, state, ex);
    }
}
