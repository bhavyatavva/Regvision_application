/* =========================================
   BASELTRACK - EXCEPTION MANAGEMENT MODULE
========================================= */

(function () {
    "use strict";

    window.baselTrackReconciliationData = window.baselTrackReconciliationData || {};
    const sharedData = window.baselTrackReconciliationData;

    sharedData.varianceResults = sharedData.varianceResults || [];
    sharedData.exceptions = sharedData.exceptions || [];
    sharedData.auditLogs = sharedData.auditLogs || [];

    let selectedExceptionId = null;
    let serverExceptions = [];

    function isServer() {
        return Boolean(window.BTApi && window.BTApi.isServerMode());
    }

    function escapeHTML(value) {
        return String(value ?? "").replace(/[&<>"']/g, function (character) {
            return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[character];
        });
    }

    function formatVariance(value) {
        return Number(value || 0).toFixed(2) + "%";
    }

    function getAuditUser() {
        if (typeof getCurrentUser === "function") {
            const currentUser = getCurrentUser();
            if (currentUser) return currentUser.name || currentUser.username || "Demo User";
        }
        return "Demo User";
    }

    function addAuditLog(action, reference, details, type) {
        sharedData.auditLogs.unshift({
            id: "AUD-" + Date.now(),
            timestamp: new Date().toLocaleString("en-IN"),
            module: "Exception Management",
            user: getAuditUser(),
            action: action,
            reference: reference,
            type: type || "SUCCESS",
            status: "Completed",
            details: details
        });
    }

    function showToast(message, isError) {
        const toast = document.getElementById("emToast");
        if (!toast) return;
        toast.textContent = message;
        toast.style.background = isError ? "#b91c1c" : "";
        toast.hidden = false;
        window.clearTimeout(toast._timer);
        toast._timer = window.setTimeout(function () {
            toast.hidden = true;
            toast.style.background = "";
        }, 3200);
    }

    function activeList() {
        return isServer() ? serverExceptions : sharedData.exceptions;
    }

    function getNextExceptionId() {
        const numbers = sharedData.exceptions.map(function (item) {
            const match = String(item.id).match(/^EXC(\d+)$/);
            return match ? Number(match[1]) : 0;
        });
        return "EXC" + String(Math.max(0, ...numbers) + 1).padStart(3, "0");
    }

    async function loadAssignableUsers() {
        if (!isServer()) return;
        try {
            const res = await window.BTApi.get("api/reconciliation/users");
            if (res.ok && Array.isArray(res.data) && res.data.length > 0) {
                const select = document.getElementById("emOwnerSelect");
                select.innerHTML = '<option value="">Select owner</option>' +
                    res.data.map(function (u) {
                        const label = u.fullName + (u.roleName ? " (" + u.roleName + ")" : "");
                        return `<option value="${escapeHTML(u.userId)}">${escapeHTML(label)}</option>`;
                    }).join("");
            }
        } catch (err) {
            console.warn("Exception Management: could not load users", err);
        }
    }

    async function loadExceptionsFromServer() {
        if (!isServer()) {
            renderAll();
            return;
        }
        try {
            const res = await window.BTApi.get("api/reconciliation/exceptions");
            if (res.ok && Array.isArray(res.data)) {
                serverExceptions = res.data;
            }
        } catch (err) {
            showToast("Could not load exceptions from server.", true);
        }
        renderAll();
    }

    async function importBreaches() {
        if (isServer()) {
            const btn = document.getElementById("emImportBreaches");
            btn.disabled = true;
            try {
                const res = await window.BTApi.post("api/reconciliation/exceptions/import", {});
                if (!res.ok || !res.data) {
                    showToast(res.message || "Unable to import breaches.", true);
                    return;
                }
                if (Array.isArray(res.data.exceptions)) {
                    serverExceptions = res.data.exceptions;
                    renderAll();
                } else {
                    await loadExceptionsFromServer();
                }
                const count = Number(res.data.importedCount || 0);
                showToast(count > 0 ? (count + " breach(es) imported successfully.") : "All identified breaches are already imported.");
            } catch (err) {
                showToast("Network error while importing breaches.", true);
            } finally {
                btn.disabled = false;
            }
            return;
        }

        const varianceResults = sharedData.varianceResults || [];
        if (varianceResults.length === 0) {
            showToast("Please run Variance Analysis before importing breaches.", true);
            return;
        }

        const breaches = varianceResults.filter(function (item) { return item.breach === "YES"; });
        if (breaches.length === 0) {
            showToast("No threshold breaches found to import.");
            return;
        }

        let importedCount = 0;
        breaches.forEach(function (item) {
            const alreadyExists = sharedData.exceptions.some(function (exception) {
                return exception.riskId === item.risk && exception.metric === item.metric;
            });
            if (alreadyExists) return;
            sharedData.exceptions.push({
                id: getNextExceptionId(),
                riskId: item.risk,
                riskType: item.riskType,
                metric: item.metric,
                current: item.current,
                previous: item.previous,
                variance: item.variance,
                severity: "CRITICAL",
                status: "OPEN",
                owner: "Unassigned",
                createdAt: new Date().toISOString(),
                source: "Variance Analysis"
            });
            importedCount++;
        });

        if (importedCount > 0) {
            addAuditLog("Imported Breaches", "Exception Register/BATCH", importedCount + " new exception(s) imported from Variance Analysis.", "SUCCESS");
            renderAll();
            showToast(importedCount + " breach(es) imported successfully.");
        } else {
            showToast("All identified breaches are already imported.");
        }
    }

    function getStatusClass(status) {
        return String(status || "").toLowerCase();
    }

    function renderMetrics() {
        const exceptions = activeList();
        const counts = { OPEN: 0, ASSIGNED: 0, INVESTIGATION: 0, APPROVAL: 0, CLOSED: 0, CRITICAL: 0 };

        exceptions.forEach(function (item) {
            if (counts[item.status] !== undefined) counts[item.status]++;
            if (item.severity === "CRITICAL") counts.CRITICAL++;
        });

        document.getElementById("emOpenCount").textContent = counts.OPEN;
        document.getElementById("emAssignedCount").textContent = counts.ASSIGNED;
        document.getElementById("emInvestigationCount").textContent = counts.INVESTIGATION;
        document.getElementById("emApprovalCount").textContent = counts.APPROVAL;
        document.getElementById("emClosedCount").textContent = counts.CLOSED;
        document.getElementById("emCriticalCount").textContent = counts.CRITICAL;
    }

    function renderTable() {
        const tableBody = document.getElementById("emTableBody");
        const recordCount = document.getElementById("emRecordCount");
        const exceptions = activeList();

        recordCount.textContent = exceptions.length + (exceptions.length === 1 ? " exception" : " exceptions");

        if (exceptions.length === 0) {
            tableBody.innerHTML = `
                <tr>
                    <td colspan="8" class="em-empty">
                        <span class="em-empty-icon">▤</span>
                        No exceptions available. Import breaches to get started.
                    </td>
                </tr>
            `;
            return;
        }

        tableBody.innerHTML = exceptions.map(function (item) {
            const statusClass = getStatusClass(item.status);
            const actionId = item.exceptionId ?? item.id;
            return `
                <tr>
                    <td><span class="em-id">${escapeHTML(item.id)}</span></td>
                    <td>${escapeHTML(item.riskId)}</td>
                    <td><strong>${escapeHTML(item.metric)}</strong><span class="em-subtext">${escapeHTML(item.riskType)}</span></td>
                    <td>${formatVariance(item.variance)}</td>
                    <td><span class="em-severity critical">${escapeHTML(item.severity)}</span></td>
                    <td><span class="em-status ${statusClass}">${escapeHTML(item.status)}</span></td>
                    <td><span class="em-owner">${escapeHTML(item.owner)}</span></td>
                    <td>
                        <div class="em-actions">
                            <button type="button" class="em-icon-btn" data-action="view" data-id="${escapeHTML(actionId)}" title="View exception" aria-label="View exception">◉</button>
                            <button type="button" class="em-icon-btn" data-action="assign" data-id="${escapeHTML(actionId)}" title="Assign owner" aria-label="Assign owner" ${item.status === "CLOSED" ? "disabled" : ""}>➜</button>
                            <button type="button" class="em-icon-btn danger" data-action="delete" data-id="${escapeHTML(actionId)}" title="Delete exception" aria-label="Delete exception">×</button>
                        </div>
                    </td>
                </tr>
            `;
        }).join("");
    }

    function renderAll() {
        renderMetrics();
        renderTable();
    }

    function findException(id) {
        return activeList().find(function (item) {
            return String(item.exceptionId ?? item.id) === String(id) || String(item.id) === String(id);
        });
    }

    function openAssignModal(id) {
        const exception = findException(id);
        if (!exception) return;
        selectedExceptionId = exception.exceptionId ?? exception.id;

        document.getElementById("emAssignInfo").innerHTML = `
            <strong>${escapeHTML(exception.id)}</strong><br>
            ${escapeHTML(exception.metric)}<br>
            Variance: ${formatVariance(exception.variance)}
        `;

        const select = document.getElementById("emOwnerSelect");
        if (exception.assignedTo) {
            select.value = String(exception.assignedTo);
        } else {
            select.value = exception.owner === "Unassigned" ? "" : exception.owner;
        }
        document.getElementById("emAssignModal").hidden = false;
    }

    function closeAssignModal() {
        document.getElementById("emAssignModal").hidden = true;
        selectedExceptionId = null;
    }

    async function confirmAssignment() {
        const select = document.getElementById("emOwnerSelect");
        const owner = select.value;
        if (!owner) {
            showToast("Please select an owner.", true);
            return;
        }

        const exception = findException(selectedExceptionId);
        if (!exception) {
            closeAssignModal();
            return;
        }

        if (isServer()) {
            const btn = document.getElementById("emAssignConfirm");
            btn.disabled = true;
            try {
                const res = await window.BTApi.post("api/reconciliation/exceptions/" + encodeURIComponent(exception.exceptionId) + "/assign", {
                    owner: owner
                });
                if (!res.ok) {
                    showToast(res.message || "Unable to assign exception.", true);
                    return;
                }
                closeAssignModal();
                await loadExceptionsFromServer();
                showToast(res.message || (exception.id + " assigned successfully."));
            } catch (err) {
                showToast("Network error while assigning exception.", true);
            } finally {
                btn.disabled = false;
            }
            return;
        }

        const previousOwner = exception.owner;
        exception.owner = owner;
        exception.status = "ASSIGNED";
        exception.assignedAt = new Date().toISOString();

        addAuditLog("Assigned Exception", exception.id, "Exception assigned to " + owner + ". Previous owner: " + previousOwner + ".", "SUCCESS");
        closeAssignModal();
        renderAll();
        showToast(exception.id + " assigned to " + owner + ".");
    }

    function openViewModal(id) {
        const exception = findException(id);
        if (!exception) return;

        document.getElementById("emViewContent").innerHTML = `
            <strong>Exception ID:</strong> ${escapeHTML(exception.id)}<br>
            <strong>Risk ID:</strong> ${escapeHTML(exception.riskId)}<br>
            <strong>Risk Type:</strong> ${escapeHTML(exception.riskType)}<br>
            <strong>Metric:</strong> ${escapeHTML(exception.metric)}<br>
            <strong>Current Value:</strong> ${escapeHTML(exception.current)}<br>
            <strong>Previous Value:</strong> ${escapeHTML(exception.previous)}<br>
            <strong>Variance:</strong> ${formatVariance(exception.variance)}<br>
            <strong>Severity:</strong> ${escapeHTML(exception.severity)}<br>
            <strong>Status:</strong> ${escapeHTML(exception.status)}<br>
            <strong>Owner:</strong> ${escapeHTML(exception.owner)}<br>
            <strong>Source:</strong> ${escapeHTML(exception.source)}
        `;
        document.getElementById("emViewModal").hidden = false;
    }

    function closeViewModal() {
        document.getElementById("emViewModal").hidden = true;
    }

    async function deleteException(id, button) {
        const exception = findException(id);
        if (!exception) return;

        if (button.dataset.confirmDelete !== "true") {
            button.dataset.confirmDelete = "true";
            button.textContent = "✓";
            button.title = "Click again to confirm deletion";
            window.setTimeout(function () {
                if (button && document.body.contains(button)) {
                    delete button.dataset.confirmDelete;
                    button.textContent = "×";
                    button.title = "Delete exception";
                }
            }, 3000);
            return;
        }

        if (isServer()) {
            try {
                const res = await window.BTApi.del("api/reconciliation/exceptions/" + encodeURIComponent(exception.exceptionId));
                if (!res.ok) {
                    showToast(res.message || "Unable to delete exception.", true);
                    return;
                }
                await loadExceptionsFromServer();
                showToast(exception.id + " deleted successfully.");
            } catch (err) {
                showToast("Network error while deleting exception.", true);
            }
            return;
        }

        sharedData.exceptions = sharedData.exceptions.filter(function (item) { return item.id !== id; });
        addAuditLog("Deleted Exception", id, "Exception " + id + " was deleted from the register.", "WARNING");
        renderAll();
        showToast(id + " deleted successfully.");
    }

    function handleTableAction(event) {
        const button = event.target.closest("[data-action]");
        if (!button) return;
        const action = button.dataset.action;
        const id = button.dataset.id;

        if (action === "view") openViewModal(id);
        else if (action === "assign") openAssignModal(id);
        else if (action === "delete") deleteException(id, button);
    }

    window.initExceptionManagementModule = function () {
        const app = document.getElementById("exceptionManagementApp");
        if (!app) return;

        if (app.dataset.initialized !== "true") {
            app.dataset.initialized = "true";
            document.getElementById("emImportBreaches").addEventListener("click", importBreaches);
            document.getElementById("emTableBody").addEventListener("click", handleTableAction);
            document.getElementById("emAssignConfirm").addEventListener("click", confirmAssignment);
            document.getElementById("emAssignClose").addEventListener("click", closeAssignModal);
            document.getElementById("emAssignCancel").addEventListener("click", closeAssignModal);
            document.getElementById("emViewClose").addEventListener("click", closeViewModal);
            document.getElementById("emViewDone").addEventListener("click", closeViewModal);
            document.getElementById("emAssignModal").addEventListener("click", function (event) {
                if (event.target.id === "emAssignModal") closeAssignModal();
            });
            document.getElementById("emViewModal").addEventListener("click", function (event) {
                if (event.target.id === "emViewModal") closeViewModal();
            });
        }

        loadAssignableUsers();
        loadExceptionsFromServer();
    };
})();