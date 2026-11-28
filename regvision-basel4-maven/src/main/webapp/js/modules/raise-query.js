/* =========================================
   RAISE QUERY MODULE
   BaselTrack - Query Management
========================================= */

(function () {
    "use strict";

    const STORAGE_KEY = "baseltrack-queries";

    const ASSIGNED_TEAMS = [
        "Regulatory Report Head",
        "Finance Team",
        "Risk Team",
        "Compliance Team",
        "Internal Audit Team",
        "Senior Management"
    ];

    function isServer() {
        return Boolean(window.BTApi && window.BTApi.isServerMode());
    }

    function readQueries() {
        try {
            const saved = localStorage.getItem(STORAGE_KEY);
            if (!saved) return [];
            const parsed = JSON.parse(saved);
            return Array.isArray(parsed) ? parsed : [];
        } catch (error) {
            console.error("Unable to read saved queries:", error);
            return [];
        }
    }

    function saveQueries(queries) {
        try {
            localStorage.setItem(STORAGE_KEY, JSON.stringify(queries));
            return true;
        } catch (error) {
            console.error("Unable to save queries:", error);
            return false;
        }
    }

    function getTodayDate() {
        const today = new Date();
        const year = today.getFullYear();
        const month = String(today.getMonth() + 1).padStart(2, "0");
        const day = String(today.getDate()).padStart(2, "0");
        return `${year}-${month}-${day}`;
    }

    function getNextQueryId() {
        const year = new Date().getFullYear();
        const queries = readQueries();
        let highestNumber = 0;

        queries.forEach(function (query) {
            const match = String(query.queryId || "").match(new RegExp("^QRY-" + year + "-(\\d+)$"));
            if (match) {
                highestNumber = Math.max(highestNumber, Number(match[1]));
            }
        });

        return `QRY-${year}-${String(highestNumber + 1).padStart(3, "0")}`;
    }

    function getCurrentUserName() {
        if (typeof window.getCurrentUser === "function") {
            const u = window.getCurrentUser();
            if (u && (u.name || u.fullName)) return u.name || u.fullName;
        }
        try {
            const raw = localStorage.getItem("baseltrack-user");
            if (raw) {
                const parsed = JSON.parse(raw);
                if (parsed && (parsed.fullName || parsed.name)) return parsed.fullName || parsed.name;
            }
        } catch (e) {}
        const profileName = document.querySelector(".profile-label strong");
        if (profileName && profileName.textContent.trim()) return profileName.textContent.trim();
        return "Demo User";
    }

    function getDemoReportOptions() {
        return [
            "Capital Adequacy Report",
            "Risk Weighted Assets (RWA) Report",
            "Liquidity Coverage Report",
            "Net Stable Funding Ratio (NSFR) Report",
            "Leverage Ratio Report",
            "Basel IV Compliance Report",
            "Other"
        ];
    }

    function populateDemoOptions(reportSelect, assignedSelect) {
        if (reportSelect) {
            reportSelect.innerHTML = '<option value="">Select a report</option>';
            getDemoReportOptions().forEach(function (report) {
                const option = document.createElement("option");
                option.value = report;
                option.textContent = report;
                reportSelect.appendChild(option);
            });
        }
        if (assignedSelect) {
            assignedSelect.innerHTML = '<option value="">Select a team</option>';
            ASSIGNED_TEAMS.forEach(function (team) {
                const option = document.createElement("option");
                option.value = team;
                option.textContent = team;
                assignedSelect.appendChild(option);
            });
        }
    }

    function ensureAttachmentInput() {
        const form = document.getElementById("rqForm");
        const grid = form ? form.querySelector(".rq-form-grid") : null;
        if (!grid || document.getElementById("rqAttachment")) return;
        const wrap = document.createElement("div");
        wrap.className = "rq-field full";
        wrap.innerHTML =
            '<label for="rqAttachment">Supporting Document (Optional)</label>' +
            '<input type="file" id="rqAttachment" accept=".pdf,.csv,.xlsx,.xls,.json,.txt,.png,.jpg">' +
            '<small class="rq-field-hint">Attach evidence or regulatory observation document (stored in Evidence Repository).</small>';
        grid.appendChild(wrap);
    }

    async function loadServerOptions() {
        const res = await window.BTApi.get("api/queries/options");
        if (!res || !res.ok || !res.data) {
            showToast((res && res.message) || "Unable to load query options.", "error");
            return;
        }
        const data = res.data;
        const queryIdEl = document.getElementById("rqQueryId");
        if (queryIdEl && data.nextQueryCode) {
            queryIdEl.value = data.nextQueryCode;
        }

        const reportSelect = document.getElementById("rqReportName");
        if (reportSelect) {
            const reports = Array.isArray(data.reports) ? data.reports : [];
            if (reports.length) {
                reportSelect.innerHTML = '<option value="">Select a report</option>';
                reports.forEach(function (r) {
                    const opt = document.createElement("option");
                    opt.value = String(r.reportId);
                    opt.textContent = r.label || (r.reportCode + " - " + r.reportName);
                    opt.dataset.reportName = r.reportName || "";
                    reportSelect.appendChild(opt);
                });
            } else {
                reportSelect.innerHTML = '<option value="">No generated reports found</option>';
                getDemoReportOptions().forEach(function (report) {
                    const option = document.createElement("option");
                    option.value = report;
                    option.textContent = report;
                    reportSelect.appendChild(option);
                });
            }
        }

        const assignedSelect = document.getElementById("rqAssignedTo");
        if (assignedSelect) {
            const users = Array.isArray(data.assignableUsers) ? data.assignableUsers : [];
            if (users.length) {
                assignedSelect.innerHTML = '<option value="">Select assignee or team</option>';
                users.forEach(function (u) {
                    const opt = document.createElement("option");
                    opt.value = String(u.userId);
                    opt.textContent = u.label || (u.fullName + " (" + u.roleName + ")");
                    assignedSelect.appendChild(opt);
                });
            } else {
                populateDemoOptions(null, assignedSelect);
            }
        }
    }

    function showToast(message, type) {
        const toast = document.getElementById("rqToast");
        if (!toast) return;
        toast.textContent = message;
        toast.className = "rq-toast show";
        if (type === "error") toast.classList.add("error");
        window.setTimeout(function () {
            toast.classList.remove("show");
        }, 3000);
    }

    function updateAutomaticFields() {
        const queryId = document.getElementById("rqQueryId");
        const raisedBy = document.getElementById("rqRaisedBy");
        const queryDate = document.getElementById("rqDate");

        if (queryId && !isServer()) queryId.value = getNextQueryId();
        if (raisedBy) raisedBy.value = getCurrentUserName();
        if (queryDate) queryDate.value = getTodayDate();
    }

    async function handleCreateQuery(event) {
        event.preventDefault();
        const form = document.getElementById("rqForm");
        if (!form) return;

        const reportEl = document.getElementById("rqReportName");
        const reportVal = reportEl ? reportEl.value : "";
        const selectedReportOpt = reportEl && reportEl.selectedOptions ? reportEl.selectedOptions[0] : null;
        const priorityInput = form.querySelector('input[name="rqPriority"]:checked');
        const assignedEl = document.getElementById("rqAssignedTo");
        const assignedVal = assignedEl ? assignedEl.value : "";
        const assignedLabel = assignedEl && assignedEl.selectedOptions && assignedEl.selectedOptions[0]
            ? assignedEl.selectedOptions[0].textContent
            : "";
        const description = document.getElementById("rqDescription").value.trim();

        if (!reportVal || !priorityInput || !assignedVal || !description) {
            showToast("Please complete all required fields.", "error");
            return;
        }

        if (isServer()) {
            const numericReportId = /^\d+$/.test(reportVal) ? reportVal : "";
            const numericAssignedUserId = /^\d+$/.test(assignedVal) ? assignedVal : "";
            const fileInput = document.getElementById("rqAttachment");
            const file = fileInput && fileInput.files && fileInput.files[0];

            let res;
            if (file) {
                const fd = new FormData();
                if (numericReportId) fd.append("reportId", numericReportId);
                fd.append("reportName", (selectedReportOpt && selectedReportOpt.dataset.reportName) || reportVal);
                if (numericAssignedUserId) fd.append("assignedToUserId", numericAssignedUserId);
                fd.append("assignedTo", assignedLabel || assignedVal);
                fd.append("priority", priorityInput.value);
                fd.append("description", description);
                fd.append("file", file);
                res = await window.BTApi.post("api/queries", fd);
            } else {
                res = await window.BTApi.post("api/queries", {
                    reportId: numericReportId ? Number(numericReportId) : null,
                    reportName: (selectedReportOpt && selectedReportOpt.dataset.reportName) || reportVal,
                    assignedToUserId: numericAssignedUserId ? Number(numericAssignedUserId) : null,
                    assignedTo: assignedLabel || assignedVal,
                    priority: priorityInput.value,
                    description: description
                });
            }

            if (!res || !res.ok || !res.data) {
                showToast((res && res.message) || "Unable to create query.", "error");
                return;
            }

            showToast("Query " + (res.data.queryCode || res.data.queryId || "") + " raised successfully.");
            form.reset();
            updateAutomaticFields();
            await loadServerOptions();
            return;
        }

        const queries = readQueries();
        const newQuery = {
            queryId: getNextQueryId(),
            reportName: reportVal,
            raisedBy: getCurrentUserName(),
            priority: priorityInput.value,
            assignedTo: assignedVal,
            date: getTodayDate(),
            description: description,
            status: "Open",
            createdAt: new Date().toISOString(),
            updatedAt: new Date().toISOString()
        };

        queries.push(newQuery);
        if (!saveQueries(queries)) {
            showToast("Unable to save the query. Please try again.", "error");
            return;
        }

        showToast("Query " + newQuery.queryId + " created successfully.");
        form.reset();
        updateAutomaticFields();
    }

    function initRaiseQueryModule() {
        const app = document.getElementById("raiseQueryApp");
        if (!app) return;

        const reportSelect = document.getElementById("rqReportName");
        const assignedSelect = document.getElementById("rqAssignedTo");
        const form = document.getElementById("rqForm");
        const resetButton = document.getElementById("rqResetButton");

        if (isServer()) {
            ensureAttachmentInput();
            loadServerOptions();
        } else {
            populateDemoOptions(reportSelect, assignedSelect);
        }
        updateAutomaticFields();

        if (form && form.dataset.bound !== "true") {
            form.dataset.bound = "true";
            form.addEventListener("submit", handleCreateQuery);
        }

        if (resetButton && resetButton.dataset.bound !== "true") {
            resetButton.dataset.bound = "true";
            resetButton.addEventListener("click", function () {
                form.reset();
                updateAutomaticFields();
                if (isServer()) loadServerOptions();
            });
        }
    }

    window.initRaiseQueryModule = initRaiseQueryModule;
})();