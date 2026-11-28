(function () {
  "use strict";

  window.baselTrackCalculationData = window.baselTrackCalculationData || {};
  if (!Array.isArray(window.baselTrackCalculationData.results)) {
    window.baselTrackCalculationData.results = [];
  }

  function isServer() {
    return Boolean(window.BTApi && window.BTApi.isServerMode());
  }

  window.initRWACalculationModule = function () {
    const app = document.getElementById("rwaCalculationApp");
    if (!app) return;

    const periodInput = app.querySelector("#rwaPeriod");
    const bankInput = app.querySelector("#rwaBank");
    const dateInput = app.querySelector("#rwaBusinessDate");

    const calculateBtn = app.querySelector("#rwaCalculateBtn");
    const resetBtn = app.querySelector("#rwaResetBtn");
    const exportBtn = app.querySelector("#rwaExportBtn");

    const resultsSection = app.querySelector("#rwaResults");
    const messageBox = app.querySelector("#rwaMessage");

    let currentResult = null;
    let defaultBank = "HDFC Bank";

    const exposureData = [
      { category: "Credit Risk", type: "Corporate Loans", amount: 1000, weight: 75 },
      { category: "Market Risk", type: "Trading Book", amount: 300, weight: 50 },
      { category: "Operational Risk", type: "Business Operations", amount: 250, weight: 50 }
    ];

    function formatNumber(value) {
      return Number(value || 0).toLocaleString("en-IN", {
        maximumFractionDigits: 2
      });
    }

    function escapeHTML(value) {
      return String(value ?? "").replace(/[&<>"']/g, function (c) {
        return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c];
      });
    }

    function showMessage(message, type) {
      messageBox.textContent = message;
      messageBox.className = "rwa-message " + type;
      messageBox.hidden = false;
    }

    function hideMessage() {
      messageBox.textContent = "";
      messageBox.hidden = true;
      messageBox.className = "rwa-message";
    }

    function calculateExposureRows() {
      return exposureData.map(function (item) {
        const rwa = item.amount * (item.weight / 100);
        return {
          category: item.category,
          exposureType: item.type,
          exposureAmount: item.amount,
          riskWeight: item.weight,
          calculatedRWA: rwa
        };
      });
    }

    function renderExposureTable(rows) {
      const tbody = app.querySelector("#rwaExposureTable");
      tbody.innerHTML = rows
        .map(function (row) {
          return `
            <tr>
              <td>${escapeHTML(row.category)}</td>
              <td>${escapeHTML(row.exposureType)}</td>
              <td>${formatNumber(row.exposureAmount)}</td>
              <td>${Number(row.riskWeight || 0).toFixed(2).replace(/\.00$/, "")}%</td>
              <td>${formatNumber(row.calculatedRWA)}</td>
            </tr>
          `;
        })
        .join("");
    }

    function renderSummaryCards(totals) {
      app.querySelector("#rwaCreditValue").textContent = formatNumber(totals.credit);
      app.querySelector("#rwaMarketValue").textContent = formatNumber(totals.market);
      app.querySelector("#rwaOperationalValue").textContent = formatNumber(totals.operational);
      app.querySelector("#rwaTotalValue").textContent = formatNumber(totals.total);
    }

    function renderChart(totals) {
      const chart = app.querySelector("#rwaChart");
      const chartItems = [
        { label: "Credit Risk", value: totals.credit },
        { label: "Market Risk", value: totals.market },
        { label: "Operational Risk", value: totals.operational }
      ];
      const maxValue = Math.max(...chartItems.map(function (item) { return item.value; }), 1);

      chart.innerHTML = chartItems
        .map(function (item) {
          const width = (item.value / maxValue) * 100;
          return `
            <div class="rwa-chart-row">
              <span class="rwa-chart-label">${escapeHTML(item.label)}</span>
              <div class="rwa-chart-track">
                <div class="rwa-chart-bar" style="width: ${width}%" role="img"
                     aria-label="${escapeHTML(item.label)}: ${formatNumber(item.value)}"></div>
              </div>
              <strong class="rwa-chart-value">${formatNumber(item.value)}</strong>
            </div>
          `;
        })
        .join("");
    }

    function renderCalculationSummary(parameters, rows, totals) {
      app.querySelector("#rwaSummaryBank").textContent = parameters.bankName;
      app.querySelector("#rwaSummaryPeriod").textContent = parameters.reportingPeriod;
      app.querySelector("#rwaSummaryDate").textContent = parameters.businessDate;

      const formulaList = app.querySelector("#rwaFormulaList");
      formulaList.innerHTML = rows
        .map(function (row) {
          return `
            <div class="rwa-formula-item">
              <span>${escapeHTML(row.category)} RWA</span>
              <p>
                ${formatNumber(row.exposureAmount)}
                × ${Number(row.riskWeight || 0).toFixed(2).replace(/\.00$/, "")}%
                = <strong>${formatNumber(row.calculatedRWA)}</strong>
              </p>
            </div>
          `;
        })
        .join("");

      app.querySelector("#rwaSummaryTotal").textContent = formatNumber(totals.total);
    }

    function createCalculationRecord(parameters, rows, totals) {
      return {
        calculationId: "RWA-" + Date.now(),
        bank: parameters.bankName,
        bankName: parameters.bankName,
        type: "RWA",
        reportingPeriod: parameters.reportingPeriod,
        businessDate: parameters.businessDate,
        executionDate: new Date().toLocaleString("en-IN"),
        status: "Completed",
        metrics: {
          creditRiskRWA: totals.credit,
          marketRiskRWA: totals.market,
          operationalRiskRWA: totals.operational,
          totalRWA: totals.total
        },
        details: rows.map(function (row) { return { ...row }; })
      };
    }

    async function loadBanks() {
      if (!isServer()) return;
      try {
        const res = await window.BTApi.get("api/config/banks");
        if (res.ok && Array.isArray(res.data)) {
          const activeBanks = res.data.filter(function (b) {
            return !b.status || String(b.status).toUpperCase() === "ACTIVE";
          });
          if (activeBanks.length > 0) {
            bankInput.innerHTML = activeBanks.map(function (b) {
              return `<option value="${escapeHTML(b.bankName)}">${escapeHTML(b.bankName)}</option>`;
            }).join("");
            defaultBank = activeBanks[0].bankName;
            bankInput.value = defaultBank;
          }
        }
      } catch (e) {
        console.warn("RWA: could not load banks from server", e);
      }
    }

    async function calculateRWA() {
      hideMessage();

      const parameters = {
        reportingPeriod: periodInput.value,
        bankName: bankInput.value,
        businessDate: dateInput.value
      };

      if (!parameters.bankName || !parameters.reportingPeriod || !parameters.businessDate) {
        showMessage("Please select the reporting period, bank name and business date.", "error");
        return;
      }

      if (isServer()) {
        calculateBtn.disabled = true;
        try {
          const res = await window.BTApi.post("api/calc/rwa", parameters);
          if (!res.ok || !res.data) {
            showMessage(res.message || "Failed to run RWA calculation.", "error");
            return;
          }
          const rec = res.data;
          const m = rec.metrics || {};
          const rows = Array.isArray(rec.details) ? rec.details : [];
          const totals = {
            credit: Number(m.creditRiskRWA || 0),
            market: Number(m.marketRiskRWA || 0),
            operational: Number(m.operationalRiskRWA || 0),
            total: Number(m.totalRWA || 0)
          };
          renderExposureTable(rows);
          renderSummaryCards(totals);
          renderChart(totals);
          renderCalculationSummary({
            bankName: rec.bankName || parameters.bankName,
            reportingPeriod: rec.reportingPeriod || parameters.reportingPeriod,
            businessDate: rec.businessDate || parameters.businessDate
          }, rows, totals);

          currentResult = rec;
          resultsSection.hidden = false;
          showMessage(res.message || "RWA calculation completed and persisted.", "success");
        } catch (err) {
          showMessage("Network error while running RWA calculation.", "error");
        } finally {
          calculateBtn.disabled = false;
        }
        return;
      }

      const rows = calculateExposureRows();
      const totals = {
        credit: rows.filter((row) => row.category === "Credit Risk").reduce((sum, row) => sum + row.calculatedRWA, 0),
        market: rows.filter((row) => row.category === "Market Risk").reduce((sum, row) => sum + row.calculatedRWA, 0),
        operational: rows.filter((row) => row.category === "Operational Risk").reduce((sum, row) => sum + row.calculatedRWA, 0)
      };
      totals.total = totals.credit + totals.market + totals.operational;

      renderExposureTable(rows);
      renderSummaryCards(totals);
      renderChart(totals);
      renderCalculationSummary(parameters, rows, totals);

      currentResult = createCalculationRecord(parameters, rows, totals);
      window.baselTrackCalculationData.results.push(currentResult);
      resultsSection.hidden = false;
      showMessage("RWA calculation completed and stored successfully.", "success");
    }

    function resetCalculation() {
      periodInput.value = periodInput.options.length ? periodInput.options[0].value : "Oct 2026";
      if (bankInput.querySelector('option[value="' + defaultBank + '"]')) {
        bankInput.value = defaultBank;
      } else if (bankInput.options.length) {
        bankInput.selectedIndex = 0;
      }
      dateInput.value = "2026-11-10";

      currentResult = null;
      resultsSection.hidden = true;

      app.querySelector("#rwaExposureTable").innerHTML = "";
      app.querySelector("#rwaChart").innerHTML = "";
      app.querySelector("#rwaFormulaList").innerHTML = "";

      hideMessage();
    }

    function escapeCSV(value) {
      const text = String(value ?? "");
      return '"' + text.replace(/"/g, '""') + '"';
    }

    function downloadCSV() {
      if (!currentResult) {
        showMessage("Please calculate RWA before exporting the results.", "error");
        return;
      }

      const rows = [
        ["RWA Calculation Report"],
        ["Calculation ID", currentResult.calculationId],
        ["Bank Name", currentResult.bankName || currentResult.bank],
        ["Reporting Period", currentResult.reportingPeriod],
        ["Business Date", currentResult.businessDate],
        ["Execution Date", currentResult.executionDate],
        ["Status", currentResult.status],
        [],
        ["Risk Category", "Exposure Type", "Exposure Amount", "Risk Weight", "Calculated RWA"]
      ];

      (currentResult.details || []).forEach(function (item) {
        rows.push([
          item.category,
          item.exposureType,
          item.exposureAmount,
          item.riskWeight + "%",
          item.calculatedRWA
        ]);
      });

      rows.push([]);
      rows.push(["Total RWA", (currentResult.metrics || {}).totalRWA]);

      const csvContent = rows.map(function (row) { return row.map(escapeCSV).join(","); }).join("\r\n");
      const blob = new Blob(["\uFEFF" + csvContent], { type: "text/csv;charset=utf-8;" });
      const url = URL.createObjectURL(blob);
      const link = document.createElement("a");
      link.href = url;
      link.download = currentResult.calculationId + ".csv";
      document.body.appendChild(link);
      link.click();
      document.body.removeChild(link);
      URL.revokeObjectURL(url);

      showMessage("RWA calculation CSV exported successfully.", "success");
    }

    if (app.dataset.initialized !== "true") {
      app.dataset.initialized = "true";
      calculateBtn.addEventListener("click", calculateRWA);
      resetBtn.addEventListener("click", resetCalculation);
      exportBtn.addEventListener("click", downloadCSV);
    }

    resetCalculation();
    loadBanks();
  };
})();
