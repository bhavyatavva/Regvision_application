package com.regvision.basel4.reconciliation;

import com.regvision.basel4.reconciliation.entity.EvidenceDocument;
import com.regvision.basel4.reconciliation.entity.ExceptionMaster;
import com.regvision.basel4.security.PermissionMatrix;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReconciliationApprovalClosureTest {

    private static final Set<String> VALID_EVIDENCE_PURPOSES = Set.of(
        "REGULATORY_SUPPORTING",
        "SUBMISSION_PACKAGE",
        "CONTROL_ATTESTATION",
        "EVIDENCE"
    );

    @Test
    void calculatesVariancePercentageAndSeverityThreshold() {
        BigDecimal current = new BigDecimal("1125000.00");
        BigDecimal previous = new BigDecimal("1000000.00");
        BigDecimal variancePct = current.subtract(previous)
            .divide(previous, 4, RoundingMode.HALF_UP)
            .multiply(new BigDecimal("100"))
            .setScale(2, RoundingMode.HALF_UP);

        ExceptionMaster ex = new ExceptionMaster();
        ex.setMetricName("Total RWA");
        ex.setRiskCategory("RWA");
        ex.setVariancePercentage(variancePct);
        ex.setSeverity(variancePct.abs().compareTo(new BigDecimal("10.00")) >= 0 ? "HIGH" : "MEDIUM");
        ex.setStatus("OPEN");

        assertEquals(new BigDecimal("12.50"), ex.getVariancePercentage());
        assertEquals("HIGH", ex.getSeverity());
    }

    @Test
    void enforcesAllowedEvidenceDocumentPurposesAndReconPermissions() {
        EvidenceDocument doc = new EvidenceDocument();
        doc.setDocumentName("gl_tieout_support.pdf");
        doc.setDocumentPurpose("REGULATORY_SUPPORTING");

        assertTrue(VALID_EVIDENCE_PURPOSES.contains(doc.getDocumentPurpose()));
        assertTrue(PermissionMatrix.hasPermission("risk", "risk-reconciliation", PermissionMatrix.Action.CREATE));
        assertTrue(PermissionMatrix.hasPermission("risk", "approval-closure", PermissionMatrix.Action.UPDATE));
        assertTrue(PermissionMatrix.hasPermission("risk", "evidence-repository", PermissionMatrix.Action.CREATE));
        assertFalse(PermissionMatrix.hasPermission("dqa", "approval-closure", PermissionMatrix.Action.CREATE));
        assertFalse(PermissionMatrix.hasPermission("auditor", "exception-management", PermissionMatrix.Action.UPDATE));
    }
}
