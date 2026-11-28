(function () {
    "use strict";

    const DEMO_RECORDS = {
        "REP-001": { name: "Capital Adequacy Report", version: "v1", status: "Published" },
        "REP-002": { name: "Liquidity Coverage Report", version: "v2", status: "In Review" },
        "REP-003": { name: "Leverage Ratio Report", version: "v3", status: "Approved" }
    };

    let app;
    let currentSection = "manage-reports";
    let serverReports = [];
    let selectedReport = null;

    function $(id) {
        return app ? app.querySelector("#" + id) : null;
    }

    function isServer() {
        return Boolean(window.BTApi && window.BTApi.isServerMode());
    }

    function notify(message) {
        if (typeof window.showToast === "function") {
            window.showToast(message);
        }
    }

    function escapeHtml(value) {
        return String(value == null ? "" : value).replace(/[&<>"']/g, function (c) {
            return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#039;" }[c];
        });
    }

    function applySectionHeading() {
        if (!app) return;
        const viewOnly = currentSection === "view-reports";
        const h2 = app.querySelector(".mrp-module-header h2");
        const headerDesc = app.querySelector(".mrp-module-header p");
        const crumb = $("mrpBreadcrumbCurrent");
        const pageH1 = app.querySelector(".page-header h1");
        const pageDesc = app.querySelector(".page-header p");

        if (h2) h2.textContent = viewOnly ? "View Reports" : "Manage Reports";
        if (headerDesc) {
            headerDesc.textContent = viewOnly
                ? "Inspect finalized and published Basel IV regulatory reports."
                : "View, search and manage reports, their status and version history.";
        }
        if (crumb) crumb.textContent = viewOnly ? "View Reports" : "Manage Reports";
        if (pageH1) pageH1.textContent = viewOnly ? "Published Regulatory Reports" : "Manage Reports";
        if (pageDesc) {
            pageDesc.textContent = viewOnly
                ? "Supervisory portal view of published Basel IV regulatory filings."
                : "Search reports, review their status and view version history.";
        }
    }

    function configureServerFilters() {
        const statusSel = $("statusFilter");
        if (!statusSel || statusSel.dataset.serverConfigured === "true") return;
        statusSel.dataset.serverConfigured = "true";
        statusSel.innerHTML =
            '<option value="ALL">All Reports</option>' +
            '<option value="GENERATED">Generated</option>' +
            '<option value="IN_REVIEW">In Review</option>' +
            '<option value="REWORK_REQUIRED">Rework Required</option>' +
            '<option value="APPROVED">Approved</option>' +
            '<option value="PUBLISHED">Published</option>' +
            '<option value="ARCHIVED">Archived</option>' +
            '<option value="REJECTED">Rejected</option>';

        const footer = app.querySelector("#reportDetailsPopup .modal-footer");
        if (footer && !$("downloadReportCsv")) {
            footer.innerHTML =
                '<button type="button" class="primary" id="downloadReport">Export PDF</button>' +
                '<button type="button" class="primary" id="downloadReportCsv" style="background:#0f766e;">Export CSV</button>' +
                '<button type="button" class="primary" id="downloadReportJson" style="background:#334155;">Export JSON</button>';
        }
        const modal = app.querySelector("#reportDetailsPopup .modal");
        if (modal && !$("popupReportMetrics") && footer) {
            const extra = document.createElement("div");
            extra.id = "popupReportMetrics";
            extra.style.cssText = "margin:14px 0;max-height:220px;overflow:auto;border:1px solid #e2e8f0;border-radius:8px;padding:10px;background:#f8fafc;font-size:13px;";
            modal.insertBefore(extra, footer);
        }
    }

    async function loadServerReports() {
        configureServerFilters();
        const viewOnly = currentSection === "view-reports";
        const search = ($("reportSearch") ? $("reportSearch").value.trim() : "");
        const status = ($("statusFilter") ? $("statusFilter").value : "ALL");
        const qs = new URLSearchParams();
        if (viewOnly) qs.set("viewOnly", "true");
        if (search) qs.set("search", search);
        if (status && status !== "ALL" && status !== "All Reports") qs.set("status", status);

        const res = await window.BTApi.get("api/reports" + (qs.toString() ? "?" + qs.toString() : ""));
        if (!res || !res.ok || !res.data) {
            notify((res && res.message) || "Unable to load reports.");
            return;
        }

        const summary = res.data.summary || {};
        const cards = app.querySelectorAll(".report-summary .summary-card h2");
        if (cards.length >= 4) {
            cards[0].textContent = String(summary.total ?? 0);
            cards[1].textContent = String(summary.draft ?? 0);
            cards[2].textContent = String(summary.inProgress ?? 0);
            cards[3].textContent = String(summary.published ?? 0);
        }

        serverReports = Array.isArray(res.data.reports) ? res.data.reports : [];
        renderServerTable(serverReports);

        if (serverReports.length) {
            loadReportVersionHistory(serverReports[0].reportId, false);
        } else {
            renderVersionHistory([]);
        }
    }

    function renderServerTable(reports) {
        const tbody = $("reportsTable");
        const noRes = $("noResults");
        if (!tbody) return;

        if (!reports.length) {
            tbody.innerHTML = "";
            if (noRes) noRes.style.display = "block";
            return;
        }
        if (noRes) noRes.style.display = "none";

        const role = typeof window.getCurrentRole === "function" ? window.getCurrentRole() : "";
        const isManageView = currentSection !== "view-reports";
        const canUpdateReports = typeof window.canUpdate === "function"
            ? (window.canUpdate(role, "manage-reports") || window.canUpdate(role, "generate-report"))
            : false;

        tbody.innerHTML = reports.map(function (r) {
            const st = String(r.reportStatus || "");
            let extraBtns = "";
            if (isManageView && canUpdateReports) {
                if (st === "GENERATED" || st === "REWORK_REQUIRED") {
                    extraBtns += '<button type="button" class="view-btn" data-report-action="submit" data-report-id="' + escapeHtml(r.reportId) + '" style="background:#1d4ed8;">Submit</button>';
                } else if (st === "APPROVED") {
                    extraBtns += '<button type="button" class="view-btn" data-report-action="publish" data-report-id="' + escapeHtml(r.reportId) + '" style="background:#0f766e;">Publish</button>';
                } else if (st === "PUBLISHED") {
                    extraBtns += '<button type="button" class="view-btn" data-report-action="archive" data-report-id="' + escapeHtml(r.reportId) + '" style="background:#475569;">Archive</button>';
                }
            }

            return (
                '<tr class="reportRow">' +
                "<td>" + escapeHtml(r.reportCode || ("REP-" + r.reportId)) + "</td>" +
                "<td>" + escapeHtml(r.reportName || "-") + "</td>" +
                "<td>" + escapeHtml(r.versionLabel || ("v" + (r.reportVersion || 1))) + "</td>" +
                "<td>" + escapeHtml(r.statusDisplay || st) + "</td>" +
                "<td>" + escapeHtml(r.updatedAt || r.generatedAt || "-") + "</td>" +
                "<td>" +
                '<div class="action-buttons" style="display:flex;gap:6px;flex-wrap:wrap;">' +
                '<button type="button" class="view-report view-btn" data-report-id="' + escapeHtml(r.reportId) + '">View</button>' +
                extraBtns +
                "</div>" +
                "</td>" +
                "</tr>"
            );
        }).join("");
    }

    function renderVersionHistory(versions) {
        const tbody = app.querySelector(".version-table tbody");
        if (!tbody) return;
        if (!versions || !versions.length) {
            tbody.innerHTML = '<tr><td colspan="5" style="text-align:center;color:#64748b;">No version history available.</td></tr>';
            return;
        }
        tbody.innerHTML = versions.map(function (v) {
            return (
                "<tr>" +
                "<td>" + escapeHtml(v.version || "-") + "</td>" +
                "<td>" + escapeHtml(v.updatedBy || "-") + "</td>" +
                "<td>" + escapeHtml(v.date || "-") + "</td>" +
                "<td>" + escapeHtml(v.reviewStatus || "-") + "</td>" +
                "<td>" + escapeHtml(v.comments || "-") + "</td>" +
                "</tr>"
            );
        }).join("");
    }

    async function loadReportVersionHistory(reportId, openPopup) {
        const res = await window.BTApi.get("api/reports/" + encodeURIComponent(reportId));
        if (!res || !res.ok || !res.data) {
            if (openPopup) notify((res && res.message) || "Failed to load report details.");
            return;
        }
        const detail = res.data;
        selectedReport = detail;
        renderVersionHistory(detail.versions || []);
        if (!openPopup) return;

        $("popupReportId").textContent = detail.reportCode || ("#" + detail.reportId);
        $("popupReportName").textContent = detail.reportName || "-";
        $("popupVersion").textContent = detail.versionLabel || ("v" + (detail.reportVersion || 1));
        $("popupStatus").textContent = detail.statusDisplay || detail.reportStatus || "-";

        const metricsBox = $("popupReportMetrics");
        if (metricsBox) {
            const rows = Array.isArray(detail.details) ? detail.details : [];
            if (!rows.length) {
                metricsBox.innerHTML = '<p style="margin:0;color:#64748b;">No metric rows recorded for this report version.</p>';
            } else {
                metricsBox.innerHTML =
                    '<table style="width:100%;border-collapse:collapse;">' +
                    '<thead><tr style="text-align:left;border-bottom:1px solid #cbd5e1;">' +
                    '<th style="padding:4px 6px;">Category</th>' +
                    '<th style="padding:4px 6px;">Metric</th>' +
                    '<th style="padding:4px 6px;text-align:right;">Value</th>' +
                    "</tr></thead><tbody>" +
                    rows.map(function (d) {
                        const unit = d.unitCode === "PERCENT" ? "%" : (" " + (d.currencyCode || detail.currencyCode || ""));
                        return (
                            '<tr style="border-bottom:1px solid #e2e8f0;">' +
                            '<td style="padding:4px 6px;">' + escapeHtml(d.categoryName || "-") + "</td>" +
                            '<td style="padding:4px 6px;">' + escapeHtml(d.metricName || d.metricCode) + "</td>" +
                            '<td style="padding:4px 6px;text-align:right;font-weight:600;">' + escapeHtml(String(d.metricValue ?? 0) + unit) + "</td>" +
                            "</tr>"
                        );
                    }).join("") +
                    "</tbody></table>";
            }
        }
        $("reportDetailsPopup").classList.add("show");
    }

    async function runReportAction(reportId, action) {
        const res = await window.BTApi.post("api/reports/" + encodeURIComponent(reportId) + "/" + action, {});
        if (!res || !res.ok) {
            notify((res && res.message) || "Action failed.");
            return;
        }
        notify(res.message || "Report updated.");
        await loadServerReports();
    }

    async function exportServerReport(format) {
        if (!selectedReport || !selectedReport.reportId) {
            notify("Select a report to export first.");
            return;
        }
        const url = "api/reports/" + encodeURIComponent(selectedReport.reportId) + "/export?format=" + encodeURIComponent(format);
        try {
            const response = await fetch(url, { credentials: "same-origin" });
            if (!response.ok) {
                let msg = "Export failed (" + response.status + ").";
                try {
                    const err = await response.json();
                    if (err && err.message) msg = err.message;
                } catch (e) {}
                notify(msg);
                return;
            }
            const blob = await response.blob();
            const dispo = response.headers.get("Content-Disposition") || "";
            const match = dispo.match(/filename="([^"]+)"/i);
            const filename = match ? match[1] : ((selectedReport.reportCode || "report") + "." + format.toLowerCase());
            const objUrl = URL.createObjectURL(blob);
            const a = document.createElement("a");
            a.href = objUrl;
            a.download = filename;
            document.body.appendChild(a);
            a.click();
            a.remove();
            URL.revokeObjectURL(objUrl);
            notify("Exported " + filename);
        } catch (err) {
            notify("Unable to export report: " + err.message);
        }
    }

    /* Offline / file:// demo handlers */
    function searchDemoReports() {
        const term = $("reportSearch").value.trim().toLowerCase();
        const status = $("statusFilter").value.toLowerCase();
        let found = 0;

        app.querySelectorAll(".reportRow").forEach(function (row) {
            const id = row.cells[0].textContent.toLowerCase();
            const name = row.cells[1].textContent.toLowerCase();
            const rowStatus = row.cells[3].textContent.toLowerCase();
            const matchesText = !term || id.includes(term) || name.includes(term);
            const matchesStatus = status === "all reports" || rowStatus.includes(status);
            row.style.display = matchesText && matchesStatus ? "" : "none";
            if (matchesText && matchesStatus) found++;
        });
        $("noResults").style.display = found ? "none" : "block";
    }

    function viewDemoReport(id) {
        const report = DEMO_RECORDS[id];
        if (!report) return;
        selectedReport = { reportCode: id, reportName: report.name, versionLabel: report.version, statusDisplay: report.status };
        $("popupReportId").textContent = id;
        $("popupReportName").textContent = report.name;
        $("popupVersion").textContent = report.version;
        $("popupStatus").textContent = report.status;
        $("reportDetailsPopup").classList.add("show");
    }

    function closeReportDetails() {
        $("reportDetailsPopup").classList.remove("show");
    }

    function handleClick(event) {
        const crumb = event.target.closest("[data-mrp-crumb]");
        if (crumb && app.contains(crumb)) {
            if (crumb.dataset.mrpCrumb === "workspace" && typeof window.setActivePage === "function") {
                window.setActivePage("dashboard");
            } else if (crumb.dataset.mrpCrumb === "workflow" && typeof window.setActivePage === "function" && window.canRead && window.canRead(window.getCurrentRole(), "reporting-dashboard")) {
                window.setActivePage("reporting-dashboard");
            }
            return;
        }

        if (event.target.id === "reportDetailsPopup") {
            closeReportDetails();
            return;
        }

        const actionBtn = event.target.closest("[data-report-action]");
        if (actionBtn && app.contains(actionBtn) && isServer()) {
            runReportAction(actionBtn.dataset.reportId, actionBtn.dataset.reportAction);
            return;
        }

        const viewBtn = event.target.closest(".view-report");
        if (viewBtn && app.contains(viewBtn)) {
            if (isServer()) {
                loadReportVersionHistory(viewBtn.dataset.reportId, true);
            } else {
                viewDemoReport(viewBtn.dataset.id);
            }
            return;
        }

        const button = event.target.closest("button");
        if (!button || !app.contains(button)) return;

        if (button.id === "searchReportsBtn") {
            if (isServer()) loadServerReports(); else searchDemoReports();
        }
        if (button.id === "closeReportDetails") closeReportDetails();
        if (button.id === "downloadReport") {
            if (isServer()) exportServerReport("PDF"); else notify("Report download started.");
        }
        if (button.id === "downloadReportCsv" && isServer()) exportServerReport("CSV");
        if (button.id === "downloadReportJson" && isServer()) exportServerReport("JSON");
    }

    function handleInput(event) {
        if (event.target.id === "reportSearch") {
            if (isServer()) loadServerReports(); else searchDemoReports();
        }
    }

    function handleChange(event) {
        if (event.target.id === "statusFilter") {
            if (isServer()) loadServerReports(); else searchDemoReports();
        }
    }

    function initManageReportsModule(section) {
        currentSection = section || "manage-reports";
        app = document.getElementById("manageReportsApp");
        if (!app) return;
        applySectionHeading();
        if (app.dataset.initialized !== "true") {
            app.dataset.initialized = "true";
            app.addEventListener("click", handleClick);
            app.addEventListener("input", handleInput);
            app.addEventListener("change", handleChange);
        }
        if (isServer()) {
            loadServerReports();
        }
    }

    window.initManageReportsModule = initManageReportsModule;
    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", function () {
            if (document.getElementById("manageReportsApp")) initManageReportsModule("manage-reports");
        });
    } else if (document.getElementById("manageReportsApp")) {
        initManageReportsModule("manage-reports");
    }
})();
