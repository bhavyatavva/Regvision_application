package com.regvision.basel4.reconciliation.dao;

import com.regvision.basel4.reconciliation.entity.EvidenceDocument;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface EvidenceDocumentDAO {
    EvidenceDocument createForInvestigation(Connection conn, EvidenceDocument doc);
    EvidenceDocument createForQuery(Connection conn, EvidenceDocument doc);
    List<EvidenceDocument> findAllActive(String status, String search);
    List<EvidenceDocument> findActiveByInvestigationId(long investigationId);
    List<EvidenceDocument> findActiveByQueryId(long queryId);
    Optional<EvidenceDocument> findById(long evidenceId);
    boolean updateVerification(Connection conn, long evidenceId, String verificationStatus, long verifiedBy);
    boolean softDelete(Connection conn, long evidenceId);
}
