package com.regvision.basel4.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Batch2PermissionMatrixTest {

    @Test
    void superAdminHasConfigurationAccessOnly() {
        assertTrue(PermissionMatrix.hasPermission("superadmin", "module", PermissionMatrix.Action.UPDATE));
        assertTrue(PermissionMatrix.hasPermission("superadmin", "system-configuration", PermissionMatrix.Action.CREATE));
        assertFalse(PermissionMatrix.hasPermission("superadmin", "report-templates", PermissionMatrix.Action.CREATE));
        assertFalse(PermissionMatrix.hasPermission("superadmin", "file-intake-center", PermissionMatrix.Action.CREATE));
    }

    @Test
    void regulatoryAdminManagesTemplatesAndCalendar() {
        assertTrue(PermissionMatrix.hasPermission("regulatoryAdmin", "report-templates", PermissionMatrix.Action.CREATE));
        assertTrue(PermissionMatrix.hasPermission("regulatoryAdmin", "report-templates", PermissionMatrix.Action.UPDATE));
        assertTrue(PermissionMatrix.hasPermission("regulatoryAdmin", "reporting-calendar", PermissionMatrix.Action.CREATE));
        assertFalse(PermissionMatrix.hasPermission("regulatoryAdmin", "system-configuration", PermissionMatrix.Action.UPDATE));
    }

    @Test
    void doaAndDqaSeparationOfDutiesEnforced() {
        assertTrue(PermissionMatrix.hasPermission("doa", "file-upload", PermissionMatrix.Action.CREATE));
        assertTrue(PermissionMatrix.hasPermission("doa", "scheduled-ingestion", PermissionMatrix.Action.CREATE));
        assertTrue(PermissionMatrix.hasPermission("doa", "feed-monitoring", PermissionMatrix.Action.CREATE));
        assertFalse(PermissionMatrix.hasPermission("doa", "reporting-readiness", PermissionMatrix.Action.CREATE));

        assertTrue(PermissionMatrix.hasPermission("dqa", "file-intake-center", PermissionMatrix.Action.CREATE));
        assertTrue(PermissionMatrix.hasPermission("dqa", "revalidation-center", PermissionMatrix.Action.CREATE));
        assertTrue(PermissionMatrix.hasPermission("dqa", "reporting-readiness", PermissionMatrix.Action.CREATE));
        assertFalse(PermissionMatrix.hasPermission("dqa", "file-upload", PermissionMatrix.Action.CREATE));
    }
}
