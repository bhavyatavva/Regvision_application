package com.regvision.basel4.validation.daoimpl;

import com.regvision.basel4.validation.dao.DqValidationRuleDAO;
import com.regvision.basel4.validation.entity.DqValidationRule;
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

public class DqValidationRuleDAOImpl implements DqValidationRuleDAO {

    private static final String BASE_SELECT =
        "SELECT rule_id, rule_code, rule_name, rule_type, rule_category, execution_priority, "
            + "severity, validation_logic, effective_from, effective_to, status, "
            + "created_by, created_at, updated_by, updated_at "
            + "FROM DQ_VALIDATION_RULES";

    @Override
    public DqValidationRule create(DqValidationRule rule) {
        validateForPersist(rule, true);

        DqValidationRule.RuleCategory category =
            rule.getRuleCategory() != null
                ? rule.getRuleCategory()
                : DqValidationRule.RuleCategory.COMPLETENESS;
        int priority = rule.getExecutionPriority() != null ? rule.getExecutionPriority() : 100;
        DqValidationRule.Status status =
            rule.getStatus() != null ? rule.getStatus() : DqValidationRule.Status.ACTIVE;

        String sql =
            "INSERT INTO DQ_VALIDATION_RULES "
                + "(rule_code, rule_name, rule_type, rule_category, execution_priority, severity, "
                + "validation_logic, effective_from, effective_to, status, created_by, updated_by, updated_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, COALESCE(?::timestamptz, CURRENT_TIMESTAMP), ?, ?, ?, ?, "
                + "COALESCE(?::timestamptz, CURRENT_TIMESTAMP)) "
                + "RETURNING rule_id, effective_from, created_at, updated_at";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, rule.getRuleCode().trim());
            ps.setString(2, rule.getRuleName().trim());
            ps.setString(3, rule.getRuleType().trim());
            ps.setString(4, category.name());
            ps.setInt(5, priority);
            ps.setString(6, rule.getSeverity().name());
            ps.setString(7, rule.getValidationLogic());
            setNullableTimestamp(ps, 8, rule.getEffectiveFrom());
            setNullableTimestamp(ps, 9, rule.getEffectiveTo());
            ps.setString(10, status.name());
            ps.setString(11, rule.getCreatedBy().trim());
            setNullableString(ps, 12, rule.getUpdatedBy());
            setNullableTimestamp(ps, 13, rule.getUpdatedAt());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    rule.setRuleId(rs.getLong("rule_id"));
                    rule.setEffectiveFrom(toOffsetDateTime(rs.getTimestamp("effective_from")));
                    rule.setCreatedAt(toOffsetDateTime(rs.getTimestamp("created_at")));
                    rule.setUpdatedAt(toOffsetDateTime(rs.getTimestamp("updated_at")));
                    rule.setRuleCategory(category);
                    rule.setExecutionPriority(priority);
                    rule.setStatus(status);
                }
            }
            return rule;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to create DQ_VALIDATION_RULES record.", ex);
        }
    }

    @Override
    public Optional<DqValidationRule> findById(long ruleId) {
        String sql = BASE_SELECT + " WHERE rule_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, ruleId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to find DQ_VALIDATION_RULES id=" + ruleId, ex);
        }
    }

    @Override
    public List<DqValidationRule> findByRuleCode(String ruleCode) {
        if (isBlank(ruleCode)) {
            throw new ValidationException("ruleCode must not be blank.");
        }
        String sql = BASE_SELECT + " WHERE rule_code = ? ORDER BY effective_from DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ruleCode.trim());
            try (ResultSet rs = ps.executeQuery()) {
                List<DqValidationRule> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to find DQ_VALIDATION_RULES by rule_code=" + ruleCode, ex);
        }
    }

    @Override
    public List<DqValidationRule> findAll() {
        String sql = BASE_SELECT + " ORDER BY execution_priority ASC, rule_code ASC, effective_from DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<DqValidationRule> results = new ArrayList<>();
            while (rs.next()) {
                results.add(mapRow(rs));
            }
            return results;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to list DQ_VALIDATION_RULES.", ex);
        }
    }

    @Override
    public List<DqValidationRule> findActiveRulesAsOf(OffsetDateTime asOf) {
        OffsetDateTime cutoff = asOf != null ? asOf : OffsetDateTime.now(ZoneOffset.UTC);
        String sql =
            BASE_SELECT
                + " WHERE status = 'ACTIVE' AND effective_from <= ? "
                + "AND (effective_to IS NULL OR effective_to > ?) "
                + "ORDER BY execution_priority ASC, rule_id ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            Timestamp ts = Timestamp.from(cutoff.toInstant());
            ps.setTimestamp(1, ts);
            ps.setTimestamp(2, ts);
            try (ResultSet rs = ps.executeQuery()) {
                List<DqValidationRule> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to list active DQ_VALIDATION_RULES as of timestamp.", ex);
        }
    }

    @Override
    public List<DqValidationRule> findByFilters(
            DqValidationRule.RuleCategory category,
            DqValidationRule.Severity severity,
            DqValidationRule.Status status) {

        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (category != null) {
            sql.append(" AND rule_category = ?");
            params.add(category.name());
        }
        if (severity != null) {
            sql.append(" AND severity = ?");
            params.add(severity.name());
        }
        if (status != null) {
            sql.append(" AND status = ?");
            params.add(status.name());
        }
        sql.append(" ORDER BY execution_priority ASC, rule_id ASC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<DqValidationRule> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw translateSqlException("Failed to filter DQ_VALIDATION_RULES.", ex);
        }
    }

    @Override
    public boolean update(DqValidationRule rule) {
        if (rule == null || rule.getRuleId() == null) {
            throw new ValidationException("ruleId must not be null for update.");
        }
        validateForPersist(rule, false);
        if (rule.getEffectiveFrom() == null) {
            throw new ValidationException("effectiveFrom is mandatory for update.");
        }

        String sql =
            "UPDATE DQ_VALIDATION_RULES "
                + "SET rule_code = ?, rule_name = ?, rule_type = ?, rule_category = ?, "
                + "execution_priority = ?, severity = ?, validation_logic = ?, "
                + "effective_from = ?, effective_to = ?, status = ?, "
                + "updated_by = ?, updated_at = CURRENT_TIMESTAMP "
                + "WHERE rule_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, rule.getRuleCode().trim());
            ps.setString(2, rule.getRuleName().trim());
            ps.setString(3, rule.getRuleType().trim());
            ps.setString(4, rule.getRuleCategory().name());
            ps.setInt(5, rule.getExecutionPriority());
            ps.setString(6, rule.getSeverity().name());
            ps.setString(7, rule.getValidationLogic());
            ps.setTimestamp(8, Timestamp.from(rule.getEffectiveFrom().toInstant()));
            setNullableTimestamp(ps, 9, rule.getEffectiveTo());
            ps.setString(10, rule.getStatus().name());
            setNullableString(ps, 11, rule.getUpdatedBy());
            ps.setLong(12, rule.getRuleId());
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to update DQ_VALIDATION_RULES id=" + rule.getRuleId(), ex);
        }
    }

    @Override
    public boolean updateStatus(long ruleId, DqValidationRule.Status status, String updatedBy) {
        if (status == null) {
            throw new ValidationException("status must not be null.");
        }
        if (updatedBy != null && updatedBy.length() > 100) {
            throw new ValidationException("updatedBy must be <= 100 characters.");
        }
        String sql =
            "UPDATE DQ_VALIDATION_RULES "
                + "SET status = ?, updated_by = ?, updated_at = CURRENT_TIMESTAMP "
                + "WHERE rule_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            setNullableString(ps, 2, updatedBy);
            ps.setLong(3, ruleId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to update status for DQ_VALIDATION_RULES id=" + ruleId, ex);
        }
    }

    @Override
    public boolean deleteById(long ruleId) {
        String sql = "DELETE FROM DQ_VALIDATION_RULES WHERE rule_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, ruleId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            if ("23503".equals(ex.getSQLState())) {
                throw new DataAccessException(
                    "Cannot delete DQ_VALIDATION_RULES id=" + ruleId
                        + " because validation results or failures reference it (ON DELETE RESTRICT).",
                    ex.getSQLState(),
                    ex
                );
            }
            throw translateSqlException("Failed to delete DQ_VALIDATION_RULES id=" + ruleId, ex);
        }
    }

    @Override
    public Map<String, Long> countByCategory() {
        String sql =
            "SELECT rule_category, COUNT(*) AS total_count "
                + "FROM DQ_VALIDATION_RULES GROUP BY rule_category ORDER BY rule_category";
        Map<String, Long> counts = new LinkedHashMap<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(rs.getString("rule_category"), rs.getLong("total_count"));
            }
            return counts;
        } catch (SQLException ex) {
            throw translateSqlException("Failed to count DQ_VALIDATION_RULES by category.", ex);
        }
    }

    private void validateForPersist(DqValidationRule r, boolean requireCreatedBy) {
        if (r == null) {
            throw new ValidationException("DqValidationRule must not be null.");
        }
        if (isBlank(r.getRuleCode()) || r.getRuleCode().trim().length() > 100) {
            throw new ValidationException("ruleCode is mandatory and must be <= 100 characters.");
        }
        if (isBlank(r.getRuleName()) || r.getRuleName().trim().length() > 120) {
            throw new ValidationException("ruleName is mandatory and must be <= 120 characters.");
        }
        if (isBlank(r.getRuleType()) || r.getRuleType().trim().length() > 50) {
            throw new ValidationException("ruleType is mandatory and must be <= 50 characters.");
        }
        if (r.getExecutionPriority() != null && r.getExecutionPriority() <= 0) {
            throw new ValidationException("executionPriority must be > 0.");
        }
        if (r.getSeverity() == null) {
            throw new ValidationException("severity is mandatory.");
        }
        if (isBlank(r.getValidationLogic())) {
            throw new ValidationException("validationLogic is mandatory.");
        }
        if (r.getEffectiveFrom() != null
                && r.getEffectiveTo() != null
                && !r.getEffectiveTo().isAfter(r.getEffectiveFrom())) {
            throw new ValidationException("effectiveTo must be strictly after effectiveFrom.");
        }
        if (requireCreatedBy && (isBlank(r.getCreatedBy()) || r.getCreatedBy().trim().length() > 200)) {
            throw new ValidationException("createdBy is mandatory and must be <= 200 characters.");
        }
        if (r.getUpdatedBy() != null && r.getUpdatedBy().length() > 100) {
            throw new ValidationException("updatedBy must be <= 100 characters.");
        }
    }

    private DqValidationRule mapRow(ResultSet rs) throws SQLException {
        DqValidationRule entity = new DqValidationRule();
        entity.setRuleId(rs.getLong("rule_id"));
        entity.setRuleCode(rs.getString("rule_code"));
        entity.setRuleName(rs.getString("rule_name"));
        entity.setRuleType(rs.getString("rule_type"));
        entity.setRuleCategory(DqValidationRule.RuleCategory.fromValue(rs.getString("rule_category")));
        entity.setExecutionPriority(rs.getInt("execution_priority"));
        entity.setSeverity(DqValidationRule.Severity.fromValue(rs.getString("severity")));
        entity.setValidationLogic(rs.getString("validation_logic"));
        entity.setEffectiveFrom(toOffsetDateTime(rs.getTimestamp("effective_from")));
        entity.setEffectiveTo(toOffsetDateTime(rs.getTimestamp("effective_to")));
        entity.setStatus(DqValidationRule.Status.fromValue(rs.getString("status")));
        entity.setCreatedBy(rs.getString("created_by"));
        entity.setCreatedAt(toOffsetDateTime(rs.getTimestamp("created_at")));
        entity.setUpdatedBy(rs.getString("updated_by"));
        entity.setUpdatedAt(toOffsetDateTime(rs.getTimestamp("updated_at")));
        return entity;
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

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private RuntimeException translateSqlException(String message, SQLException ex) {
        String state = ex.getSQLState();
        if ("23505".equals(state)) {
            return new DuplicateRecordException(
                message + " Duplicate (rule_code, effective_from).",
                state,
                ex
            );
        }
        if ("23P01".equals(state)) {
            return new DuplicateRecordException(
                message + " Overlapping ACTIVE effective period for rule_code (EX_VALIDATION_RULE_PERIOD).",
                state,
                ex
            );
        }
        if ("23514".equals(state) || "23502".equals(state)) {
            return new ValidationException(message + " Constraint violation: " + ex.getMessage(), ex);
        }
        return new DataAccessException(message, state, ex);
    }
}
