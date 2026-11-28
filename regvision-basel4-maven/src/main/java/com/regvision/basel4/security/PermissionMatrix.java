package com.regvision.basel4.security;

import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Server-side Role-Based Access Control (RBAC) matrix matching BRD roles and UI permissions.
 */
public final class PermissionMatrix {
    public enum Action {
        READ, CREATE, UPDATE
    }

    private static final Map<String, Map<String, Set<Action>>> MATRIX = new HashMap<>();

    static {
        // Super Admin
        grant("superadmin", "dashboard", Action.READ);
        grant("superadmin", "manage-role", Action.READ, Action.UPDATE);
        grant("superadmin", "manage-user", Action.READ, Action.CREATE, Action.UPDATE);
        grant("superadmin", "module", Action.READ, Action.CREATE, Action.UPDATE);
        grant("superadmin", "system-configuration", Action.READ, Action.CREATE, Action.UPDATE);
        grant("superadmin", "audit-trail", Action.READ);

        // Data Operations Analyst
        grant("doa", "dashboard", Action.READ);
        grant("doa", "data-ingestion", Action.READ, Action.CREATE, Action.UPDATE);
        grant("doa", "feed-management", Action.READ, Action.CREATE, Action.UPDATE);
        grant("doa", "scheduled-ingestion", Action.READ, Action.CREATE, Action.UPDATE);
        grant("doa", "file-upload", Action.READ, Action.CREATE);
        grant("doa", "feed-monitoring", Action.READ, Action.CREATE, Action.UPDATE);
        grant("doa", "feed-dashboard", Action.READ);

        // Data Quality Analyst
        grant("dqa", "dashboard", Action.READ);
        grant("dqa", "operations-center", Action.READ);
        grant("dqa", "file-intake-center", Action.READ, Action.CREATE, Action.UPDATE);
        grant("dqa", "validation-results", Action.READ);
        grant("dqa", "issue-workbench", Action.READ, Action.CREATE, Action.UPDATE);
        grant("dqa", "revalidation-center", Action.READ, Action.CREATE, Action.UPDATE);
        grant("dqa", "reporting-readiness", Action.READ, Action.CREATE, Action.UPDATE);

        // Regulatory Reporting Analyst
        grant("rra", "dashboard", Action.READ);
        grant("rra", "rwa-calculation", Action.READ);
        grant("rra", "liquidity-calculation", Action.READ);
        grant("rra", "capital-calculation", Action.READ);
        grant("rra", "leverage-calculation", Action.READ);
        grant("rra", "calculation-repository", Action.READ);
        grant("rra", "generate-report", Action.READ, Action.CREATE, Action.UPDATE);

        // Risk Analyst
        grant("risk", "dashboard", Action.READ);
        grant("risk", "rwa-calculation", Action.READ, Action.CREATE, Action.UPDATE);
        grant("risk", "liquidity-calculation", Action.READ, Action.CREATE, Action.UPDATE);
        grant("risk", "capital-calculation", Action.READ, Action.CREATE, Action.UPDATE);
        grant("risk", "leverage-calculation", Action.READ, Action.CREATE, Action.UPDATE);
        grant("risk", "calculation-repository", Action.READ, Action.UPDATE);
        grant("risk", "risk-reconciliation", Action.READ, Action.CREATE, Action.UPDATE);
        grant("risk", "variance-analysis", Action.READ, Action.CREATE);
        grant("risk", "exception-management", Action.READ, Action.CREATE, Action.UPDATE);
        grant("risk", "investigation", Action.READ, Action.CREATE, Action.UPDATE);
        grant("risk", "evidence-repository", Action.READ, Action.CREATE, Action.UPDATE);
        grant("risk", "approval-closure", Action.READ, Action.CREATE, Action.UPDATE);
        grant("risk", "reconciliation-audit-logs", Action.READ);
        grant("risk", "reporting-dashboard", Action.READ);

        // Finance Approver
        grant("finance", "dashboard", Action.READ);
        grant("finance", "rwa-calculation", Action.READ);
        grant("finance", "liquidity-calculation", Action.READ);
        grant("finance", "capital-calculation", Action.READ);
        grant("finance", "leverage-calculation", Action.READ);
        grant("finance", "calculation-repository", Action.READ);
        grant("finance", "reporting-dashboard", Action.READ);
        grant("finance", "manage-reports", Action.READ, Action.UPDATE);
        grant("finance", "view-reports", Action.READ);

        // Compliance Officer
        grant("compliance", "dashboard", Action.READ);
        grant("compliance", "rwa-calculation", Action.READ);
        grant("compliance", "liquidity-calculation", Action.READ);
        grant("compliance", "capital-calculation", Action.READ);
        grant("compliance", "leverage-calculation", Action.READ);
        grant("compliance", "calculation-repository", Action.READ);
        grant("compliance", "reporting-dashboard", Action.READ);
        grant("compliance", "manage-reports", Action.READ, Action.UPDATE);
        grant("compliance", "view-reports", Action.READ);

        // Senior Manager
        grant("manager", "dashboard", Action.READ);
        grant("manager", "rwa-calculation", Action.READ);
        grant("manager", "liquidity-calculation", Action.READ);
        grant("manager", "capital-calculation", Action.READ);
        grant("manager", "leverage-calculation", Action.READ);
        grant("manager", "calculation-repository", Action.READ);
        grant("manager", "reporting-dashboard", Action.READ);
        grant("manager", "manage-reports", Action.READ, Action.UPDATE);
        grant("manager", "view-reports", Action.READ);
        grant("manager", "manage-query", Action.READ, Action.UPDATE);

        // Regulatory Admin
        grant("regulatoryAdmin", "dashboard", Action.READ);
        grant("regulatoryAdmin", "report-templates", Action.READ, Action.CREATE, Action.UPDATE);
        grant("regulatoryAdmin", "reporting-calendar", Action.READ, Action.CREATE, Action.UPDATE);
        grant("regulatoryAdmin", "manage-reports", Action.READ, Action.UPDATE);

        // Regulatory Reviewer (Supervisory Regulator Portal access)
        grant("rr", "dashboard", Action.READ);
        grant("rr", "rwa-calculation", Action.READ);
        grant("rr", "liquidity-calculation", Action.READ);
        grant("rr", "capital-calculation", Action.READ);
        grant("rr", "leverage-calculation", Action.READ);
        grant("rr", "calculation-repository", Action.READ);
        grant("rr", "manage-reports", Action.READ);
        grant("rr", "view-reports", Action.READ);
        grant("rr", "raise-query", Action.READ, Action.CREATE, Action.UPDATE);
        grant("rr", "manage-query", Action.READ, Action.UPDATE);

        // Auditor
        grant("auditor", "dashboard", Action.READ);
        grant("auditor", "audit-trail", Action.READ);
        grant("auditor", "rwa-calculation", Action.READ);
        grant("auditor", "liquidity-calculation", Action.READ);
        grant("auditor", "capital-calculation", Action.READ);
        grant("auditor", "leverage-calculation", Action.READ);
        grant("auditor", "calculation-repository", Action.READ);
        grant("auditor", "view-reports", Action.READ);
    }

    private PermissionMatrix() {
    }

    private static void grant(String role, String page, Action... actions) {
        Map<String, Set<Action>> rolePages = MATRIX.computeIfAbsent(role, k -> new HashMap<>());
        EnumSet<Action> set = EnumSet.noneOf(Action.class);
        Collections.addAll(set, actions);
        rolePages.put(page, Collections.unmodifiableSet(set));
    }

    public static boolean hasPermission(String roleCode, String resource, Action action) {
        if (roleCode == null || resource == null || action == null) {
            return false;
        }
        Map<String, Set<Action>> rolePages = MATRIX.get(roleCode);
        if (rolePages == null) {
            return false;
        }
        Set<Action> allowed = rolePages.get(resource);
        return allowed != null && allowed.contains(action);
    }
}
