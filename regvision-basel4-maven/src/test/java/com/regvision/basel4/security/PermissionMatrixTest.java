package com.regvision.basel4.security;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PermissionMatrixTest {
    @Test
    void enforcesLeastPrivilegeAcrossRoles() {
        assertTrue(PermissionMatrix.hasPermission("superadmin", "manage-user", PermissionMatrix.Action.CREATE));
        assertFalse(PermissionMatrix.hasPermission("auditor", "manage-user", PermissionMatrix.Action.READ));
        assertTrue(PermissionMatrix.hasPermission("doa", "file-upload", PermissionMatrix.Action.CREATE));
        assertFalse(PermissionMatrix.hasPermission("doa", "reporting-readiness", PermissionMatrix.Action.UPDATE));
        assertTrue(PermissionMatrix.hasPermission("rr", "raise-query", PermissionMatrix.Action.CREATE));
        assertFalse(PermissionMatrix.hasPermission("rr", "manage-reports", PermissionMatrix.Action.UPDATE));
    }
}
