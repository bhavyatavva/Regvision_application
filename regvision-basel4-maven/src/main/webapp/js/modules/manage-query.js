/* =========================================
   MANAGE QUERY MODULE
========================================= */

(function () {
    "use strict";

    const STORAGE_KEY = "baseltrack-queries";
    let serverQueries = [];

    function isServer() {
        return Boolean(window.BTApi && window.BTApi.isServerMode());
    }

    function readQueries() {
        try {
            const saved = localStorage.getItem(STORAGE_KEY);
            if (!saved) return [];
            const parsed = JSON.parse(saved);
            return Array.isArray(parsed)
                ? parsed
                : (Array.isArray(parsed.queries) ? parsed.queries : []);
        } catch (error) {
            console.error("Unable to read queries:", error);
            return [];
        }
    }

    function saveQueries(queries) {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(queries));
    }

    function escapeHTML(value) {
        return String(value ?? "").replace(/[&<>"']/g, function (character) {
            return {
                "&": "&amp;",
                "<": "&lt;",
                ">": "&gt;",
                '"': "&quot;",
                "'": "&#039;"
            }[character];
        });
    }

    function normalizeStatus(status) {
        const value = String(status || "Open").toLowerCase();
        if (value === "closed") return "Closed";
        if (value === "resolved") return "Resolved";
        if (value === "answered") return "Answered";
        if (value === "reopened") return "Reopened";
        if (value === "in progress" || value === "in_progress") return "In Progress";
        return "Open";
    }

    function statusClass(status) {
        if (status === "Closed" || status === "Resolved") return "mq-status-closed";
        if (status === "In Progress" || status === "Answered") return "mq-status-in-progress";
        return "mq-status-open";
    }

    function priorityClass(priority) {
        const value = String(priority || "Medium").toLowerCase();
        if (value === "high" || value === "urgent" || value === "critical") return "mq-priority-high";
        if (value === "low") return "mq-priority-low";
        return "mq-priority-medium";
    }

    function showToast(message) {
        const toast = document.getElementById("mqToast");
        if (!toast) return;
        toast.textContent = message;
        toast.classList.add("show");
        window.clearTimeout(showToast.timer);
        showToast.timer = window.setTimeout(function () {
            toast.classList.remove("show");
        }, 2600);
    }

    function getQueryValue(query, keys, fallback) {
        for (const key of keys) {
            if (query[key] !== undefined && query[key] !== null && query[key] !== "") {
                return query[key];
            }
        }
        return fallback || "";
    }

    function getQueryRows(queries, mode) {
        if (mode === "assigned") {
            return queries.filter(function (query) {
                const st = normalizeStatus(query.status);
                return st !== "Closed" && st !== "Resolved" && Boolean(query.assignedTo);
            });
        }
        if (mode === "closed") {
            return queries.filter(function (query) {
                const st = normalizeStatus(query.status);
                return st === "Closed" || st === "Resolved";
            });
        }
        return queries;
    }

    function renderRows(container, queries, mode) {
        if (!container) return;

        const rows = getQueryRows(queries, mode);

        if (rows.length === 0) {
            const message = mode === "assigned"
                ? "No assigned queries available."
                : mode === "closed"
                    ? "No closed queries available."
                    : "No queries have been raised yet.";

            container.innerHTML = `
                <tr>
                    <td colspan="9" class="mq-empty">
                        <i class="fa-regular fa-folder-open"></i>
                        ${message}
                    </td>
                </tr>
            `;
            return;
        }

        container.innerHTML = rows.map(function (query) {
            const dbId = query.dbQueryId || (typeof query.id === "number" ? query.id : null);
            const queryId = getQueryValue(query, ["queryCode", "queryId", "id"], "N/A");
            const actionId = dbId != null ? String(dbId) : String(queryId);
            const reportName = getQueryValue(query, ["reportName"], "N/A");
            const raisedBy = getQueryValue(query, ["raisedBy"], "N/A");
            const priority = getQueryValue(query, ["priority"], "Medium");
            const assignedTo = getQueryValue(query, ["assignedTo"], "Not assigned");
            const date = getQueryValue(query, ["date", "createdAt"], "N/A");
            const description = getQueryValue(query, ["description", "queryDescription"], "No description provided");
            const status = normalizeStatus(query.status);
            const isClosed = status === "Closed" || status === "Resolved";

            const actions = mode === "all"
                ? `
                    <div class="mq-actions">
                        ${isServer() ? `
                        <button
                            type="button"
                            class="mq-btn mq-btn-progress"
                            data-mq-action="respond"
                            data-query-id="${escapeHTML(actionId)}"
                            style="background:#1d4ed8;color:#fff;"
                        >
                            ${isClosed ? "Thread" : "Respond"}
                        </button>` : ""}
                        <button
                            type="button"
                            class="mq-btn mq-btn-progress"
                            data-mq-action="progress"
                            data-query-id="${escapeHTML(actionId)}"
                            ${status !== "Open" && status !== "Reopened" ? "disabled" : ""}
                        >
                            Progress
                        </button>

                        <button
                            type="button"
                            class="mq-btn mq-btn-close"
                            data-mq-action="close"
                            data-query-id="${escapeHTML(actionId)}"
                            ${isClosed ? "disabled" : ""}
                        >
                            Close
                        </button>
                    </div>
                `
                : `<span class="mq-status ${statusClass(status)}">${escapeHTML(status)}</span>`;

            return `
                <tr>
                    <td><span class="mq-query-id">${escapeHTML(queryId)}</span></td>
                    <td>${escapeHTML(reportName)}</td>
                    <td>${escapeHTML(raisedBy)}</td>
                    <td><span class="mq-priority ${priorityClass(priority)}">${escapeHTML(priority)}</span></td>
                    <td>${escapeHTML(assignedTo)}</td>
                    <td>${escapeHTML(date)}</td>
                    <td><div class="mq-description">${escapeHTML(description)}</div></td>
                    <td><span class="mq-status ${statusClass(status)}">${escapeHTML(status)}</span></td>
                    <td>${actions}</td>
                </tr>
            `;
        }).join("");
    }

    async function renderModule() {
        const root = document.getElementById("manageQueryApp");
        if (!root) return;

        if (isServer()) {
            const res = await window.BTApi.get("api/queries");
            if (!res || !res.ok || !res.data) {
                showToast((res && res.message) || "Unable to load regulatory queries.");
                return;
            }
            serverQueries = Array.isArray(res.data.queries) ? res.data.queries : [];
            const summary = res.data.summary || {};
            document.getElementById("mqTotalCount").textContent = summary.total ?? serverQueries.length;
            document.getElementById("mqAssignedCount").textContent = summary.assigned ?? 0;
            document.getElementById("mqClosedCount").textContent = summary.closed ?? 0;
            applyFilters();
            return;
        }

        const queries = readQueries();
        const openQueries = queries.filter(function (query) {
            return normalizeStatus(query.status) !== "Closed";
        });
        const closedQueries = queries.filter(function (query) {
            return normalizeStatus(query.status) === "Closed";
        });
        const assignedQueries = openQueries.filter(function (query) {
            return Boolean(query.assignedTo);
        });

        document.getElementById("mqTotalCount").textContent = queries.length;
        document.getElementById("mqAssignedCount").textContent = assignedQueries.length;
        document.getElementById("mqClosedCount").textContent = closedQueries.length;

        applyFilters();
    }

    function applyFilters() {
        const queries = isServer() ? serverQueries : readQueries();

        const search = (document.getElementById("mqSearch")?.value || "").trim().toLowerCase();
        const statusFilter = document.getElementById("mqStatusFilter")?.value || "ALL";
        const priorityFilter = document.getElementById("mqPriorityFilter")?.value || "ALL";

        const filtered = queries.filter(function (query) {
            const searchable = [
                query.queryCode,
                query.queryId,
                query.reportName,
                query.raisedBy,
                query.assignedTo,
                query.description
            ].join(" ").toLowerCase();

            const status = normalizeStatus(query.status);
            const priority = String(query.priority || "Medium").toLowerCase();

            const matchesSearch = !search || searchable.includes(search);
            const matchesStatus = statusFilter === "ALL" || status === statusFilter;
            const matchesPriority = priorityFilter === "ALL" || priority === priorityFilter.toLowerCase();

            return matchesSearch && matchesStatus && matchesPriority;
        });

        renderRows(document.getElementById("mqAllRows"), filtered, "all");
        renderRows(document.getElementById("mqAssignedRows"), queries, "assigned");
        renderRows(document.getElementById("mqClosedRows"), queries, "closed");
    }

    async function updateQueryStatus(queryId, newStatus) {
        if (isServer()) {
            const backendStatus = newStatus === "Closed" ? "CLOSED" : "IN_PROGRESS";
            const res = await window.BTApi.post("api/queries/" + encodeURIComponent(queryId) + "/status", {
                status: backendStatus,
                resolutionSummary: backendStatus === "CLOSED" ? "Closed via Query Workbench" : null
            });
            if (!res || !res.ok) {
                showToast((res && res.message) || "Unable to update query status.");
                return;
            }
            showToast(res.message || "Query updated.");
            await renderModule();
            return;
        }

        const queries = readQueries();
        const query = queries.find(function (item) {
            return String(item.queryId || item.id) === String(queryId);
        });

        if (!query) {
            showToast("Query not found.");
            return;
        }

        const currentStatus = normalizeStatus(query.status);
        if (currentStatus === "Closed") {
            showToast("Closed queries cannot be modified.");
            return;
        }
        if (newStatus === "In Progress" && currentStatus !== "Open") {
            return;
        }

        query.status = newStatus;
        query.updatedAt = new Date().toISOString();

        saveQueries(queries);
        renderModule();

        showToast(newStatus === "Closed" ? "Query closed successfully." : "Query moved to In Progress.");
    }

    async function openQueryThreadModal(queryId) {
        const res = await window.BTApi.get("api/queries/" + encodeURIComponent(queryId));
        if (!res || !res.ok || !res.data) {
            showToast((res && res.message) || "Unable to load query details.");
            return;
        }
        const q = res.data;
        const responses = Array.isArray(q.responses) ? q.responses : [];
        const attachments = Array.isArray(q.attachments) ? q.attachments : [];
        const isClosed = String(q.statusCode || "").toUpperCase() === "CLOSED";

        const responsesHtml = responses.length
            ? responses.map(function (r) {
                return (
                    '<div style="padding:10px;border:1px solid #e2e8f0;border-radius:8px;background:#f8fafc;margin-bottom:8px;">' +
                    '<div style="display:flex;justify-content:space-between;font-size:12px;color:#475569;margin-bottom:4px;">' +
                    "<strong>" + escapeHTML(r.submittedByName || "User") + " · " + escapeHTML(r.responseType || "CLARIFICATION") + "</strong>" +
                    "<span>" + escapeHTML(r.submittedAt ? new Date(r.submittedAt).toLocaleString() : "") + "</span>" +
                    "</div>" +
                    '<div style="font-size:13px;color:#0f172a;">' + escapeHTML(r.responseText || "") + "</div>" +
                    (r.decision ? '<div style="margin-top:4px;font-size:12px;color:#0f766e;">Decision: ' + escapeHTML(r.decision) + "</div>" : "") +
                    "</div>"
                );
            }).join("")
            : '<p style="color:#64748b;font-size:13px;">No responses recorded yet.</p>';

        const attachmentsHtml = attachments.length
            ? '<div style="margin:10px 0;"><strong>Attachments:</strong><div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:6px;">' +
              attachments.map(function (a) {
                  return (
                      '<a class="btn btn-secondary" style="font-size:12px;padding:4px 10px;" href="api/queries/attachments/' +
                      escapeHTML(a.evidenceId) + '/download" download="' + escapeHTML(a.documentName || "attachment") + '">' +
                      escapeHTML(a.documentName || ("Evidence #" + a.evidenceId)) +
                      "</a>"
                  );
              }).join("") +
              "</div></div>"
            : "";

        const replyFormHtml = isClosed
            ? '<p style="color:#64748b;font-size:13px;margin-top:12px;">This query is closed.</p>'
            : '<form id="mqRespondForm" style="margin-top:14px;border-top:1px solid #e2e8f0;padding-top:12px;">' +
              '<div class="fld"><label for="mqResponseText">Add Clarification / Response</label>' +
              '<textarea id="mqResponseText" rows="3" required style="width:100%;padding:8px;border:1px solid #cbd5e1;border-radius:6px;" placeholder="Enter clarification or resolution details..."></textarea></div>' +
              '<div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;margin-top:8px;">' +
              '<div class="fld"><label for="mqResponseStatus">Update Status</label>' +
              '<select id="mqResponseStatus"><option value="ANSWERED">Answered</option><option value="IN_PROGRESS">In Progress</option><option value="RESOLVED">Resolved</option><option value="CLOSED">Close Query</option></select></div>' +
              '<div class="fld"><label for="mqResponseFile">Attachment (Optional)</label>' +
              '<input type="file" id="mqResponseFile" accept=".pdf,.csv,.xlsx,.xls,.json,.txt,.png,.jpg"></div>' +
              "</div>" +
              '<div class="modal-actions" style="margin-top:12px;">' +
              '<button type="button" class="btn btn-secondary" id="mqThreadCancel">Cancel</button>' +
              '<button type="submit" class="btn btn-primary" id="mqThreadSubmit">Submit Response</button>' +
              "</div></form>";

        if (typeof window.openModal === "function") {
            window.openModal(
                "Query " + (q.queryCode || q.queryId) + " — " + (q.reportName || ""),
                '<div style="margin-bottom:10px;font-size:13px;color:#334155;">' +
                "<strong>Raised By:</strong> " + escapeHTML(q.raisedBy || "-") +
                " &nbsp;|&nbsp; <strong>Assigned To:</strong> " + escapeHTML(q.assignedTo || "-") +
                " &nbsp;|&nbsp; <strong>Status:</strong> " + escapeHTML(q.status || "-") +
                "<p style='margin:8px 0 0;padding:10px;background:#f1f5f9;border-radius:6px;'>" + escapeHTML(q.description || "") + "</p>" +
                "</div>" +
                attachmentsHtml +
                '<div style="margin-top:10px;"><strong>Response Thread</strong><div style="margin-top:6px;">' + responsesHtml + "</div></div>" +
                replyFormHtml,
                { wide: true }
            );

            const cancelBtn = document.getElementById("mqThreadCancel");
            if (cancelBtn && typeof window.closeModal === "function") {
                cancelBtn.addEventListener("click", window.closeModal);
            }
            const respondForm = document.getElementById("mqRespondForm");
            if (respondForm) {
                respondForm.addEventListener("submit", async function (ev) {
                    ev.preventDefault();
                    const text = document.getElementById("mqResponseText").value.trim();
                    const nextStatus = document.getElementById("mqResponseStatus").value;
                    const fileInput = document.getElementById("mqResponseFile");
                    const file = fileInput && fileInput.files && fileInput.files[0];
                    if (!text) return;

                    let respResult;
                    if (file) {
                        const fd = new FormData();
                        fd.append("responseText", text);
                        fd.append("responseType", "CLARIFICATION");
                        fd.append("status", nextStatus);
                        fd.append("file", file);
                        respResult = await window.BTApi.post("api/queries/" + encodeURIComponent(queryId) + "/respond", fd);
                    } else {
                        respResult = await window.BTApi.post("api/queries/" + encodeURIComponent(queryId) + "/respond", {
                            responseText: text,
                            responseType: "CLARIFICATION",
                            status: nextStatus
                        });
                    }
                    if (!respResult || !respResult.ok) {
                        showToast((respResult && respResult.message) || "Unable to submit response.");
                        return;
                    }
                    if (typeof window.closeModal === "function") window.closeModal();
                    showToast(respResult.message || "Response recorded.");
                    await renderModule();
                });
            }
        }
    }

    function bindEvents() {
        const root = document.getElementById("manageQueryApp");
        if (!root || root.dataset.initialized === "true") return;
        root.dataset.initialized = "true";

        root.addEventListener("click", function (event) {
            const button = event.target.closest("[data-mq-action]");
            if (!button || button.disabled) return;

            const action = button.dataset.mqAction;
            const queryId = button.dataset.queryId;

            if (action === "respond" && isServer()) {
                openQueryThreadModal(queryId);
            }
            if (action === "progress") {
                updateQueryStatus(queryId, "In Progress");
            }
            if (action === "close") {
                if (button.dataset.confirmPending === "true") {
                    button.dataset.confirmPending = "false";
                    updateQueryStatus(queryId, "Closed");
                } else {
                    button.dataset.confirmPending = "true";
                    button.textContent = "Confirm Close?";
                    showToast("Click 'Confirm Close?' again to close this query.");
                    window.setTimeout(function () {
                        if (button.isConnected && button.dataset.confirmPending === "true") {
                            button.dataset.confirmPending = "false";
                            button.textContent = "Close";
                        }
                    }, 4000);
                }
            }
        });

        document.getElementById("mqSearch")?.addEventListener("input", applyFilters);
        document.getElementById("mqStatusFilter")?.addEventListener("change", applyFilters);
        document.getElementById("mqPriorityFilter")?.addEventListener("change", applyFilters);
        document.getElementById("mqRefresh")?.addEventListener("click", function () {
            renderModule();
            showToast("Query list refreshed.");
        });

        window.addEventListener("storage", function (event) {
            if (event.key === STORAGE_KEY && !isServer()) {
                renderModule();
            }
        });
    }

    window.initManageQueryModule = function () {
        bindEvents();
        renderModule();
    };
})();