/* =========================================================
   BASELTRACK - NAVIGATION & MODULE MANAGEMENT

   * MODULE_CATALOG  - the single list of modules and their pages.
                       The sidebar is generated from it, filtered by
                       the signed-in role (permissions.js).
   * MODULES         - how each page is loaded (folder / template).
   * Module HTML is fetched over HTTP; when the workspace is opened
     straight from disk (file://) browsers block fetch(), so the
     pre-built js/module-bundle.js is used instead.
   ========================================================= */

(function () {
  "use strict";

  /* =====================================================
       ICONS (inline SVG, no external font needed)
       ===================================================== */

  function svg(inner) {
    return (
      '<svg class="nav-svg" viewBox="0 0 24 24" width="18" height="18" fill="none" ' +
      'stroke="currentColor" stroke-width="1.8" stroke-linecap="round" ' +
      'stroke-linejoin="round" aria-hidden="true">' +
      inner +
      "</svg>"
    );
  }

  const ICONS = {
    dashboard: svg('<rect x="3" y="3" width="7" height="9" rx="1.5"/><rect x="14" y="3" width="7" height="5" rx="1.5"/><rect x="14" y="12" width="7" height="9" rx="1.5"/><rect x="3" y="16" width="7" height="5" rx="1.5"/>'),
    users: svg('<circle cx="9" cy="8" r="3.5"/><path d="M2.5 20c0-3.6 2.9-6 6.5-6s6.5 2.4 6.5 6"/><path d="M16 4.6a3.5 3.5 0 0 1 0 6.8"/><path d="M18 14.3c2.2.7 3.5 2.6 3.5 5.7"/>'),
    config: svg('<circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.9l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.9-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.9.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.9 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.9l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.9.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.9-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.9V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z"/>'),
    ingest: svg('<path d="M12 3v12"/><path d="m7 10 5 5 5-5"/><path d="M4 17v2a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-2"/>'),
    quality: svg('<path d="M12 3 4 6v5c0 4.7 3.2 8.4 8 10 4.8-1.6 8-5.3 8-10V6z"/><path d="m8.5 12 2.5 2.5 4.5-5"/>'),
    calc: svg('<rect x="5" y="3" width="14" height="18" rx="2"/><path d="M8.5 7.5h7"/><path d="M8.5 12h.01M12 12h.01M15.5 12h.01M8.5 16h.01M12 16h.01M15.5 16h.01"/>'),
    recon: svg('<path d="M4 8h13l-3-3"/><path d="M20 16H7l3 3"/>'),
    report: svg('<path d="M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z"/><path d="M14 3v5h5"/><path d="M9 13h6M9 17h4"/>'),
    query: svg('<path d="M21 12a8 8 0 0 1-11.6 7.1L4 20l1-4.6A8 8 0 1 1 21 12z"/><path d="M9.5 9.5a2.5 2.5 0 1 1 3.5 2.3c-.6.3-1 .8-1 1.4"/><path d="M12 16.5h.01"/>'),
  };

  /* =====================================================
       MODULE CATALOG  (module -> pages)
       Page ids must match permissions.js.
       ===================================================== */

  const MODULE_CATALOG = [
    {
      id: "user-access",
      label: "User & Access Management",
      icon: "users",
      pages: [
        { id: "manage-role", label: "Manage Role", title: "Manage Roles", description: "View and manage application roles." },
        { id: "manage-user", label: "Manage User", title: "Manage Users", description: "Manage application users and their access." },
      ],
    },
    {
      id: "configuration",
      label: "Configuration Management",
      icon: "config",
      pages: [
        { id: "module", label: "Module", title: "Module Management", description: "Manage application modules." },
        { id: "report-templates", label: "Report Templates", title: "Report Templates", description: "Manage regulatory report templates." },
        { id: "reporting-calendar", label: "Reporting Calendar", title: "Reporting Calendar", description: "Manage regulatory reporting schedules." },
        { id: "system-configuration", label: "System Configuration", title: "System Configuration", description: "Manage application configuration." },
        { id: "audit-trail", label: "Audit Trail", title: "Audit Trail", description: "Review application audit records." },
      ],
    },
    {
      id: "data-ingestion",
      label: "Data Ingestion",
      icon: "ingest",
      pages: [
        { id: "data-ingestion", label: "Source System Registration", title: "Source System Registration", description: "Register and maintain systems that provide regulatory reporting data." },
        { id: "feed-management", label: "Data Feed Management", title: "Data Feed Management", description: "Configure data feeds, source mapping, formats and ingestion frequency." },
        { id: "scheduled-ingestion", label: "Scheduled Ingestion", title: "Scheduled Ingestion", description: "Manage planned execution schedules for automated data collection." },
        { id: "file-upload", label: "File Upload / API Integration", title: "File Upload / API Integration", description: "Import reporting data using supported file formats or configured API connections." },
        { id: "feed-monitoring", label: "Feed Monitoring", title: "Feed Monitoring", description: "Track ingestion execution, record counts, delays and failures." },
        { id: "feed-dashboard", label: "Feed Status Dashboard", title: "Feed Status Dashboard", description: "Consolidated view of ingestion activity and feed execution health." },
      ],
    },
    {
      id: "data-quality",
      label: "Data Quality & Validation",
      icon: "quality",
      pages: [
        { id: "operations-center", label: "Operations Center", title: "Operations Center", description: "Monitor data quality operations." },
        { id: "file-intake-center", label: "File Intake Center", title: "File Intake Center", description: "Register and validate incoming files." },
        { id: "validation-results", label: "Validation Results", title: "Validation Results", description: "Review data validation results." },
        { id: "issue-workbench", label: "Issue Workbench", title: "Issue Workbench", description: "Work through data quality issues." },
        { id: "revalidation-center", label: "Revalidation Center", title: "Revalidation Center", description: "Re-run validation after fixes." },
        { id: "reporting-readiness", label: "Reporting Readiness", title: "Reporting Readiness", description: "Confirm data is ready for reporting." },
      ],
    },
    {
      id: "basel-calculations",
      label: "Basel IV Calculations",
      icon: "calc",
      pages: [
        { id: "rwa-calculation", label: "RWA Calculation", title: "Risk Weighted Assets Calculation", description: "Review risk-weighted asset calculations." },
        { id: "liquidity-calculation", label: "Liquidity Calculation", title: "Liquidity Calculation", description: "Review liquidity calculations." },
        { id: "capital-calculation", label: "Capital Calculation", title: "Capital Calculation", description: "Review capital adequacy calculations." },
        { id: "leverage-calculation", label: "Leverage Calculation", title: "Leverage Calculation", description: "Review leverage ratio calculations." },
        { id: "calculation-repository", label: "Calculation Repository", title: "Calculation Repository", description: "View stored calculation records." },
      ],
    },
    {
      id: "reconciliation",
      label: "Reconciliation",
      icon: "recon",
      pages: [
        { id: "risk-reconciliation", label: "Risk Reconciliation", title: "Risk Reconciliation", description: "Review risk reconciliation activities." },
        { id: "variance-analysis", label: "Variance Analysis", title: "Variance Analysis", description: "Review reporting variances." },
        { id: "exception-management", label: "Exception Management", title: "Exception Management", description: "Manage reconciliation exceptions." },
        { id: "investigation", label: "Investigation", title: "Investigation", description: "Investigate open exceptions." },
        { id: "evidence-repository", label: "Evidence Repository", title: "Evidence Repository", description: "Store and review supporting evidence." },
        { id: "approval-closure", label: "Approval & Closure", title: "Approval and Closure", description: "Approve and close reconciliation items." },
        { id: "reconciliation-audit-logs", label: "Audit Logs", title: "Reconciliation Audit Logs", description: "Review reconciliation audit records." },
      ],
    },
    {
      id: "report-management",
      label: "Report Management",
      icon: "report",
      pages: [
        { id: "generate-report", label: "Generate Report", title: "Generate Report", description: "Prepare regulatory reports." },
        { id: "reporting-dashboard", label: "Reporting Dashboard", title: "Reporting Dashboard", description: "Monitor regulatory reporting progress." },
        { id: "manage-reports", label: "Manage Report", title: "Manage Reports", description: "Review and manage regulatory reports." },
        { id: "view-reports", label: "View Reports", title: "View Reports", description: "View submitted regulatory reports." },
      ],
    },
    {
      id: "query-management",
      label: "Query Management",
      icon: "query",
      pages: [
        { id: "raise-query", label: "Raise Query", title: "Raise Query", description: "Raise queries related to regulatory reports." },
        { id: "manage-query", label: "Manage Query", title: "Manage Queries", description: "Review and manage reporting queries." },
      ],
    },
  ];

  const PAGE_META = {
    dashboard: { title: "Dashboard", description: "Overview of your BaselTrack workspace.", label: "Dashboard", module: null },
  };
  MODULE_CATALOG.forEach(function (mod) {
    mod.pages.forEach(function (page) {
      PAGE_META[page.id] = {
        title: page.title,
        description: page.description,
        label: page.label,
        module: mod.label,
      };
    });
  });

  /* =====================================================
       MODULE LOADING REGISTRY
       folder   -> modules/.../<name>.html + .css + .js
       template -> <template id="..."> inside workspace.html
       ===================================================== */

  const DATA_INGESTION_FOLDER = "modules/data-ingestion/data-ingestion/data-ingestion";

  const MODULES = {
    "manage-role": { folder: "modules/user-access/manage-roles/manage-roles", init: "initManageRolesModule" },
    "manage-user": { folder: "modules/user-access/manage-users/manage-users", init: "initManageUsersModule" },

    module: { folder: "modules/configuration/module-management/module-management", init: "initManageModulesModule" },
    "report-templates": { folder: "modules/configuration/report-templates/report-templates", init: "initManageReportTemplatesModule" },
    "reporting-calendar": { folder: "modules/configuration/reporting-calendar/reporting-calendar", init: "initReportingCalendarModule" },
    "system-configuration": { folder: "modules/configuration/system-configuration/system-configuration", init: "initSystemConfigurationModule" },
    "audit-trail": { folder: "modules/configuration/audit-trail/audit-trail", init: "initAuditTrailModule" },

    "data-ingestion": { folder: DATA_INGESTION_FOLDER, init: "initDataIngestionModule", section: "source-registration" },
    "feed-management": { folder: DATA_INGESTION_FOLDER, init: "initDataIngestionModule", section: "feed-management" },
    "scheduled-ingestion": { folder: DATA_INGESTION_FOLDER, init: "initDataIngestionModule", section: "scheduled-ingestion" },
    "file-upload": { folder: DATA_INGESTION_FOLDER, init: "initDataIngestionModule", section: "file-upload" },
    "feed-monitoring": { folder: DATA_INGESTION_FOLDER, init: "initDataIngestionModule", section: "feed-monitoring" },
    "feed-dashboard": { folder: DATA_INGESTION_FOLDER, init: "initDataIngestionModule", section: "feed-dashboard" },

    "operations-center": { folder: "modules/data-quality/operations-center/operations-center", init: "initOperationsCenterModule" },
    "file-intake-center": { folder: "modules/data-quality/file-intake-center/file-intake-center", init: "initFileIntakeModule" },
    "validation-results": { folder: "modules/data-quality/validation-results/validation-results", init: "initValidationResultsModule" },
    "issue-workbench": { folder: "modules/data-quality/issue-workbench/issue-workbench", init: "initIssueWorkbenchModule" },
    "revalidation-center": { folder: "modules/data-quality/revalidation-center/revalidation-center", init: "initRevalidationCenterModule" },
    "reporting-readiness": { folder: "modules/data-quality/reporting-readiness/reporting-readiness", init: "initReportingReadinessModule" },

    "rwa-calculation": { folder: "modules/basel-calculations/rwa-calculation/rwa-calculation", init: "initRWACalculationModule" },
    "liquidity-calculation": { folder: "modules/basel-calculations/liquidity-calculation/liquidity-calculation", init: "initLiquidityCalculationModule" },
    "capital-calculation": { folder: "modules/basel-calculations/capital-calculation/capital-calculation", init: "initCapitalCalculationModule" },
    "leverage-calculation": { folder: "modules/basel-calculations/leverage-calculation/leverage-calculation", init: "initLeverageCalculationModule" },
    "calculation-repository": { folder: "modules/basel-calculations/calculation-repository/calculation-repository", init: "initCalculationRepositoryModule" },

    "risk-reconciliation": { folder: "modules/reconciliation/risk-reconciliation/risk-reconciliation", init: "initRiskReconciliationModule" },
    "variance-analysis": { folder: "modules/reconciliation/variance-analysis/variance-analysis", init: "initVarianceAnalysisModule" },
    "exception-management": { template: "exceptionManagementTemplate", assets: "modules/reconciliation/exception-management/exception-management", init: "initExceptionManagementModule" },
    investigation: { template: "investigationTemplate", assets: "modules/reconciliation/investigation/investigation", init: "initInvestigationModule" },
    "evidence-repository": { template: "evidenceRepositoryTemplate", assets: "modules/reconciliation/evidence-repository/evidence-repository", init: "initEvidenceRepositoryModule" },
    "approval-closure": { template: "approvalClosureTemplate", assets: "modules/reconciliation/approval-closure/approval-closure", init: "initApprovalClosureModule" },
    "reconciliation-audit-logs": { template: "reconciliationAuditLogsTemplate", assets: "modules/reconciliation/reconciliation-audit-logs/reconciliation-audit-logs", init: "initReconciliationAuditLogsModule" },

    /* template + assets: markup comes from the <template> in workspace.html,
       the folder only supplies the module's CSS and JS. */
    "generate-report": { template: "generateReportsTemplate", init: "initGenerateReportsModule" },
    "reporting-dashboard": { folder: "modules/workflow-management/workflow-dashboard/workflow-dashboard", init: "initWorkflowModule" },
    "manage-reports": { folder: "modules/workflow-management/manage-reports/manage-reports", init: "initManageReportsModule", section: "manage-reports" },
    "view-reports": { folder: "modules/workflow-management/manage-reports/manage-reports", init: "initManageReportsModule", section: "view-reports" },

    "raise-query": { template: "raiseQueryTemplate", init: "initRaiseQueryModule" },
    "manage-query": { template: "manageQueryTemplate", init: "initManageQueryModule" },
  };

  /* =====================================================
       CURRENT ROLE / ACCESS
       ===================================================== */

  function getNavigationRole() {
    if (typeof window.getCurrentRole === "function") {
      return window.getCurrentRole();
    }
    try {
      const user = JSON.parse(localStorage.getItem("baseltrack-user") || "{}");
      return user.role || localStorage.getItem("baseltrack-role") || "";
    } catch (error) {
      return localStorage.getItem("baseltrack-role") || "";
    }
  }

  function canAccessPage(role, page) {
    if (!role || !page) return false;
    if (page === "dashboard") return true;
    if (typeof window.canRead === "function") return window.canRead(role, page);
    console.warn("BaselTrack: canRead() was not found in permissions.js.");
    return false;
  }

  function isNavigationItemVisible(element) {
    if (!element) return false;
    return !element.hidden && getComputedStyle(element).display !== "none";
  }

  /* Pages (in catalog order) the role may open */
  function getAccessiblePageList(role) {
    const list = [];
    MODULE_CATALOG.forEach(function (mod) {
      mod.pages.forEach(function (page) {
        if (canAccessPage(role, page.id)) {
          list.push({ id: page.id, label: page.label, title: page.title, description: page.description, module: mod.label, icon: mod.icon });
        }
      });
    });
    return list;
  }

  /* =====================================================
       SIDEBAR (module based, role filtered)
       ===================================================== */

  function escapeHtml(value) {
    return String(value).replace(/[&<>"']/g, function (c) {
      return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#039;" }[c];
    });
  }

  function renderSidebar(role) {
    const nav = document.getElementById("sidebarNav");
    if (!nav) return;

    let html =
      '<a class="nav-link active" href="#dashboard" data-page="dashboard">' +
      '<span class="nav-icon">' + ICONS.dashboard + "</span><span>Dashboard</span></a>";

    MODULE_CATALOG.forEach(function (mod) {
      const pages = mod.pages.filter(function (page) {
        return canAccessPage(role, page.id);
      });
      if (!pages.length) return;

      html +=
        '<div class="nav-group" data-module="' + mod.id + '">' +
        '<button type="button" class="nav-parent" aria-expanded="false">' +
        '<span class="nav-icon">' + ICONS[mod.icon] + "</span>" +
        "<span>" + escapeHtml(mod.label) + "</span>" +
        '<span class="nav-count">' + pages.length + "</span>" +
        '<span class="nav-chevron" aria-hidden="true">⌄</span></button>' +
        '<div class="submenu">' +
        pages
          .map(function (page) {
            return '<a href="#' + page.id + '" data-page="' + page.id + '">' + escapeHtml(page.label) + "</a>";
          })
          .join("") +
        "</div></div>";
    });

    nav.innerHTML = html;
  }

  function applyRoleNavigation(role) {
    role = role || getNavigationRole();
    if (!role) {
      console.warn("BaselTrack: No current role found.");
      return;
    }

    const nav = document.getElementById("sidebarNav");
    if (nav && nav.dataset.role !== role) {
      renderSidebar(role);
      nav.dataset.role = role;
    }

    document.querySelectorAll("[data-quick-page]").forEach(function (button) {
      button.hidden = !canAccessPage(role, button.dataset.quickPage);
    });

    /* Manage Profile / Change Password / Notifications are open to every role */
    let profileAllowed = true;
    if (window.PROFILE_PERMISSIONS && window.PROFILE_PERMISSIONS[role]) {
      const permission = window.PROFILE_PERMISSIONS[role];
      profileAllowed = permission.profile === true || permission.password === true || permission.notifications === true;
    }
    document.querySelectorAll("[data-profile-action]").forEach(function (action) {
      action.hidden = !profileAllowed;
    });
    const notificationToggle = document.getElementById("notificationToggle");
    if (notificationToggle) notificationToggle.hidden = !profileAllowed;
  }

  /* =====================================================
       MODULE HTML LOADING
       ===================================================== */

  let renderToken = 0;
  const loadedScripts = {};

  function loadCssOnce(href) {
    if (document.querySelector('link[data-module-css="' + href + '"]')) return;
    const link = document.createElement("link");
    link.rel = "stylesheet";
    link.href = href;
    link.dataset.moduleCss = href;
    document.head.appendChild(link);
  }

  function loadScriptOnce(src) {
    return new Promise(function (resolve, reject) {
      if (loadedScripts[src]) return resolve();
      const script = document.createElement("script");
      script.src = src;
      script.onload = function () {
        loadedScripts[src] = true;
        resolve();
      };
      script.onerror = function () {
        reject(new Error("Could not load " + src));
      };
      document.body.appendChild(script);
    });
  }

  /* HTTP first; the bundle covers file:// and failed fetches */
  async function fetchModuleHtml(path) {
    const bundle = window.__BT_MODULE_HTML || {};
    if (location.protocol === "file:" && typeof bundle[path] === "string") {
      return bundle[path];
    }
    try {
      const response = await fetch(path, { cache: "no-cache" });
      if (response.ok) return await response.text();
    } catch (error) {
      /* fall through to the bundle */
    }
    if (typeof bundle[path] === "string") return bundle[path];
    throw new Error(
      path + " could not be loaded. Run the workspace from a local server (see README) or rebuild js/module-bundle.js.",
    );
  }

  async function loadExternalModule(config) {
    loadCssOnce(config.folder + ".css");
    const html = await fetchModuleHtml(config.folder + ".html");
    await loadScriptOnce(config.folder + ".js");
    return html;
  }

  let dashboardLoaded = false;

  async function ensureDashboard(dashboardView) {
    if (dashboardLoaded) {
      if (typeof window.initDashboardModule === "function") window.initDashboardModule(true);
      return;
    }
    const base = "modules/dashboard/dashboard";
    loadCssOnce(base + ".css");
    dashboardView.innerHTML = await fetchModuleHtml(base + ".html");
    await loadScriptOnce(base + ".js");
    dashboardLoaded = true;
    if (typeof window.initDashboardModule === "function") window.initDashboardModule(true);
    applyRoleNavigation();
  }

  function showError(container, title, message) {
    container.innerHTML =
      '<div class="mr-panel module-error" style="padding:30px;"><h3>' +
      escapeHtml(title) +
      "</h3><p>" +
      escapeHtml(message) +
      "</p></div>";
  }

  function mountTemplate(moduleView, moduleConfig) {
    const template = document.getElementById(moduleConfig.template);

    if (!template) {
      showError(moduleView, "Template Not Found", moduleConfig.template + " element is missing from workspace.html.");
      return;
    }

    moduleView.innerHTML = "";
    moduleView.appendChild(template.content.cloneNode(true));

    if (typeof window[moduleConfig.init] === "function") {
      window[moduleConfig.init]();
    } else {
      console.error("BaselTrack: " + moduleConfig.init + "() was not found.");
    }
  }

  function renderWorkspaceModule(pageId) {
    const token = ++renderToken;
    const dashboardView = document.getElementById("dashboardView");
    const moduleView = document.getElementById("moduleView");

    if (!dashboardView || !moduleView) {
      console.error("BaselTrack: dashboardView or moduleView was not found.");
      return;
    }

    if (pageId === "dashboard") {
      moduleView.hidden = true;
      moduleView.innerHTML = "";
      dashboardView.hidden = false;
      ensureDashboard(dashboardView).catch(function (error) {
        console.error("BaselTrack:", error);
        showError(dashboardView, "Dashboard failed to load", error.message);
      });
      return;
    }

    dashboardView.hidden = true;
    moduleView.hidden = false;

    if (!canAccessPage(getNavigationRole(), pageId)) {
      moduleView.innerHTML =
        '<div class="mr-panel" style="padding:30px;"><div class="mr-empty">' +
        '<i class="fa-solid fa-lock"></i><strong>Access Restricted</strong>' +
        "<span>You do not have permission to access this module.</span></div></div>";
      return;
    }

    const moduleConfig = MODULES[pageId];

    if (
      moduleConfig &&
      moduleConfig.folder === DATA_INGESTION_FOLDER &&
      document.getElementById("dataIngestionApp") &&
      typeof window.initDataIngestionModule === "function"
    ) {
      window.initDataIngestionModule(moduleConfig.section);
      return;
    }

    if (moduleConfig && moduleConfig.folder) {
      moduleView.innerHTML = '<p class="module-loading" style="padding:30px">Loading...</p>';

      loadExternalModule(moduleConfig)
        .then(function (html) {
          if (token !== renderToken) return; /* user already navigated away */
          moduleView.innerHTML = html;
          if (typeof window[moduleConfig.init] === "function") {
            window[moduleConfig.init](moduleConfig.section);
          } else {
            console.error("BaselTrack: " + moduleConfig.init + "() was not found.");
          }
        })
        .catch(function (error) {
          if (token !== renderToken) return;
          console.error("BaselTrack:", error);
          showError(moduleView, "Module failed to load", error.message);
        });
      return;
    }

    if (moduleConfig && moduleConfig.template) {
      if (moduleConfig.assets) {
        moduleView.innerHTML = '<p class="module-loading" style="padding:30px">Loading...</p>';
        loadCssOnce(moduleConfig.assets + ".css");
        loadScriptOnce(moduleConfig.assets + ".js")
          .then(function () {
            if (token === renderToken) mountTemplate(moduleView, moduleConfig);
          })
          .catch(function (error) {
            if (token !== renderToken) return;
            console.error("BaselTrack:", error);
            showError(moduleView, "Module failed to load", error.message);
          });
        return;
      }
      mountTemplate(moduleView, moduleConfig);
      return;
    }

    const pageName = (PAGE_META[pageId] && PAGE_META[pageId].title) || "Application Module";

    moduleView.innerHTML =
      '<div class="mr-panel" style="padding:30px;"><div class="mr-panel-heading"><div><h3>' +
      escapeHtml(pageName) +
      "</h3><p>This module is currently under development.</p></div></div>" +
      '<div class="mr-empty"><i class="fa-solid fa-screwdriver-wrench"></i>' +
      "<strong>Module Under Development</strong><span>The " +
      escapeHtml(pageName) +
      " module will be available in a future BaselTrack update.</span></div></div>";
  }

  /* =====================================================
       PUBLIC API
       ===================================================== */

  window.BT_NAV = {
    MODULE_CATALOG: MODULE_CATALOG,
    PAGE_META: PAGE_META,
    getAccessiblePageList: getAccessiblePageList,
    ICONS: ICONS,
  };
  window.applyRoleNavigation = applyRoleNavigation;
  window.canAccessPage = canAccessPage;
  window.isNavigationItemVisible = isNavigationItemVisible;
  window.renderWorkspaceModule = renderWorkspaceModule;
})();
