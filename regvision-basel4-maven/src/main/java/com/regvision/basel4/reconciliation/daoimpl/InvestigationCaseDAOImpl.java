package com.regvision.basel4.reconciliation.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.reconciliation.dao.InvestigationCaseDAO;
import com.regvision.basel4.reconciliation.entity.InvestigationCase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class InvestigationCaseDAOImpl implements InvestigationCaseDAO {
    private static final String BASE_SELECT =
        "SELECT ic.investigation_id, ic.exception_id, ic.allow_multiple_investigations, ic.owner_user_id, " +
        "ic.investigation_status, ic.root_cause_status, ic.evidence_count, ic.verification_status, ic.created_at, " +
        "ic.root_cause_id, ic.root_cause_type, ic.root_cause_description, ic.impact_assessment, ic.remediation_plan, " +
        "ic.identified_by, ic.identified_at, " +
        "rmm.risk_code, em.risk_category, em.metric_name, em.variance_percentage, em.severity, " +
        "COALESCE(au.full_name, ou.full_name) AS owner_name, iu.full_name AS identified_by_name " +
        "FROM INVESTIGATION_CASE ic " +
        "JOIN EXCEPTION_MASTER em ON em.exception_id = ic.exception_id " +
        "LEFT JOIN RISK_METRIC_MASTER rmm ON rmm.risk_id = em.risk_id " +
        "LEFT JOIN USERS ou ON ou.user_id = ic.owner_user_id " +
        "LEFT JOIN USERS au ON au.user_id = em.assigned_to " +
        "LEFT JOIN USERS iu ON iu.user_id = ic.identified_by ";

    @Override
    public InvestigationCase create(Connection conn, InvestigationCase ic) {
        String sql = "INSERT INTO INVESTIGATION_CASE (" +
            "exception_id, allow_multiple_investigations, owner_user_id, investigation_status, " +
            "root_cause_status, evidence_count, verification_status" +
            ") VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING investigation_id, created_at";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, ic.getExceptionId());
            ps.setBoolean(2, ic.isAllowMultipleInvestigations());
            ps.setLong(3, ic.getOwnerUserId());
            ps.setString(4, ic.getInvestigationStatus());
            ps.setString(5, ic.getRootCauseStatus());
            ps.setInt(6, ic.getEvidenceCount());
            ps.setString(7, ic.getVerificationStatus());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    ic.setInvestigationId(rs.getLong("investigation_id"));
                    ic.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                }
            }
            return ic;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to insert INVESTIGATION_CASE: " + e.getMessage(), e);
        }
    }

    @Override
    public List<InvestigationCase> findAll() {
        List<InvestigationCase> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "ORDER BY ic.investigation_id DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapRow(rs));
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load INVESTIGATION_CASE: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<InvestigationCase> findById(long investigationId) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE ic.investigation_id = ?")) {
            ps.setLong(1, investigationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find INVESTIGATION_CASE: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<InvestigationCase> findByExceptionId(long exceptionId) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE ic.exception_id = ? ORDER BY ic.investigation_id DESC LIMIT 1")) {
            ps.setLong(1, exceptionId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find INVESTIGATION_CASE by exception: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean updateRootCause(Connection conn, long investigationId, Long rootCauseId, String rootCauseType,
                                   String rootCauseDescription, String remediationPlan, long identifiedBy) {
        String sql = "UPDATE INVESTIGATION_CASE SET investigation_status = 'IN_PROGRESS', root_cause_status = 'IDENTIFIED', " +
            "root_cause_id = ?, root_cause_type = ?, root_cause_description = ?, remediation_plan = ?, " +
            "identified_by = ?, identified_at = CURRENT_TIMESTAMP WHERE investigation_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (rootCauseId != null && rootCauseId > 0) ps.setLong(1, rootCauseId); else ps.setNull(1, Types.BIGINT);
            ps.setString(2, rootCauseType);
            ps.setString(3, rootCauseDescription);
            ps.setString(4, remediationPlan);
            ps.setLong(5, identifiedBy);
            ps.setLong(6, investigationId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update root cause on INVESTIGATION_CASE: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean updateStatuses(Connection conn, long investigationId, String investigationStatus, String verificationStatus) {
        String sql = "UPDATE INVESTIGATION_CASE SET investigation_status = ?, verification_status = ? WHERE investigation_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, investigationStatus);
            ps.setString(2, verificationStatus);
            ps.setLong(3, investigationId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update statuses on INVESTIGATION_CASE: " + e.getMessage(), e);
        }
    }

    @Override
    public List<InvestigationCase> findPendingVerificationCases() {
        String sql = BASE_SELECT + "WHERE ic.investigation_status = 'PENDING_REVIEW' ORDER BY ic.investigation_id ASC";
        List<InvestigationCase> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapRow(rs));
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load pending verification investigations: " + e.getMessage(), e);
        }
    }

    private InvestigationCase mapRow(ResultSet rs) throws SQLException {
        InvestigationCase ic = new InvestigationCase();
        ic.setInvestigationId(rs.getLong("investigation_id"));
        ic.setExceptionId(rs.getLong("exception_id"));
        ic.setAllowMultipleInvestigations(rs.getBoolean("allow_multiple_investigations"));
        ic.setOwnerUserId(rs.getLong("owner_user_id"));
        ic.setInvestigationStatus(rs.getString("investigation_status"));
        ic.setRootCauseStatus(rs.getString("root_cause_status"));
        ic.setEvidenceCount(rs.getInt("evidence_count"));
        ic.setVerificationStatus(rs.getString("verification_status"));
        ic.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        long rcId = rs.getLong("root_cause_id");
        ic.setRootCauseId(rs.wasNull() ? null : rcId);
        ic.setRootCauseType(rs.getString("root_cause_type"));
        ic.setRootCauseDescription(rs.getString("root_cause_description"));
        ic.setImpactAssessment(rs.getString("impact_assessment"));
        ic.setRemediationPlan(rs.getString("remediation_plan"));
        long idBy = rs.getLong("identified_by");
        ic.setIdentifiedBy(rs.wasNull() ? null : idBy);
        ic.setIdentifiedAt(rs.getObject("identified_at", OffsetDateTime.class));
        ic.setRiskCode(rs.getString("risk_code"));
        ic.setRiskCategory(rs.getString("risk_category"));
        ic.setMetricName(rs.getString("metric_name"));
        ic.setVariancePercentage(rs.getBigDecimal("variance_percentage"));
        ic.setSeverity(rs.getString("severity"));
        ic.setOwnerName(rs.getString("owner_name"));
        ic.setIdentifiedByName(rs.getString("identified_by_name"));
        return ic;
    }
}
