(function () {
    "use strict";

    window.baselTrackReconciliationData = window.baselTrackReconciliationData || {};
    const sharedData = window.baselTrackReconciliationData;

    sharedData.investigations = sharedData.investigations || [];
    sharedData.exceptions = sharedData.exceptions || [];
    sharedData.evidenceDocuments = sharedData.evidenceDocuments || [];
    sharedData.auditLogs = sharedData.auditLogs || [];

    let toastTimer = null;
    let serverDocuments = [];
    let serverCases = [];

    function isServer() {
        return Boolean(window.BTApi && window.BTApi.isServerMode());
    }

    function getAuditUser() {
        try {
            if (typeof window.getCurrentUser === "function") {
                const current = window.getCurrentUser();
                if (typeof current === "string") return current;
                if (current && current.name) return current.name;
                if (current && current.username) return current.username;
            }
        } catch (error) {
            console.warn("Could not read current user.", error);
        }
        return "Demo User";
    }

    function escapeHTML(value) {
        return String(value ?? "").replace(/[&<>"']/g, function (character) {
            return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#039;" }[character];
        });
    }

    function addAuditLog(action, reference, type, details) {
        sharedData.auditLogs.push({
            id: "AUD-" + Date.now() + "-" + Math.floor(Math.random() * 1000),
            timestamp: new Date().toLocaleString("en-IN"),
            module: "Evidence Repository",
            user: getAuditUser(),
            action: action,
            reference: reference,
            type: type || "INFO",
            status: type === "ERROR" ? "Failed" : "Completed",
            details: details || ""
        });
    }

    function showToast(message, isError) {
        const toast = document.getElementById("evToast");
        if (!toast) return;
        toast.textContent = message;
        toast.style.background = isError ? "#b91c1c" : "#166534";
        toast.classList.add("show");
        clearTimeout(toastTimer);
        toastTimer = setTimeout(function () { toast.classList.remove("show"); }, 2800);
    }

    function openModal(id) {
        const modal = document.getElementById(id);
        if (modal) modal.classList.add("active");
    }

    function closeModal(id) {
        const modal = document.getElementById(id);
        if (modal) modal.classList.remove("active");
    }

    function activeDocuments() {
        return isServer() ? serverDocuments : sharedData.evidenceDocuments;
    }

    function activeInvestigations() {
        return isServer() ? serverCases : sharedData.investigations;
    }

    function getInvestigation(caseId) {
        return activeInvestigations().find(function (item) {
            return String(item.investigationId ?? item.id) === String(caseId) || String(item.id) === String(caseId);
        });
    }

    function getNextDocumentId() {
        const highest = sharedData.evidenceDocuments.reduce(function (max, item) {
            const match = String(item.id || "").match(/^DOC(\d+)$/);
            return match ? Math.max(max, Number(match[1])) : max;
        }, 0);
        return "DOC" + String(highest + 1).padStart(3, "0");
    }

    function getStatusClass(status) {
        return { PENDING: "pending", VERIFIED: "verified", REJECTED: "rejected" }[status] || "";
    }

    function renderCaseOptions() {
        const select = document.getElementById("evCaseSelect");
        if (!select) return;
        const previousValue = select.value;
        const cases = activeInvestigations();

        select.innerHTML = `
            <option value="">Select Investigation Case</option>
            ${cases.map(function (item) {
                const optVal = item.investigationId ?? item.id;
                return `<option value="${escapeHTML(optVal)}">${escapeHTML(item.id)} - ${escapeHTML(item.metric)} (${escapeHTML(item.exceptionId)})</option>`;
            }).join("")}
        `;

        if (cases.some(item => String(item.investigationId ?? item.id) === String(previousValue))) {
            select.value = previousValue;
        }
    }

    function renderMetrics() {
        const documents = activeDocuments();
        document.getElementById("evTotalCount").textContent = documents.length;
        document.getElementById("evVerifiedCount").textContent = documents.filter(item => item.status === "VERIFIED").length;
        document.getElementById("evPendingCount").textContent = documents.filter(item => item.status === "PENDING").length;
        document.getElementById("evRejectedCount").textContent = documents.filter(item => item.status === "REJECTED").length;
        document.getElementById("evCasesCount").textContent = activeInvestigations().length;
        document.getElementById("evExceptionsCount").textContent = new Set(documents.map(item => item.exceptionId)).size;
    }

    function renderTable() {
        const tbody = document.getElementById("evTableBody");
        if (!tbody) return;

        const search = document.getElementById("evSearch").value.trim().toLowerCase();
        const statusFilter = document.getElementById("evStatusFilter").value;
        const docs = activeDocuments();

        const filtered = docs.filter(function (item) {
            const searchable = [item.id, item.caseId, item.exceptionId, item.fileName, item.documentType, item.description, item.uploadedBy].join(" ").toLowerCase();
            const matchesSearch = !search || searchable.includes(search);
            const matchesStatus = statusFilter === "ALL" || item.status === statusFilter;
            return matchesSearch && matchesStatus;
        });

        if (filtered.length === 0) {
            tbody.innerHTML = `
                <tr>
                    <td colspan="9" class="ev-empty">
                        ${docs.length === 0 ? "No documents have been added yet." : "No documents match the selected filters."}
                    </td>
                </tr>
            `;
            return;
        }

        tbody.innerHTML = filtered.map(function (item) {
            const statusClass = getStatusClass(item.status);
            const actionId = item.evidenceId ?? item.id;
            return `
                <tr>
                    <td><strong>${escapeHTML(item.id)}</strong></td>
                    <td>${escapeHTML(item.caseId)}</td>
                    <td>${escapeHTML(item.exceptionId)}</td>
                    <td>${escapeHTML(item.fileName)}</td>
                    <td>${escapeHTML(item.documentType)}</td>
                    <td>${escapeHTML(item.description || "-")}</td>
                    <td>${escapeHTML(item.uploadedBy)}</td>
                    <td><span class="ev-status ${statusClass}">${escapeHTML(item.status)}</span></td>
                    <td>
                        <button class="ev-action-btn" data-action="view" data-id="${escapeHTML(actionId)}">View</button>
                        ${item.status === "PENDING" ? `
                            <button class="ev-action-btn" data-action="verify" data-id="${escapeHTML(actionId)}">Verify</button>
                            <button class="ev-action-btn reject" data-action="reject" data-id="${escapeHTML(actionId)}">Reject</button>
                        ` : ""}
                        <button class="ev-action-btn delete" data-action="delete" data-id="${escapeHTML(actionId)}">Delete</button>
                    </td>
                </tr>
            `;
        }).join("");
    }

    function render() {
        renderMetrics();
        renderTable();
        renderCaseOptions();
    }

    function findDocument(documentId) {
        return activeDocuments().find(function (entry) {
            return String(entry.evidenceId ?? entry.id) === String(documentId) || String(entry.id) === String(documentId);
        });
    }

    async function loadFromServer() {
        if (!isServer()) {
            render();
            return;
        }
        try {
            const [evRes, invRes] = await Promise.all([
                window.BTApi.get("api/reconciliation/evidence"),
                window.BTApi.get("api/reconciliation/investigations")
            ]);
            if (evRes.ok && Array.isArray(evRes.data)) serverDocuments = evRes.data;
            if (invRes.ok && Array.isArray(invRes.data)) serverCases = invRes.data;
        } catch (err) {
            showToast("Could not load evidence repository from server.", true);
        }
        render();
    }

    async function addDocument() {
        const caseId = document.getElementById("evCaseSelect").value;
        const fileInput = document.getElementById("evFileInput");
        const documentType = document.getElementById("evDocumentType").value;
        const description = document.getElementById("evDescription").value.trim();
        const file = fileInput.files && fileInput.files[0];

        if (!caseId) { showToast("Select an investigation case.", true); return; }
        const investigation = getInvestigation(caseId);
        if (!investigation) { showToast("The selected investigation case was not found.", true); return; }
        if (!file) { showToast("Choose a document first.", true); return; }
        if (!documentType) { showToast("Select a document type.", true); return; }

        const allowedExtensions = ["pdf", "doc", "docx", "xls", "xlsx", "csv", "png", "jpg", "jpeg"];
        const extension = file.name.split(".").pop().toLowerCase();
        if (!allowedExtensions.includes(extension)) {
            showToast("This file type is not supported.", true);
            return;
        }

        if (isServer()) {
            const saveBtn = document.getElementById("evSaveDocument");
            saveBtn.disabled = true;
            try {
                const fd = new FormData();
                fd.append("investigationId", String(investigation.investigationId));
                fd.append("documentName", file.name);
                fd.append("documentType", documentType);
                fd.append("description", description);
                fd.append("file", file);

                const res = await window.BTApi.post("api/reconciliation/evidence", fd);
                if (!res.ok) {
                    showToast(res.message || "Failed to upload evidence document.", true);
                    return;
                }
                document.getElementById("evFileInput").value = "";
                document.getElementById("evDocumentType").value = "";
                document.getElementById("evDescription").value = "";
                document.getElementById("evCaseSelect").value = "";
                closeModal("evAddModal");
                await loadFromServer();
                showToast("Evidence document uploaded and checksum recorded.");
            } catch (err) {
                showToast("Network error while uploading evidence.", true);
            } finally {
                saveBtn.disabled = false;
            }
            return;
        }

        const documentRecord = {
            id: getNextDocumentId(),
            caseId: investigation.id,
            exceptionId: investigation.exceptionId,
            fileName: file.name,
            fileSize: file.size,
            documentType: documentType,
            description: description,
            uploadedBy: getAuditUser(),
            uploadedAt: new Date().toISOString(),
            status: "PENDING",
            rejectionReason: "",
            verifiedBy: "",
            verifiedAt: null
        };
        sharedData.evidenceDocuments.push(documentRecord);
        addAuditLog("Evidence Document Added", documentRecord.id + "/" + documentRecord.caseId, "SUCCESS", "Document metadata added for " + documentRecord.fileName);

        document.getElementById("evFileInput").value = "";
        document.getElementById("evDocumentType").value = "";
        document.getElementById("evDescription").value = "";
        document.getElementById("evCaseSelect").value = "";
        closeModal("evAddModal");
        render();
        showToast("Evidence document added successfully.");
    }

    async function verifyDocument(documentId, button) {
        const item = findDocument(documentId);
        if (!item || item.status !== "PENDING") return;

        if (button.dataset.confirmVerify !== "true") {
            button.dataset.confirmVerify = "true";
            button.textContent = "Confirm Verify";
            window.setTimeout(function () {
                if (button && document.body.contains(button)) {
                    delete button.dataset.confirmVerify;
                    button.textContent = "Verify";
                }
            }, 3000);
            return;
        }

        if (isServer()) {
            try {
                const res = await window.BTApi.post("api/reconciliation/evidence/" + encodeURIComponent(item.evidenceId) + "/verify", {});
                if (!res.ok) {
                    showToast(res.message || "Unable to verify evidence.", true);
                    return;
                }
                await loadFromServer();
                showToast("Evidence document verified.");
            } catch (err) {
                showToast("Network error while verifying evidence.", true);
            }
            return;
        }

        item.status = "VERIFIED";
        item.verifiedBy = getAuditUser();
        item.verifiedAt = new Date().toISOString();
        item.rejectionReason = "";
        addAuditLog("Evidence Verified", item.id + "/" + item.caseId, "SUCCESS", "Evidence document verified: " + item.fileName);
        render();
        showToast("Evidence document verified.");
    }

    function openRejectModal(documentId) {
        const item = findDocument(documentId);
        if (!item || item.status !== "PENDING") return;

        const detailsEl = document.getElementById("evDetailsContent");
        detailsEl.innerHTML = `
            <div class="ev-form-group">
                <label>Reject Evidence Document</label>
                <div><strong>${escapeHTML(item.id)}</strong> — ${escapeHTML(item.fileName)}</div>
            </div>
            <div class="ev-form-group">
                <label for="evRejectReasonInput">Rejection Reason</label>
                <textarea id="evRejectReasonInput" rows="3" placeholder="Enter detailed reason for rejecting this evidence document"></textarea>
            </div>
            <div class="ev-form-group" style="display:flex;gap:10px;justify-content:flex-end;">
                <button type="button" class="ev-action-btn reject" id="evRejectSubmitBtn">Confirm Rejection</button>
            </div>
        `;
        openModal("evDetailsModal");

        document.getElementById("evRejectSubmitBtn").addEventListener("click", async function () {
            const reason = document.getElementById("evRejectReasonInput").value.trim();
            if (!reason) {
                showToast("A rejection reason is required.", true);
                return;
            }
            if (isServer()) {
                try {
                    const res = await window.BTApi.post(
                        "api/reconciliation/evidence/" + encodeURIComponent(item.evidenceId) + "/reject",
                        { reason: reason }
                    );
                    if (!res.ok) {
                        showToast(res.message || "Unable to reject evidence.", true);
                        return;
                    }
                    closeModal("evDetailsModal");
                    await loadFromServer();
                    showToast("Evidence document rejected.");
                } catch (err) {
                    showToast("Network error while rejecting evidence.", true);
                }
                return;
            }

            item.status = "REJECTED";
            item.rejectionReason = reason;
            addAuditLog("Evidence Rejected", item.id + "/" + item.caseId, "WARNING", "Rejected " + item.fileName + ". Reason: " + reason);
            closeModal("evDetailsModal");
            render();
            showToast("Evidence document rejected.");
        });
    }

    async function deleteDocument(documentId, button) {
        const item = findDocument(documentId);
        if (!item) return;

        if (button.dataset.confirmDelete !== "true") {
            button.dataset.confirmDelete = "true";
            button.textContent = "Confirm?";
            window.setTimeout(function () {
                if (button && document.body.contains(button)) {
                    delete button.dataset.confirmDelete;
                    button.textContent = "Delete";
                }
            }, 3000);
            return;
        }

        if (isServer()) {
            try {
                const res = await window.BTApi.del("api/reconciliation/evidence/" + encodeURIComponent(item.evidenceId));
                if (!res.ok) {
                    showToast(res.message || "Unable to delete evidence document.", true);
                    return;
                }
                await loadFromServer();
                showToast("Evidence document deleted.");
            } catch (err) {
                showToast("Network error while deleting evidence document.", true);
            }
            return;
        }

        const index = sharedData.evidenceDocuments.indexOf(item);
        if (index >= 0) sharedData.evidenceDocuments.splice(index, 1);
        addAuditLog("Evidence Document Deleted", item.id + "/" + item.caseId, "WARNING", "Deleted document metadata for " + item.fileName);
        render();
        showToast("Evidence document deleted.");
    }

    function viewDocument(documentId) {
        const item = findDocument(documentId);
        if (!item) return;

        const downloadHtml = isServer() && item.evidenceId
            ? `<div class="ev-form-group"><label>Stored File</label><div><a class="ev-action-btn" href="api/reconciliation/evidence/${encodeURIComponent(item.evidenceId)}/download" download="${escapeHTML(item.fileName)}">Download Original File</a></div></div>`
            : "";

        document.getElementById("evDetailsContent").innerHTML = `
            <div class="ev-form-group"><label>Document ID</label><div>${escapeHTML(item.id)}</div></div>
            <div class="ev-form-group"><label>File Name</label><div>${escapeHTML(item.fileName)}</div></div>
            <div class="ev-form-group"><label>Investigation Case</label><div>${escapeHTML(item.caseId)}</div></div>
            <div class="ev-form-group"><label>Related Exception</label><div>${escapeHTML(item.exceptionId)}</div></div>
            <div class="ev-form-group"><label>Document Type</label><div>${escapeHTML(item.documentType)}</div></div>
            <div class="ev-form-group"><label>Description</label><div>${escapeHTML(item.description || "-")}</div></div>
            <div class="ev-form-group"><label>Uploaded By</label><div>${escapeHTML(item.uploadedBy)}</div></div>
            <div class="ev-form-group"><label>Uploaded On</label><div>${escapeHTML(item.uploadedAt ? new Date(item.uploadedAt).toLocaleString("en-IN") : "-")}</div></div>
            <div class="ev-form-group"><label>File Size</label><div>${(Number(item.fileSize || 0) / 1024).toFixed(2)} KB</div></div>
            <div class="ev-form-group"><label>Status</label><div>${escapeHTML(item.status)}</div></div>
            ${item.checksum ? `<div class="ev-form-group"><label>SHA-256 Checksum</label><div style="word-break:break-all;font-size:12px;">${escapeHTML(item.checksum)}</div></div>` : ""}
            ${item.verifiedBy ? `<div class="ev-form-group"><label>Verified By</label><div>${escapeHTML(item.verifiedBy)}</div></div>` : ""}
            ${item.rejectionReason ? `<div class="ev-form-group"><label>Rejection Reason</label><div>${escapeHTML(item.rejectionReason)}</div></div>` : ""}
            ${downloadHtml}
        `;
        openModal("evDetailsModal");
    }

    function bindEvents() {
        document.getElementById("evAddDocumentBtn").addEventListener("click", function () {
            renderCaseOptions();
            if (activeInvestigations().length === 0) {
                showToast("Create an investigation case first.", true);
                return;
            }
            openModal("evAddModal");
        });

        document.getElementById("evSaveDocument").addEventListener("click", addDocument);
        document.getElementById("evAddClose").addEventListener("click", function () { closeModal("evAddModal"); });
        document.getElementById("evAddCancel").addEventListener("click", function () { closeModal("evAddModal"); });
        document.getElementById("evDetailsClose").addEventListener("click", function () { closeModal("evDetailsModal"); });
        document.getElementById("evDetailsDone").addEventListener("click", function () { closeModal("evDetailsModal"); });
        document.getElementById("evSearch").addEventListener("input", renderTable);
        document.getElementById("evStatusFilter").addEventListener("change", renderTable);

        document.getElementById("evTableBody").addEventListener("click", function (event) {
            const button = event.target.closest("button[data-action]");
            if (!button) return;
            const action = button.dataset.action;
            const documentId = button.dataset.id;
            if (action === "view") viewDocument(documentId);
            if (action === "verify") verifyDocument(documentId, button);
            if (action === "reject") openRejectModal(documentId);
            if (action === "delete") deleteDocument(documentId, button);
        });

        document.querySelectorAll("#evidenceRepositoryApp .ev-modal").forEach(function (modal) {
            modal.addEventListener("click", function (event) {
                if (event.target === modal) modal.classList.remove("active");
            });
        });
    }

    window.initEvidenceRepositoryModule = function () {
        const app = document.getElementById("evidenceRepositoryApp");
        if (!app) return;
        if (app.dataset.initialized !== "true") {
            app.dataset.initialized = "true";
            bindEvents();
        }
        loadFromServer();
    };
})();
