package com.regvision.basel4.reporting;

import com.regvision.basel4.common.util.ChecksumUtil;
import com.regvision.basel4.reporting.entity.Report;
import com.regvision.basel4.security.PermissionMatrix;
import com.regvision.basel4.workflow.entity.WorkflowStageMaster;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkflowSequentialApprovalAndReportTest {

    @Test
    void validatesReportMetadataAndExportSha256Checksum() {
        Report report = new Report();
        report.setReportCode("REP-2026-001");
        report.setReportVersion(1);
        report.setReportStatus("GENERATED");
        report.setBankName("RegVision Global Bank");
        report.setReportingPeriod("Oct-2026");

        byte[] exportBytes = (report.getReportCode() + ",RegVision Global Bank,Oct-2026").getBytes(StandardCharsets.UTF_8);
        String checksum = ChecksumUtil.sha256Hex(exportBytes);

        assertEquals("GENERATED", report.getReportStatus());
        assertEquals(64, checksum.length());
        assertEquals(checksum, ChecksumUtil.sha256Hex(exportBytes));
    }

    @Test
    void enforcesMakerCheckerWorkflowAndRegulatorPortalPermissions() {
        WorkflowStageMaster finStage = new WorkflowStageMaster();
        finStage.setStageOrder(2);
        finStage.setStageName("Finance Certification");
        finStage.setRoleCode("finance");

        assertEquals(2, finStage.getStageOrder());

        // RRA generates & submits reports
        assertTrue(PermissionMatrix.hasPermission("rra", "generate-report", PermissionMatrix.Action.CREATE));
        assertTrue(PermissionMatrix.hasPermission("rra", "generate-report", PermissionMatrix.Action.UPDATE));
        assertFalse(PermissionMatrix.hasPermission("rra", "manage-reports", PermissionMatrix.Action.UPDATE));

        // Finance / Compliance / Manager approve reports
        assertTrue(PermissionMatrix.hasPermission("finance", "manage-reports", PermissionMatrix.Action.UPDATE));
        assertTrue(PermissionMatrix.hasPermission("compliance", "manage-reports", PermissionMatrix.Action.UPDATE));
        assertTrue(PermissionMatrix.hasPermission("manager", "manage-reports", PermissionMatrix.Action.UPDATE));
        assertTrue(PermissionMatrix.hasPermission("manager", "manage-query", PermissionMatrix.Action.UPDATE));

        // Regulatory Reviewer views published reports and raises/manages supervisory queries
        assertTrue(PermissionMatrix.hasPermission("rr", "view-reports", PermissionMatrix.Action.READ));
        assertTrue(PermissionMatrix.hasPermission("rr", "raise-query", PermissionMatrix.Action.CREATE));
        assertFalse(PermissionMatrix.hasPermission("rr", "manage-reports", PermissionMatrix.Action.UPDATE));
        assertFalse(PermissionMatrix.hasPermission("rr", "generate-report", PermissionMatrix.Action.CREATE));

        // Auditor has read-only access to view reports & audit trail
        assertTrue(PermissionMatrix.hasPermission("auditor", "view-reports", PermissionMatrix.Action.READ));
        assertTrue(PermissionMatrix.hasPermission("auditor", "audit-trail", PermissionMatrix.Action.READ));
        assertFalse(PermissionMatrix.hasPermission("auditor", "raise-query", PermissionMatrix.Action.CREATE));
    }
}
