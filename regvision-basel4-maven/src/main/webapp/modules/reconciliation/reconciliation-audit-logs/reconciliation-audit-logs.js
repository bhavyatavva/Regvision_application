(function () {
    "use strict";

    function isServer() {
        return Boolean(window.BTApi && window.BTApi.isServerMode());
    }

    function getSharedData() {
        window.baselTrackReconciliationData = window.baselTrackReconciliationData || {};
        const data = window.baselTrackReconciliationData;
        data.auditLogs = Array.isArray(data.auditLogs) ? data.auditLogs : [];

        if (!isServer() && data.auditLogs.length === 0) {
            data.auditLogs.push({
                id: "AUD001",
                timestamp: "11/14/2026, 11:45:08 PM",
                module: "Variance Analysis",
                user: "Sathish Dhuda",
                action: "Generated breaches",
                reference: "Risk Metric/BATCH",
                type: "SUCCESS",
                status: "Completed",
                details: ""
            });
        }
        return data;
    }

    function escapeHTML(value) {
        return String(value ?? "").replace(/[&<>"']/g, function (char) {
            return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[char];
        });
    }

    function normalizeLog(log, index) {
        return {
            id: log.id || `AUD-${index + 1}`,
            timestamp: log.timestamp || log.createdAt || "-",
            module: log.module || "Reconciliation",
            user: log.user || "System",
            action: log.action || "Activity recorded",
            reference: log.reference || "-",
            type: String(log.type || "INFO").toUpperCase(),
            status: log.status || "-",
            details: log.details || ""
        };
    }

    function getTypeClass(type) {
        const classes = {
            SUCCESS: "ral-type-success",
            INFO: "ral-type-info",
            WARNING: "ral-type-warning",
            ERROR: "ral-type-error",
            SECURITY: "ral-type-security"
        };
        return classes[type] || "ral-type-info";
    }

    function isReconciliationModule(moduleName) {
        return [
            "Reconciliation",
            "Variance Analysis",
            "Exception Management",
            "Investigation",
            "Evidence Repository",
            "Approval & Closure"
        ].includes(moduleName);
    }

    function downloadFile(fileName, content, mimeType) {
        const blob = new Blob([content], { type: mimeType });
        const url = URL.createObjectURL(blob);
        const link = document.createElement("a");
        link.href = url;
        link.download = fileName;
        document.body.appendChild(link);
        link.click();
        document.body.removeChild(link);
        URL.revokeObjectURL(url);
    }

    function convertToCSV(logs) {
        const headers = ["Audit ID", "Timestamp", "Module", "User", "Action", "Reference", "Type", "Status", "Details"];
        const rows = logs.map(function (log) {
            return [log.id, log.timestamp, log.module, log.user, log.action, log.reference, log.type, log.status, log.details];
        });
        function escapeCSV(value) { return '"' + String(value ?? "").replace(/"/g, '""') + '"'; }
        return [headers.map(escapeCSV).join(","), ...rows.map(function (row) { return row.map(escapeCSV).join(","); })].join("\r\n");
    }

    window.initReconciliationAuditLogsModule = function () {
        const root = document.getElementById("reconciliationAuditLogsApp");
        if (!root) return;

        const searchInput = root.querySelector("#ralSearch");
        const moduleFilter = root.querySelector("#ralModuleFilter");
        const typeFilter = root.querySelector("#ralTypeFilter");
        const tableBody = root.querySelector("#ralTableBody");

        const totalCount = root.querySelector("#ralTotalCount");
        const visibleCount = root.querySelector("#ralVisibleCount");
        const successCount = root.querySelector("#ralSuccessCount");
        const warningCount = root.querySelector("#ralWarningCount");
        const errorCount = root.querySelector("#ralErrorCount");
        const securityCount = root.querySelector("#ralSecurityCount");

        const footerVisible = root.querySelector("#ralFooterVisible");
        const footerTotal = root.querySelector("#ralFooterTotal");

        const exportCsvBtn = root.querySelector("#ralExportCsvBtn");
        const exportJsonBtn = root.querySelector("#ralExportJsonBtn");
        const printBtn = root.querySelector("#ralPrintBtn");

        let statusBanner = root.querySelector("#ralStatusMsg");
        if (!statusBanner) {
            statusBanner = document.createElement("p");
            statusBanner.id = "ralStatusMsg";
            statusBanner.style.cssText = "margin:8px 0 0;color:#b91c1c;font-size:13px;";
            statusBanner.hidden = true;
            tableBody.closest("section, div")?.insertAdjacentElement("beforebegin", statusBanner);
        }

        let serverLogs = [];
        let visibleLogs = [];

        function showStatus(msg) {
            statusBanner.textContent = msg;
            statusBanner.hidden = false;
            window.setTimeout(() => { statusBanner.hidden = true; }, 3000);
        }

        function getAllLogs() {
            const raw = isServer() ? serverLogs : getSharedData().auditLogs;
            return raw.map(normalizeLog);
        }

        function getFilteredLogs() {
            const allLogs = getAllLogs();
            const searchTerm = searchInput.value.trim().toLowerCase();
            const selectedModule = moduleFilter.value;
            const selectedType = typeFilter.value;

            return allLogs.filter(function (log) {
                const matchesSearch = !searchTerm || [
                    log.id, log.timestamp, log.module, log.user, log.action, log.reference, log.type, log.status, log.details
                ].some(function (value) { return String(value).toLowerCase().includes(searchTerm); });

                let matchesModule = true;
                if (selectedModule === "RECONCILIATION") {
                    matchesModule = isReconciliationModule(log.module);
                } else if (selectedModule !== "ALL") {
                    matchesModule = log.module === selectedModule;
                }

                const matchesType = selectedType === "ALL" || log.type === selectedType;
                return matchesSearch && matchesModule && matchesType;
            });
        }

        function renderTable(logs) {
            if (logs.length === 0) {
                tableBody.innerHTML = `
                    <tr>
                        <td colspan="9" class="ral-empty">No audit events found for the selected filters.</td>
                    </tr>
                `;
                return;
            }

            tableBody.innerHTML = logs.map(function (log) {
                return `
                    <tr>
                        <td><span class="ral-id">${escapeHTML(log.id)}</span></td>
                        <td>${escapeHTML(log.timestamp)}</td>
                        <td><div class="ral-main-text">${escapeHTML(log.module)}</div></td>
                        <td>${escapeHTML(log.user)}</td>
                        <td><div class="ral-main-text">${escapeHTML(log.action)}</div></td>
                        <td>${escapeHTML(log.reference)}</td>
                        <td><span class="ral-badge ${getTypeClass(log.type)}">${escapeHTML(log.type)}</span></td>
                        <td>${escapeHTML(log.status)}</td>
                        <td><span class="ral-sub-text">${escapeHTML(log.details || "-")}</span></td>
                    </tr>
                `;
            }).join("");
        }

        function renderMetrics(logs) {
            const allLogs = getAllLogs();
            totalCount.textContent = allLogs.length;
            visibleCount.textContent = logs.length;
            successCount.textContent = logs.filter(log => log.type === "SUCCESS").length;
            warningCount.textContent = logs.filter(log => log.type === "WARNING").length;
            errorCount.textContent = logs.filter(log => log.type === "ERROR").length;
            securityCount.textContent = logs.filter(log => log.type === "SECURITY").length;
            footerVisible.textContent = logs.length;
            footerTotal.textContent = allLogs.length;
        }

        function render() {
            visibleLogs = getFilteredLogs();
            renderTable(visibleLogs);
            renderMetrics(visibleLogs);
        }

        async function loadFromServer() {
            if (!isServer()) {
                render();
                return;
            }
            try {
                const res = await window.BTApi.get("api/reconciliation/audit-logs");
                if (res.ok && Array.isArray(res.data)) {
                    serverLogs = res.data;
                }
            } catch (err) {
                showStatus("Unable to load reconciliation audit logs from server.");
            }
            render();
        }

        if (root.dataset.initialized !== "true") {
            root.dataset.initialized = "true";
            searchInput.addEventListener("input", render);
            moduleFilter.addEventListener("change", render);
            typeFilter.addEventListener("change", render);

            exportCsvBtn.addEventListener("click", function () {
                if (visibleLogs.length === 0) { showStatus("There are no audit events to export."); return; }
                downloadFile("BaselTrack_Reconciliation_Audit_Logs.csv", convertToCSV(visibleLogs), "text/csv;charset=utf-8;");
            });

            exportJsonBtn.addEventListener("click", function () {
                if (visibleLogs.length === 0) { showStatus("There are no audit events to export."); return; }
                downloadFile("BaselTrack_Reconciliation_Audit_Logs.json", JSON.stringify(visibleLogs, null, 4), "application/json");
            });

            printBtn.addEventListener("click", function () { window.print(); });
        }

        loadFromServer();
    };
})();