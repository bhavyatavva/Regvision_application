(function () {
    "use strict";

    const DEMO_STAGES = [
        { status: "Submitted", owner: "Maker" },
        { status: "Risk Review", owner: "Risk Analyst" },
        { status: "Finance Review", owner: "Finance Approver" },
        { status: "Compliance Review", owner: "Compliance Officer" },
        { status: "Final Approval", owner: "Senior Manager" },
        { status: "Published", owner: "Published" }
    ];

    let currentStage = 1;
    let app;
    let instances = [];
    let selectedInstanceId = null;

    function $(id) {
        return app ? app.querySelector("#" + id) : null;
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

    function isServer() {
        return Boolean(window.BTApi && window.BTApi.isServerMode());
    }

    function ensureServerControls() {
        if (!app) return;
        const container = $("workflowContainer");
        if (!container || $("wfServerToolbar")) return;

        const toolbar = document.createElement("div");
        toolbar.id = "wfServerToolbar";
        toolbar.style.cssText = "display:flex;flex-wrap:wrap;gap:12px;align-items:flex-end;justify-content:space-between;margin:16px 0 8px;padding:14px 16px;background:#f8fafc;border:1px solid #e2e8f0;border-radius:10px;";
        toolbar.innerHTML =
            '<div style="flex:1 1 280px;">' +
            '<label for="wfInstanceSelect" style="display:block;font-size:12px;font-weight:600;color:#475569;margin-bottom:4px;">Active Workflow Instance</label>' +
            '<select id="wfInstanceSelect" style="width:100%;padding:8px 10px;border:1px solid #cbd5e1;border-radius:6px;background:#fff;font-size:13px;"></select>' +
            '</div>' +
            '<div style="flex:1 1 260px;">' +
            '<label for="wfRemarksInput" style="display:block;font-size:12px;font-weight:600;color:#475569;margin-bottom:4px;">Approval / Rework Remarks</label>' +
            '<input type="text" id="wfRemarksInput" maxlength="500" placeholder="Enter review notes or comments..." style="width:100%;padding:8px 10px;border:1px solid #cbd5e1;border-radius:6px;background:#fff;font-size:13px;">' +
            '</div>' +
            '<div style="display:flex;gap:8px;align-items:center;">' +
            '<button type="button" class="primary" id="wfRefreshBtn" style="padding:8px 14px;border-radius:6px;cursor:pointer;">Refresh</button>' +
            '</div>';
        container.parentNode.insertBefore(toolbar, container);

        const btnGroup = app.querySelector(".workflow-buttons");
        if (btnGroup && !$("wfRejectBtn")) {
            const rejectBtn = document.createElement("button");
            rejectBtn.type = "button";
            rejectBtn.id = "wfRejectBtn";
            rejectBtn.className = "primary rework-btn";
            rejectBtn.style.background = "#991b1b";
            rejectBtn.textContent = "Reject";
            btnGroup.appendChild(rejectBtn);

            const resubmitBtn = document.createElement("button");
            resubmitBtn.type = "button";
            resubmitBtn.id = "wfResubmitBtn";
            resubmitBtn.className = "primary approve-btn";
            resubmitBtn.style.background = "#1d4ed8";
            resubmitBtn.hidden = true;
            resubmitBtn.textContent = "Resubmit Report";
            btnGroup.appendChild(resubmitBtn);
        }

        const details = app.querySelector(".workflow-details");
        if (details && !$("wfReportLabel")) {
            const p = document.createElement("p");
            p.innerHTML = '<strong>Report:</strong> <span id="wfReportLabel">-</span>';
            details.insertBefore(p, details.firstChild);
            const dueP = Array.from(details.querySelectorAll("p")).find(function (el) {
                return el.textContent.includes("Due Date:");
            });
            if (dueP) {
                dueP.innerHTML = '<strong>Due Date:</strong> <span id="wfDueDate">-</span>';
            }
        }
    }

    async function loadServerWorkflows(preferredId) {
        ensureServerControls();
        const select = $("wfInstanceSelect");
        const res = await window.BTApi.get("api/workflow/instances");
        if (!res || !res.ok) {
            notify((res && res.message) || "Unable to load workflow instances.");
            return;
        }
        instances = Array.isArray(res.data) ? res.data : [];
        if (!instances.length) {
            if (select) {
                select.innerHTML = '<option value="">No workflow instances available</option>';
            }
            renderEmptyServerState();
            return;
        }

        if (select) {
            select.innerHTML = instances.map(function (wi) {
                const label = (wi.latestReportCode || wi.reportRequestCode || ("WF-" + wi.workflowInstanceId)) +
                    " — " + (wi.reportName || "Regulatory Report") +
                    " [" + (wi.workflowStatus || "PENDING") + "]";
                return '<option value="' + escapeHtml(wi.workflowInstanceId) + '">' + escapeHtml(label) + "</option>";
            }).join("");
        }

        const chosen = instances.find(function (w) {
            return String(w.workflowInstanceId) === String(preferredId || selectedInstanceId);
        }) || instances[0];

        selectedInstanceId = chosen.workflowInstanceId;
        if (select) select.value = String(selectedInstanceId);
        renderServerInstance(chosen);
    }

    function renderEmptyServerState() {
        const container = $("workflowContainer");
        if (container) {
            container.innerHTML =
                '<div style="padding:18px;color:#475569;text-align:center;width:100%;">' +
                "No workflow instances initiated yet. Generate a report and submit it for approval." +
                "</div>";
        }
        if ($("wfReportLabel")) $("wfReportLabel").textContent = "-";
        if ($("currentOwner")) $("currentOwner").textContent = "-";
        if ($("currentStatus")) $("currentStatus").textContent = "No Active Workflow";
        if ($("wfDueDate")) $("wfDueDate").textContent = "-";
        if ($("approveBtn")) $("approveBtn").disabled = true;
        if ($("reworkBtn")) $("reworkBtn").disabled = true;
        if ($("wfRejectBtn")) $("wfRejectBtn").disabled = true;
        if ($("wfResubmitBtn")) $("wfResubmitBtn").hidden = true;
        const tbody = $("historyTable");
        if (tbody) {
            tbody.innerHTML = '<tr><td colspan="4" style="text-align:center;color:#64748b;">No approval history yet.</td></tr>';
        }
    }

    function renderServerInstance(wi) {
        const container = $("workflowContainer");
        const stages = Array.isArray(wi.stages) && wi.stages.length
            ? wi.stages.slice()
            : [
                { stageOrder: 1, stageName: "Preparation", roleCode: "rra", roleName: "Regulatory Reporting Analyst" },
                { stageOrder: 2, stageName: "Finance Certification", roleCode: "finance", roleName: "Finance Approver" },
                { stageOrder: 3, stageName: "Compliance Review", roleCode: "compliance", roleName: "Compliance Officer" },
                { stageOrder: 4, stageName: "Final Approval", roleCode: "manager", roleName: "Senior Manager" }
            ];

        const status = String(wi.workflowStatus || "");
        const reportStatus = String(wi.latestReportStatus || "");
        const isCompleted = status === "APPROVED" || reportStatus === "PUBLISHED" || reportStatus === "APPROVED";
        const isRejected = status === "REJECTED" || status === "CANCELLED";
        const isRework = status === "REWORK_REQUIRED";

        const allSteps = stages.map(function (s) {
            return { name: s.stageName, order: s.stageOrder, roleCode: s.roleCode };
        });
        allSteps.push({ name: "Published", order: allSteps.length + 1, roleCode: "" });

        const activeIdx = isCompleted
            ? allSteps.length - 1
            : (isRework ? 0 : Math.max(0, stages.findIndex(function (s) { return s.stageId === wi.currentStageId; })));

        if (container) {
            container.innerHTML = allSteps.map(function (step, idx) {
                let cls = "workflow-step";
                let badge = String(idx + 1);
                if (isCompleted || idx < activeIdx) {
                    cls += " completed";
                    badge = "✓";
                } else if (idx === activeIdx && !isRejected) {
                    cls += " current";
                }
                const line = idx < allSteps.length - 1
                    ? '<div class="workflow-line' + (isCompleted || idx < activeIdx ? " completed" : "") + '"></div>'
                    : "";
                return (
                    '<div class="' + cls + '">' +
                    '<div class="circle">' + badge + "</div>" +
                    "<p>" + escapeHtml(step.name) + "</p>" +
                    "</div>" + line
                );
            }).join("");
        }

        if ($("wfReportLabel")) {
            $("wfReportLabel").textContent =
                (wi.latestReportCode || wi.reportRequestCode || "") + " — " + (wi.reportName || "-") +
                (wi.latestReportStatus ? " (" + wi.latestReportStatus + ")" : "");
        }
        if ($("currentOwner")) {
            $("currentOwner").textContent = wi.assignedRoleName
                ? wi.assignedRoleName + (wi.assignedUserName ? " (" + wi.assignedUserName + ")" : "")
                : "-";
        }
        if ($("currentStatus")) {
            $("currentStatus").textContent = wi.currentStageName
                ? wi.currentStageName + " · " + status.replace(/_/g, " ")
                : status;
        }
        if ($("wfDueDate")) {
            $("wfDueDate").textContent = wi.dueDate || "-";
        }

        const role = typeof window.getCurrentRole === "function" ? window.getCurrentRole() : "";
        const canActOnStage = !isCompleted && !isRejected && !isRework &&
            wi.assignedRoleCode && role.toLowerCase() === String(wi.assignedRoleCode).toLowerCase();
        const isLastStage = activeIdx === stages.length - 1;

        const approveBtn = $("approveBtn");
        const reworkBtn = $("reworkBtn");
        const rejectBtn = $("wfRejectBtn");
        const resubmitBtn = $("wfResubmitBtn");

        if (approveBtn) {
            approveBtn.disabled = !canActOnStage;
            approveBtn.textContent = isCompleted
                ? (reportStatus === "PUBLISHED" ? "Published" : "Approved")
                : (isLastStage ? "Approve & Publish" : "Approve & Move Next");
            approveBtn.title = canActOnStage
                ? "Approve current stage"
                : ("Awaiting " + (wi.assignedRoleName || "assigned approver"));
        }
        if (reworkBtn) {
            reworkBtn.disabled = !canActOnStage;
        }
        if (rejectBtn) {
            rejectBtn.disabled = !canActOnStage;
        }
        if (resubmitBtn) {
            const canResubmit = isRework && (role === "rra" || role === "manager" || role === "regulatoryAdmin");
            resubmitBtn.hidden = !canResubmit;
            resubmitBtn.disabled = !canResubmit;
        }

        const historyBody = $("historyTable");
        if (historyBody) {
            const hist = Array.isArray(wi.history) ? wi.history : [];
            if (!hist.length) {
                historyBody.innerHTML = '<tr><td colspan="4" style="text-align:center;color:#64748b;">No transitions recorded yet.</td></tr>';
            } else {
                historyBody.innerHTML = hist.map(function (h) {
                    const dec = String(h.decision || h.transitionType || h.toStatus || "UPDATED");
                    const cls = (dec.includes("REWORK") || dec.includes("REJECT")) ? "rework" : "approved";
                    const stageLabel = h.toStageName || h.fromStageName || h.toStatus || "-";
                    const userLabel = h.actionByName || "System";
                    const ts = h.transitionedAt ? new Date(h.transitionedAt).toLocaleString() : "-";
                    const actionText = dec + (h.remarks ? " — " + h.remarks : "");
                    return (
                        "<tr>" +
                        "<td>" + escapeHtml(stageLabel) + "</td>" +
                        "<td>" + escapeHtml(userLabel) + "</td>" +
                        '<td class="' + cls + '">' + escapeHtml(actionText) + "</td>" +
                        "<td>" + escapeHtml(ts) + "</td>" +
                        "</tr>"
                    );
                }).join("");
            }
        }
    }

    async function performServerAction(action) {
        if (!selectedInstanceId) return;
        const remarksEl = $("wfRemarksInput");
        const comments = remarksEl ? remarksEl.value.trim() : "";

        if ((action === "rework" || action === "reject") && !comments) {
            notify("Please enter remarks before sending back for rework or rejecting.");
            if (remarksEl) remarksEl.focus();
            return;
        }

        const current = instances.find(function (w) { return w.workflowInstanceId === selectedInstanceId; });
        const stages = current && Array.isArray(current.stages) ? current.stages : [];
        const isFinalStage = stages.length > 0 && current && current.currentStageId === stages[stages.length - 1].stageId;

        const payload = action === "approve"
            ? { comments: comments || "Approved", publish: isFinalStage }
            : { comments: comments };

        const res = await window.BTApi.post("api/workflow/instances/" + selectedInstanceId + "/" + action, payload);
        if (!res || !res.ok) {
            notify((res && res.message) || "Workflow action could not be completed.");
            return;
        }
        if (remarksEl) remarksEl.value = "";
        notify(res.message || "Workflow updated.");
        await loadServerWorkflows(selectedInstanceId);
    }

    /* Offline / file:// demo fallback */
    function approveDemoStage() {
        if (currentStage >= DEMO_STAGES.length - 1) {
            notify("Report Already Published");
            return;
        }
        addDemoHistory(DEMO_STAGES[currentStage].status, DEMO_STAGES[currentStage].owner, "Approved");
        currentStage++;
        updateDemoWorkflow();
        if (DEMO_STAGES[currentStage].status === "Published") {
            addDemoHistory("Published", "System", "Published");
            notify("Report Published Successfully");
        }
    }

    function sendDemoRework() {
        if (DEMO_STAGES[currentStage].status === "Published") {
            notify("Published Report Cannot Be Sent For Rework");
            return;
        }
        addDemoHistory(DEMO_STAGES[currentStage].status, DEMO_STAGES[currentStage].owner, "Rework");
        currentStage = 0;
        updateDemoWorkflow();
        notify("Report Sent Back To Maker");
    }

    function updateDemoWorkflow() {
        const steps = app.querySelectorAll(".workflow-step");
        const lines = app.querySelectorAll(".workflow-line");

        steps.forEach(function (step, index) {
            step.classList.remove("completed", "current");
            if (index < currentStage) step.classList.add("completed");
            if (index === currentStage) {
                step.classList.add(currentStage === DEMO_STAGES.length - 1 ? "completed" : "current");
            }
        });
        lines.forEach(function (line, index) {
            line.classList.toggle("completed", index < currentStage);
        });

        $("currentOwner").textContent = DEMO_STAGES[currentStage].owner;
        $("currentStatus").textContent = DEMO_STAGES[currentStage].status;
        const finished = currentStage === DEMO_STAGES.length - 1;
        $("approveBtn").disabled = finished;
        $("reworkBtn").disabled = finished;
        $("approveBtn").textContent = finished ? "Published" : "Approve & Move Next";
    }

    function addDemoHistory(stage, user, action) {
        const table = $("historyTable");
        const row = table.insertRow(0);
        const cls = action === "Rework" ? "rework" : "approved";
        [stage, user, action, new Date().toLocaleString()].forEach(function (value, index) {
            const cell = row.insertCell();
            cell.textContent = value;
            if (index === 2) cell.className = cls;
        });
    }

    function handleClick(event) {
        const crumb = event.target.closest("[data-wf-crumb]");
        if (crumb && app.contains(crumb)) {
            if (crumb.dataset.wfCrumb === "workspace" && typeof window.setActivePage === "function") {
                window.setActivePage("dashboard");
            }
            return;
        }
        const button = event.target.closest("button");
        if (!button || !app.contains(button)) return;

        if (isServer()) {
            if (button.id === "wfRefreshBtn") loadServerWorkflows(selectedInstanceId);
            if (button.id === "approveBtn") performServerAction("approve");
            if (button.id === "reworkBtn") performServerAction("rework");
            if (button.id === "wfRejectBtn") performServerAction("reject");
            if (button.id === "wfResubmitBtn") performServerAction("resubmit");
            return;
        }

        if (button.id === "approveBtn") approveDemoStage();
        if (button.id === "reworkBtn") sendDemoRework();
    }

    function handleChange(event) {
        if (event.target.id === "wfInstanceSelect") {
            selectedInstanceId = Number(event.target.value);
            const found = instances.find(function (w) {
                return String(w.workflowInstanceId) === String(selectedInstanceId);
            });
            if (found) renderServerInstance(found);
        }
    }

    function initWorkflowModule() {
        app = document.getElementById("workflowApp");
        if (!app) return;
        if (app.dataset.initialized !== "true") {
            app.dataset.initialized = "true";
            app.addEventListener("click", handleClick);
            app.addEventListener("change", handleChange);
        }
        if (isServer()) {
            loadServerWorkflows(selectedInstanceId);
        } else {
            updateDemoWorkflow();
        }
    }

    window.initWorkflowModule = initWorkflowModule;
    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", function () {
            if (document.getElementById("workflowApp")) initWorkflowModule();
        });
    } else if (document.getElementById("workflowApp")) {
        initWorkflowModule();
    }
})();
