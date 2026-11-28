package com.regvision.basel4.reconciliation.daoimpl;

import com.regvision.basel4.common.config.DBConnection;
import com.regvision.basel4.common.exception.DataAccessException;
import com.regvision.basel4.reconciliation.dao.EvidenceDocumentDAO;
import com.regvision.basel4.reconciliation.entity.EvidenceDocument;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class EvidenceDocumentDAOImpl implements EvidenceDocumentDAO {
    private static final String BASE_SELECT =
        "SELECT ed.evidence_id, ed.document_purpose, ed.investigation_id, ed.exception_id, ed.report_id, ed.query_id, " +
        "ed.report_request_id, ed.document_name, ed.document_type, ed.version_no, ed.checksum, ed.mime_type, ed.file_size, " +
        "ed.access_classification, ed.storage_bucket, ed.file_path, ed.storage_key, ed.lifecycle_status, " +
        "ed.uploaded_by, ed.uploaded_at, ed.verification_status, ed.verified_by, ed.verified_at, ed.created_by, ed.created_at, " +
        "ic.exception_id AS related_exception_id, uu.full_name AS uploaded_by_name, vu.full_name AS verified_by_name " +
        "FROM EVIDENCE_DOCUMENT ed " +
        "LEFT JOIN INVESTIGATION_CASE ic ON ic.investigation_id = ed.investigation_id " +
        "LEFT JOIN USERS uu ON uu.user_id = ed.uploaded_by " +
        "LEFT JOIN USERS vu ON vu.user_id = ed.verified_by ";

    @Override
    public EvidenceDocument createForInvestigation(Connection conn, EvidenceDocument doc) {
        try {
            int nextVer = 1;
            try (PreparedStatement psMax = conn.prepareStatement(
                "SELECT COALESCE(MAX(version_no), 0) FROM EVIDENCE_DOCUMENT WHERE investigation_id = ? AND document_name = ?")) {
                psMax.setLong(1, doc.getInvestigationId());
                psMax.setString(2, doc.getDocumentName());
                try (ResultSet rs = psMax.executeQuery()) {
                    if (rs.next()) nextVer = rs.getInt(1) + 1;
                }
            }
            doc.setVersionNo(nextVer);

            // Enforce CK_EVIDENCE_SINGLE_PARENT: only investigation_id is populated
            String sql = "INSERT INTO EVIDENCE_DOCUMENT (" +
                "document_purpose, investigation_id, exception_id, report_id, query_id, report_request_id, " +
                "document_name, document_type, version_no, checksum, mime_type, file_size, access_classification, " +
                "storage_bucket, file_path, storage_key, lifecycle_status, uploaded_by, verification_status, " +
                "verified_by, verified_at, created_by" +
                ") VALUES (?, ?, NULL, NULL, NULL, NULL, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'ACTIVE', ?, 'PENDING', NULL, NULL, ?) " +
                "RETURNING evidence_id, uploaded_at, created_at";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, doc.getDocumentPurpose() == null ? "EVIDENCE" : doc.getDocumentPurpose());
                ps.setLong(2, doc.getInvestigationId());
                ps.setString(3, doc.getDocumentName());
                ps.setString(4, doc.getDocumentType());
                ps.setInt(5, doc.getVersionNo());
                ps.setString(6, doc.getChecksum());
                ps.setString(7, doc.getMimeType());
                if (doc.getFileSize() != null) ps.setLong(8, doc.getFileSize()); else ps.setNull(8, Types.BIGINT);
                ps.setString(9, doc.getAccessClassification() == null ? "RESTRICTED_INTERNAL" : doc.getAccessClassification());
                ps.setString(10, doc.getStorageBucket());
                ps.setString(11, doc.getFilePath());
                ps.setString(12, doc.getStorageKey());
                ps.setLong(13, doc.getUploadedBy());
                ps.setString(14, doc.getCreatedBy());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        doc.setEvidenceId(rs.getLong("evidence_id"));
                        doc.setUploadedAt(rs.getObject("uploaded_at", OffsetDateTime.class));
                        doc.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                    }
                }
            }
            return doc;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to insert EVIDENCE_DOCUMENT: " + e.getMessage(), e);
        }
    }

    @Override
    public List<EvidenceDocument> findAllActive(String status, String search) {
        StringBuilder sb = new StringBuilder(BASE_SELECT)
            .append("WHERE ed.investigation_id IS NOT NULL AND ed.lifecycle_status <> 'DELETED' ");
        List<Object> params = new ArrayList<>();
        if (status != null && !status.trim().isEmpty() && !"ALL".equalsIgnoreCase(status.trim())) {
            sb.append("AND UPPER(ed.verification_status) = UPPER(?) ");
            params.add(status.trim());
        }
        if (search != null && !search.trim().isEmpty()) {
            sb.append("AND (ed.document_name ILIKE ? OR ed.document_type ILIKE ? OR COALESCE(ed.storage_bucket,'') ILIKE ? OR COALESCE(uu.full_name,'') ILIKE ? OR CAST(ed.evidence_id AS TEXT) ILIKE ?) ");
            String p = "%" + search.trim() + "%";
            for (int i = 0; i < 5; i++) params.add(p);
        }
        sb.append("ORDER BY ed.evidence_id DESC");

        List<EvidenceDocument> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sb.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load EVIDENCE_DOCUMENT: " + e.getMessage(), e);
        }
    }

    @Override
    public EvidenceDocument createForQuery(Connection conn, EvidenceDocument doc) {
        try {
            int nextVer = 1;
            try (PreparedStatement psMax = conn.prepareStatement(
                "SELECT COALESCE(MAX(version_no), 0) FROM EVIDENCE_DOCUMENT WHERE query_id = ? AND document_name = ?")) {
                psMax.setLong(1, doc.getQueryId());
                psMax.setString(2, doc.getDocumentName());
                try (ResultSet rs = psMax.executeQuery()) {
                    if (rs.next()) nextVer = rs.getInt(1) + 1;
                }
            }
            doc.setVersionNo(nextVer);

            String sql = "INSERT INTO EVIDENCE_DOCUMENT (" +
                "document_purpose, investigation_id, exception_id, report_id, query_id, report_request_id, " +
                "document_name, document_type, version_no, checksum, mime_type, file_size, access_classification, " +
                "storage_bucket, file_path, storage_key, lifecycle_status, uploaded_by, verification_status, " +
                "verified_by, verified_at, created_by" +
                ") VALUES (?, NULL, NULL, NULL, ?, NULL, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'ACTIVE', ?, 'PENDING', NULL, NULL, ?) " +
                "RETURNING evidence_id, uploaded_at, created_at";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, doc.getDocumentPurpose() == null ? "REGULATORY_SUPPORTING" : doc.getDocumentPurpose());
                ps.setLong(2, doc.getQueryId());
                ps.setString(3, doc.getDocumentName());
                ps.setString(4, doc.getDocumentType());
                ps.setInt(5, doc.getVersionNo());
                ps.setString(6, doc.getChecksum());
                ps.setString(7, doc.getMimeType());
                if (doc.getFileSize() != null) ps.setLong(8, doc.getFileSize()); else ps.setNull(8, Types.BIGINT);
                ps.setString(9, doc.getAccessClassification() == null ? "RESTRICTED_INTERNAL" : doc.getAccessClassification());
                ps.setString(10, doc.getStorageBucket());
                ps.setString(11, doc.getFilePath());
                ps.setString(12, doc.getStorageKey());
                ps.setLong(13, doc.getUploadedBy());
                ps.setString(14, doc.getCreatedBy());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        doc.setEvidenceId(rs.getLong("evidence_id"));
                        doc.setUploadedAt(rs.getObject("uploaded_at", OffsetDateTime.class));
                        doc.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                    }
                }
            }
            return doc;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to insert query EVIDENCE_DOCUMENT: " + e.getMessage(), e);
        }
    }

    @Override
    public List<EvidenceDocument> findActiveByInvestigationId(long investigationId) {
        String sql = BASE_SELECT + "WHERE ed.investigation_id = ? AND ed.lifecycle_status <> 'DELETED' ORDER BY ed.evidence_id DESC";
        List<EvidenceDocument> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, investigationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load evidence for investigation: " + e.getMessage(), e);
        }
    }

    @Override
    public List<EvidenceDocument> findActiveByQueryId(long queryId) {
        String sql = BASE_SELECT + "WHERE ed.query_id = ? AND ed.lifecycle_status <> 'DELETED' ORDER BY ed.evidence_id DESC";
        List<EvidenceDocument> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, queryId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load evidence for query: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<EvidenceDocument> findById(long evidenceId) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE ed.evidence_id = ? AND ed.lifecycle_status <> 'DELETED'")) {
            ps.setLong(1, evidenceId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find EVIDENCE_DOCUMENT: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean updateVerification(Connection conn, long evidenceId, String verificationStatus, long verifiedBy) {
        String sql = "UPDATE EVIDENCE_DOCUMENT SET verification_status = ?, verified_by = ?, " +
            "verified_at = GREATEST(CURRENT_TIMESTAMP, uploaded_at) WHERE evidence_id = ? AND lifecycle_status <> 'DELETED'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, verificationStatus);
            ps.setLong(2, verifiedBy);
            ps.setLong(3, evidenceId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update EVIDENCE_DOCUMENT verification: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean softDelete(Connection conn, long evidenceId) {
        String sql = "UPDATE EVIDENCE_DOCUMENT SET lifecycle_status = 'DELETED' WHERE evidence_id = ? AND lifecycle_status <> 'DELETED'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, evidenceId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to delete EVIDENCE_DOCUMENT: " + e.getMessage(), e);
        }
    }

    private EvidenceDocument mapRow(ResultSet rs) throws SQLException {
        EvidenceDocument d = new EvidenceDocument();
        d.setEvidenceId(rs.getLong("evidence_id"));
        d.setDocumentPurpose(rs.getString("document_purpose"));
        long invId = rs.getLong("investigation_id");
        d.setInvestigationId(rs.wasNull() ? null : invId);
        long exId = rs.getLong("exception_id");
        d.setExceptionId(rs.wasNull() ? null : exId);
        long repId = rs.getLong("report_id");
        d.setReportId(rs.wasNull() ? null : repId);
        long qId = rs.getLong("query_id");
        d.setQueryId(rs.wasNull() ? null : qId);
        long rrId = rs.getLong("report_request_id");
        d.setReportRequestId(rs.wasNull() ? null : rrId);
        d.setDocumentName(rs.getString("document_name"));
        d.setDocumentType(rs.getString("document_type"));
        d.setVersionNo(rs.getInt("version_no"));
        d.setChecksum(rs.getString("checksum"));
        d.setMimeType(rs.getString("mime_type"));
        long fz = rs.getLong("file_size");
        d.setFileSize(rs.wasNull() ? null : fz);
        d.setAccessClassification(rs.getString("access_classification"));
        d.setStorageBucket(rs.getString("storage_bucket"));
        d.setFilePath(rs.getString("file_path"));
        d.setStorageKey(rs.getString("storage_key"));
        d.setLifecycleStatus(rs.getString("lifecycle_status"));
        d.setUploadedBy(rs.getLong("uploaded_by"));
        d.setUploadedAt(rs.getObject("uploaded_at", OffsetDateTime.class));
        d.setVerificationStatus(rs.getString("verification_status"));
        long vBy = rs.getLong("verified_by");
        d.setVerifiedBy(rs.wasNull() ? null : vBy);
        d.setVerifiedAt(rs.getObject("verified_at", OffsetDateTime.class));
        d.setCreatedBy(rs.getString("created_by"));
        d.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        long relEx = rs.getLong("related_exception_id");
        d.setRelatedExceptionId(rs.wasNull() ? null : relEx);
        d.setUploadedByName(rs.getString("uploaded_by_name"));
        d.setVerifiedByName(rs.getString("verified_by_name"));
        return d;
    }
}
