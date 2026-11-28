(function () {
  "use strict";

  function isServer() {
    return Boolean(window.BTApi && window.BTApi.isServerMode());
  }

  function getRepository() {
    window.baselTrackCalculationData = window.baselTrackCalculationData || {};
    window.baselTrackCalculationData.results = window.baselTrackCalculationData.results || [];
    return window.baselTrackCalculationData.results;
  }

  function escapeHTML(value) {
    return String(value ?? "").replace(/[&<>"']/g, (character) => {
      const entities = { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" };
      return entities[character];
    });
  }

  function escapeCsv(value) {
    return '"' + String(value ?? "").replace(/"/g, '""') + '"';
  }

  function downloadCsv(filename, rows) {
    const csv = rows.map((row) => row.map(escapeCsv).join(",")).join("\r\n");
    const blob = new Blob(["\uFEFF" + csv], { type: "text/csv;charset=utf-8;" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = filename;
    document.body.appendChild(link);
    link.click();
    link.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }

  function displayValue(value) {
    if (value === null || value === undefined || value === "") return "-";
    if (typeof value === "number") return value.toLocaleString("en-IN", { maximumFractionDigits: 2 });
    if (typeof value === "object") return JSON.stringify(value);
    return String(value);
  }

  function getStatus(record) { return String(record.status || "Unknown"); }
  function getType(record) { return String(record.type || "Unknown"); }
  function getPeriod(record) { return String(record.reportingPeriod || record.period || "-"); }
  function getBank(record) { return String(record.bank || record.bankName || "-"); }
  function getCalculationId(record) { return String(record.calculationId || "N/A"); }

  window.initCalculationRepositoryModule = function () {
    const root = document.getElementById("calculationRepositoryApp");
    if (!root) return;

    const bankFilter = root.querySelector("#repoBankFilter");
    const typeFilter = root.querySelector("#repoTypeFilter");
    const periodFilter = root.querySelector("#repoPeriodFilter");
    const statusFilter = root.querySelector("#repoStatusFilter");
    const searchInput = root.querySelector("#repoSearchInput");

    const tableBody = root.querySelector("#repoTableBody");
    const resultCount = root.querySelector("#repoResultCount");

    const detailsCard = root.querySelector("#repoDetailsCard");
    const detailsSubtitle = root.querySelector("#repoDetailsSubtitle");
    const detailsContent = root.querySelector("#repoDetailsContent");

    let messageBox = root.querySelector("#repoMessage");
    if (!messageBox) {
      messageBox = document.createElement("p");
      messageBox.id = "repoMessage";
      messageBox.className = "rwa-message";
      messageBox.hidden = true;
      const firstCard = root.querySelector(".repo-card");
      if (firstCard) firstCard.appendChild(messageBox);
    }

    let selectedCalculationId = null;
    let serverRecords = [];

    function showMessage(text, type) {
      messageBox.textContent = text;
      messageBox.className = "rwa-message " + (type || "success");
      messageBox.hidden = false;
      window.clearTimeout(messageBox._timer);
      messageBox._timer = window.setTimeout(() => { messageBox.hidden = true; }, 3500);
    }

    function activeSource() {
      return isServer() ? serverRecords : getRepository();
    }

    function getFilteredRecords() {
      const records = activeSource();
      const bank = bankFilter.value;
      const type = typeFilter.value;
      const period = periodFilter.value;
      const status = statusFilter.value;
      const search = searchInput.value.trim().toLowerCase();

      return records.filter((record) => {
        const matchesBank = bank === "All Banks" || getBank(record) === bank;
        const matchesType = type === "All Types" || getType(record) === type;
        const matchesPeriod = period === "All Periods" || getPeriod(record) === period;
        const matchesStatus = status === "All Statuses" || getStatus(record) === status;
        const searchableText = [getCalculationId(record), getBank(record), getType(record)].join(" ").toLowerCase();
        const matchesSearch = !search || searchableText.includes(search);
        return matchesBank && matchesType && matchesPeriod && matchesStatus && matchesSearch;
      });
    }

    function renderMetrics() {
      const records = activeSource();
      root.querySelector("#repoTotalCount").textContent = records.length;
      root.querySelector("#repoCompletedCount").textContent = records.filter((r) => getStatus(r).toLowerCase() === "completed").length;
      root.querySelector("#repoPendingCount").textContent = records.filter((r) => getStatus(r).toLowerCase() === "pending").length;
      root.querySelector("#repoFailedCount").textContent = records.filter((r) => getStatus(r).toLowerCase() === "failed").length;
    }

    function getStatusClass(status) {
      const normalized = status.toLowerCase();
      if (normalized === "completed") return "repo-status-completed";
      if (normalized === "pending") return "repo-status-pending";
      if (normalized === "failed") return "repo-status-failed";
      return "";
    }

    function renderTable() {
      const records = isServer() ? getFilteredRecords() : getFilteredRecords().slice().reverse();
      resultCount.textContent = "Showing " + records.length + " calculation(s)";

      if (records.length === 0) {
        tableBody.innerHTML = `
          <tr>
            <td colspan="8" class="repo-empty">No matching calculation results found.</td>
          </tr>
        `;
        return;
      }

      tableBody.innerHTML = records.map((record) => {
        const id = getCalculationId(record);
        const status = getStatus(record);
        return `
          <tr>
            <td>${escapeHTML(id)}</td>
            <td>${escapeHTML(getBank(record))}</td>
            <td>${escapeHTML(getType(record))}</td>
            <td>${escapeHTML(getPeriod(record))}</td>
            <td>${escapeHTML(record.businessDate || "-")}</td>
            <td>${escapeHTML(record.executionDate || "-")}</td>
            <td><span class="repo-status ${getStatusClass(status)}">${escapeHTML(status)}</span></td>
            <td>
              <div class="repo-row-actions">
                <button type="button" class="repo-action-btn" data-action="view" data-id="${escapeHTML(id)}">View</button>
                <button type="button" class="repo-action-btn" data-action="download" data-id="${escapeHTML(id)}">Download</button>
                <button type="button" class="repo-action-btn repo-delete-btn" data-action="delete" data-id="${escapeHTML(id)}">Delete</button>
              </div>
            </td>
          </tr>
        `;
      }).join("");
    }

    function buildRows(object) {
      if (Array.isArray(object)) {
        if (object.length === 0) return "<p>No details available.</p>";
        return object.map((item, idx) => `
          <div class="repo-detail-row">
            <span>${escapeHTML(item.component || item.category || ("Item #" + (idx + 1)))}</span>
            <strong>${escapeHTML(displayValue(item.value ?? item.calculatedRWA ?? item))}</strong>
          </div>
        `).join("");
      }
      const entries = Object.entries(object || {});
      if (entries.length === 0) return "<p>No details available.</p>";
      return entries.map(([key, value]) => `
        <div class="repo-detail-row">
          <span>${escapeHTML(key.replace(/([A-Z])/g, " $1").replace(/^./, (c) => c.toUpperCase()))}</span>
          <strong>${escapeHTML(displayValue(value))}</strong>
        </div>
      `).join("");
    }

    function renderDetails(record) {
      const metrics = record.metrics || {};
      const details = record.details || {};

      detailsSubtitle.textContent = getCalculationId(record) + " | " + getBank(record) + " | " + getType(record);
      const metadata = {
        "Calculation ID": getCalculationId(record),
        Bank: getBank(record),
        Type: getType(record),
        "Reporting Period": getPeriod(record),
        "Business Date": record.businessDate || "-",
        "Execution Date": record.executionDate || "-",
        Status: getStatus(record)
      };

      detailsContent.innerHTML = `
        <div class="repo-detail-section">
          <h4>Calculation Information</h4>
          ${buildRows(metadata)}
        </div>
        <div class="repo-detail-section">
          <h4>Calculation Metrics</h4>
          ${buildRows(metrics)}
        </div>
        <div class="repo-detail-section">
          <h4>Calculation Components</h4>
          ${buildRows(details)}
        </div>
      `;

      selectedCalculationId = getCalculationId(record);
      detailsCard.hidden = false;
      detailsCard.scrollIntoView({ behavior: "smooth", block: "start" });
    }

    function findRecord(id) {
      return activeSource().find((record) => getCalculationId(record) === String(id));
    }

    function getRecordCsvRows(record) {
      const rows = [
        ["Calculation ID", getCalculationId(record)],
        ["Bank Name", getBank(record)],
        ["Calculation Type", getType(record)],
        ["Reporting Period", getPeriod(record)],
        ["Business Date", record.businessDate || "-"],
        ["Execution Date", record.executionDate || "-"],
        ["Status", getStatus(record)],
        [],
        ["Section", "Component", "Value"]
      ];
      Object.entries(record.metrics || {}).forEach(([key, value]) => rows.push(["Metrics", key, displayValue(value)]));
      if (Array.isArray(record.details)) {
        record.details.forEach((item, idx) => rows.push(["Details", item.component || item.category || ("Item " + (idx + 1)), displayValue(item.value ?? item.calculatedRWA ?? item)]));
      } else {
        Object.entries(record.details || {}).forEach(([key, value]) => rows.push(["Details", key, displayValue(value)]));
      }
      return rows;
    }

    function downloadRecord(record) {
      const filename = getCalculationId(record).replace(/[^a-zA-Z0-9_-]/g, "_") + ".csv";
      downloadCsv(filename, getRecordCsvRows(record));
    }

    async function deleteRecord(id, button) {
      if (button.dataset.confirmDelete !== "true") {
        button.dataset.confirmDelete = "true";
        button.textContent = "Confirm?";
        window.setTimeout(() => {
          if (button && document.body.contains(button)) {
            delete button.dataset.confirmDelete;
            button.textContent = "Delete";
          }
        }, 3000);
        return;
      }

      if (isServer()) {
        try {
          const res = await window.BTApi.del("api/calc/results/" + encodeURIComponent(id));
          if (!res.ok) {
            showMessage(res.message || "Unable to delete calculation #" + id + ".", "error");
            return;
          }
          if (selectedCalculationId === String(id)) {
            selectedCalculationId = null;
            detailsCard.hidden = true;
            detailsContent.innerHTML = "";
          }
          showMessage(res.message || ("Calculation #" + id + " deleted."), "success");
          await loadFromServer();
        } catch (err) {
          showMessage("Network error while deleting calculation.", "error");
        }
        return;
      }

      const records = getRepository();
      const index = records.findIndex((record) => getCalculationId(record) === id);
      if (index === -1) return;
      records.splice(index, 1);
      if (selectedCalculationId === id) {
        selectedCalculationId = null;
        detailsCard.hidden = true;
        detailsContent.innerHTML = "";
      }
      renderAll();
    }

    function exportFilteredResults() {
      const records = getFilteredRecords();
      if (records.length === 0) {
        showMessage("There are no calculation results to export.", "error");
        return;
      }
      const rows = [["Calculation ID", "Bank Name", "Type", "Reporting Period", "Business Date", "Execution Date", "Status", "Metrics", "Details"]];
      records.forEach((record) => {
        rows.push([
          getCalculationId(record),
          getBank(record),
          getType(record),
          getPeriod(record),
          record.businessDate || "",
          record.executionDate || "",
          getStatus(record),
          JSON.stringify(record.metrics || {}),
          JSON.stringify(record.details || {})
        ]);
      });
      downloadCsv("BaselTrack_Calculation_Results.csv", rows);
    }

    function renderAll() {
      renderMetrics();
      renderTable();
    }

    async function loadBanksFilter() {
      if (!isServer()) return;
      try {
        const res = await window.BTApi.get("api/config/banks");
        if (res.ok && Array.isArray(res.data)) {
          const current = bankFilter.value;
          const names = Array.from(new Set(res.data.map((b) => b.bankName).filter(Boolean)));
          bankFilter.innerHTML = '<option value="All Banks">All Banks</option>' +
            names.map((name) => `<option value="${escapeHTML(name)}">${escapeHTML(name)}</option>`).join("");
          if (names.includes(current)) bankFilter.value = current;
        }
      } catch (e) {
        console.warn("Calc Repo: could not load bank filters", e);
      }
    }

    async function loadFromServer() {
      if (!isServer()) {
        renderAll();
        return;
      }
      try {
        const res = await window.BTApi.get("api/calc/results");
        if (res.ok && Array.isArray(res.data)) {
          serverRecords = res.data;
          const banks = Array.from(new Set(serverRecords.map(getBank).filter((b) => b && b !== "-")));
          const currentBank = bankFilter.value;
          banks.forEach((b) => {
            if (!bankFilter.querySelector('option[value="' + CSS.escape(b) + '"]')) {
              const opt = document.createElement("option");
              opt.value = b;
              opt.textContent = b;
              bankFilter.appendChild(opt);
            }
          });
          if (currentBank) bankFilter.value = currentBank;

          const periods = Array.from(new Set(serverRecords.map(getPeriod).filter((p) => p && p !== "-")));
          const currentPeriod = periodFilter.value;
          periods.forEach((p) => {
            if (!periodFilter.querySelector('option[value="' + CSS.escape(p) + '"]')) {
              const opt = document.createElement("option");
              opt.value = p;
              opt.textContent = p;
              periodFilter.appendChild(opt);
            }
          });
          if (currentPeriod) periodFilter.value = currentPeriod;
        }
      } catch (err) {
        showMessage("Could not load calculation repository from server.", "error");
      }
      renderAll();
    }

    function applyFilters() {
      renderTable();
    }

    if (root.dataset.initialized !== "true") {
      root.dataset.initialized = "true";
      [bankFilter, typeFilter, periodFilter, statusFilter].forEach((control) => {
        control.addEventListener("change", applyFilters);
      });
      root.querySelector("#repoSearchBtn").addEventListener("click", applyFilters);
      searchInput.addEventListener("keydown", (event) => { if (event.key === "Enter") applyFilters(); });
      root.querySelector("#repoClearBtn").addEventListener("click", () => {
        bankFilter.value = "All Banks";
        typeFilter.value = "All Types";
        periodFilter.value = "All Periods";
        statusFilter.value = "All Statuses";
        searchInput.value = "";
        renderTable();
      });
      root.querySelector("#repoExportBtn").addEventListener("click", exportFilteredResults);
      root.querySelector("#repoCloseDetailsBtn").addEventListener("click", () => {
        detailsCard.hidden = true;
        selectedCalculationId = null;
      });
      tableBody.addEventListener("click", (event) => {
        const button = event.target.closest("button[data-action]");
        if (!button) return;
        const action = button.dataset.action;
        const id = button.dataset.id;
        const record = findRecord(id);
        if (!record) {
          renderAll();
          return;
        }
        if (action === "view") {
          renderDetails(record);
        } else if (action === "download") {
          downloadRecord(record);
        } else if (action === "delete") {
          deleteRecord(id, button);
        }
      });
    }

    loadBanksFilter();
    loadFromServer();
  };
})();
