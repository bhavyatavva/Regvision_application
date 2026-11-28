/* =========================================================
   BASELTRACK - LIQUIDITY CALCULATION MODULE
   ========================================================= */

(function () {
  "use strict";

  window.baselTrackCalculationData = window.baselTrackCalculationData || {};
  window.baselTrackCalculationData.results = window.baselTrackCalculationData.results || [];

  const SAMPLE_DATA = {
    hqla: 5000,
    cashOutflows: 5200,
    cashInflows: 1000,
    availableStableFunding: 4500,
    requiredStableFunding: 4150
  };

  function isServer() {
    return Boolean(window.BTApi && window.BTApi.isServerMode());
  }

  function escapeHTML(value) {
    return String(value ?? "").replace(/[&<>"']/g, function (c) {
      return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c];
    });
  }

  function initLiquidityCalculationModule() {
    const root = document.getElementById("liquidityCalculationApp");
    if (!root) {
      console.error("Liquidity Calculation: root element not found.");
      return;
    }

    const elements = {
      period: root.querySelector("#liqPeriod"),
      bank: root.querySelector("#liqBank"),
      businessDate: root.querySelector("#liqBusinessDate"),
      calculateBtn: root.querySelector("#liqCalculateBtn"),
      resetBtn: root.querySelector("#liqResetBtn"),
      exportBtn: root.querySelector("#liqExportBtn"),
      message: root.querySelector("#liqMessage"),
      results: root.querySelector("#liqResults"),
      componentTable: root.querySelector("#liqComponentTable"),
      hqlaValue: root.querySelector("#liqHqlaValue"),
      netOutflowValue: root.querySelector("#liqNetOutflowValue"),
      lcrValue: root.querySelector("#liqLcrValue"),
      nsfrValue: root.querySelector("#liqNsfrValue"),
      chart: root.querySelector("#liqChart"),
      summaryBank: root.querySelector("#liqSummaryBank"),
      summaryPeriod: root.querySelector("#liqSummaryPeriod"),
      summaryDate: root.querySelector("#liqSummaryDate"),
      formulaList: root.querySelector("#liqFormulaList"),
      summaryLcr: root.querySelector("#liqSummaryLcr"),
      summaryNsfr: root.querySelector("#liqSummaryNsfr")
    };

    const missingElement = Object.keys(elements).find(function (key) { return !elements[key]; });
    if (missingElement) {
      console.error("Liquidity Calculation: missing HTML element:", missingElement);
      return;
    }

    let latestCalculation = null;
    let defaultBank = "HDFC Bank";

    function formatNumber(value) {
      return Number(value || 0).toLocaleString("en-IN", { maximumFractionDigits: 2 });
    }

    function formatPercentage(value) {
      return Number(value || 0).toFixed(2) + "%";
    }

    function showMessage(message, type) {
      elements.message.textContent = message;
      elements.message.className = "liq-message " + type;
      elements.message.hidden = false;
    }

    function clearMessage() {
      elements.message.textContent = "";
      elements.message.className = "liq-message";
      elements.message.hidden = true;
    }

    function calculateDemoMetrics() {
      const cappedInflows = Math.min(SAMPLE_DATA.cashInflows, SAMPLE_DATA.cashOutflows * 0.75);
      const netCashOutflows = SAMPLE_DATA.cashOutflows - cappedInflows;
      const lcr = netCashOutflows > 0 ? (SAMPLE_DATA.hqla / netCashOutflows) * 100 : 0;
      const nsfr = SAMPLE_DATA.requiredStableFunding > 0
        ? (SAMPLE_DATA.availableStableFunding / SAMPLE_DATA.requiredStableFunding) * 100 : 0;

      return {
        hqla: SAMPLE_DATA.hqla,
        cashOutflows: SAMPLE_DATA.cashOutflows,
        cashInflows: SAMPLE_DATA.cashInflows,
        netCashOutflows: netCashOutflows,
        availableStableFunding: SAMPLE_DATA.availableStableFunding,
        requiredStableFunding: SAMPLE_DATA.requiredStableFunding,
        lcr: lcr,
        nsfr: nsfr
      };
    }

    function buildComponentRows(metrics) {
      return [
        { component: "High Quality Liquid Assets (HQLA)", value: metrics.hqla, description: "Available liquid assets" },
        { component: "Total Cash Outflows (30 Days)", value: metrics.cashOutflows, description: "Expected cash outflows" },
        { component: "Total Cash Inflows (30 Days)", value: metrics.cashInflows, description: "Expected cash inflows (capped at 75% of outflows)" },
        { component: "Net Cash Outflows", value: metrics.netCashOutflows, description: "Outflows minus capped inflows" },
        { component: "Available Stable Funding", value: metrics.availableStableFunding, description: "Available stable funding" },
        { component: "Required Stable Funding", value: metrics.requiredStableFunding, description: "Required stable funding" }
      ];
    }

    function renderComponentTable(rows) {
      elements.componentTable.innerHTML = rows
        .map(function (row) {
          return `
            <tr>
              <td>${escapeHTML(row.component)}</td>
              <td>${formatNumber(row.value)}</td>
              <td>${escapeHTML(row.description)}</td>
            </tr>
          `;
        })
        .join("");
    }

    function renderSummaryCards(metrics) {
      elements.hqlaValue.textContent = formatNumber(metrics.hqla);
      elements.netOutflowValue.textContent = formatNumber(metrics.netCashOutflows);
      elements.lcrValue.textContent = formatPercentage(metrics.lcr);
      elements.nsfrValue.textContent = formatPercentage(metrics.nsfr);
    }

    function renderChart(metrics) {
      const chartItems = [
        { label: "HQLA", value: Number(metrics.hqla || 0) },
        { label: "Net Cash Outflows", value: Number(metrics.netCashOutflows || 0) },
        { label: "Available Stable Funding", value: Number(metrics.availableStableFunding || 0) },
        { label: "Required Stable Funding", value: Number(metrics.requiredStableFunding || 0) }
      ];
      const maxValue = Math.max.apply(null, chartItems.map(function (item) { return item.value; }));

      elements.chart.innerHTML = chartItems
        .map(function (item) {
          const width = maxValue > 0 ? (item.value / maxValue) * 100 : 0;
          return `
            <div class="liq-chart-row">
              <span class="liq-chart-label">${escapeHTML(item.label)}</span>
              <div class="liq-chart-track">
                <div class="liq-chart-bar" style="width:${width}%"></div>
              </div>
              <strong class="liq-chart-value">${formatNumber(item.value)}</strong>
            </div>
          `;
        })
        .join("");
    }

    function renderCalculationSummary(metrics, headerInfo) {
      const info = headerInfo || {
        bankName: elements.bank.value,
        reportingPeriod: elements.period.value,
        businessDate: elements.businessDate.value
      };
      elements.summaryBank.textContent = info.bankName;
      elements.summaryPeriod.textContent = info.reportingPeriod;
      elements.summaryDate.textContent = info.businessDate;

      const formulas = [
        {
          label: "Net Cash Outflows",
          formula: formatNumber(metrics.cashOutflows) + " - min(" + formatNumber(metrics.cashInflows) + ", 75% of outflows) = " + formatNumber(metrics.netCashOutflows)
        },
        {
          label: "Liquidity Coverage Ratio (LCR)",
          formula: formatNumber(metrics.hqla) + " / " + formatNumber(metrics.netCashOutflows) + " × 100 = " + formatPercentage(metrics.lcr)
        },
        {
          label: "Net Stable Funding Ratio (NSFR)",
          formula: formatNumber(metrics.availableStableFunding) + " / " + formatNumber(metrics.requiredStableFunding) + " × 100 = " + formatPercentage(metrics.nsfr)
        }
      ];

      elements.formulaList.innerHTML = formulas
        .map(function (item) {
          return `
            <div class="liq-formula-item">
              <span>${escapeHTML(item.label)}</span>
              <strong>${escapeHTML(item.formula)}</strong>
            </div>
          `;
        })
        .join("");

      elements.summaryLcr.textContent = formatPercentage(metrics.lcr);
      elements.summaryNsfr.textContent = formatPercentage(metrics.nsfr);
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
            elements.bank.innerHTML = activeBanks.map(function (b) {
              return `<option value="${escapeHTML(b.bankName)}">${escapeHTML(b.bankName)}</option>`;
            }).join("");
            defaultBank = activeBanks[0].bankName;
            elements.bank.value = defaultBank;
          }
        }
      } catch (e) {
        console.warn("Liquidity: could not load banks from server", e);
      }
    }

    async function calculateLiquidity() {
      clearMessage();

      if (!elements.bank.value) {
        showMessage("Please select a bank before calculating.", "error");
        return;
      }
      if (!elements.period.value) {
        showMessage("Please select a reporting period.", "error");
        return;
      }
      if (!elements.businessDate.value) {
        showMessage("Please select a business date.", "error");
        return;
      }

      if (isServer()) {
        elements.calculateBtn.disabled = true;
        try {
          const payload = {
            bankName: elements.bank.value,
            reportingPeriod: elements.period.value,
            businessDate: elements.businessDate.value
          };
          const res = await window.BTApi.post("api/calc/liquidity", payload);
          if (!res.ok || !res.data) {
            showMessage(res.message || "Failed to execute liquidity calculation.", "error");
            return;
          }
          const rec = res.data;
          const m = rec.metrics || {};
          const metrics = {
            hqla: Number(m.hqla || 0),
            cashOutflows: Number(m.cashOutflows || 0),
            cashInflows: Number(m.cashInflows || 0),
            netCashOutflows: Number(m.netCashOutflows || 0),
            availableStableFunding: Number(m.availableStableFunding || 0),
            requiredStableFunding: Number(m.requiredStableFunding || 0),
            lcr: Number(m.lcr || 0),
            nsfr: Number(m.nsfr || 0)
          };
          const rows = Array.isArray(rec.details) && rec.details.length ? rec.details : buildComponentRows(metrics);

          renderComponentTable(rows);
          renderSummaryCards(metrics);
          renderChart(metrics);
          renderCalculationSummary(metrics, rec);

          latestCalculation = rec;
          elements.results.hidden = false;
          const warnText = Array.isArray(rec.warnings) && rec.warnings.length
            ? " Alert: " + rec.warnings.join(" ")
            : "";
          showMessage((res.message || "Liquidity calculation completed.") + warnText, "success");
        } catch (err) {
          showMessage("Network error while running liquidity calculation.", "error");
        } finally {
          elements.calculateBtn.disabled = false;
        }
        return;
      }

      const metrics = calculateDemoMetrics();
      const rows = buildComponentRows(metrics);
      renderComponentTable(rows);
      renderSummaryCards(metrics);
      renderChart(metrics);
      renderCalculationSummary(metrics);

      latestCalculation = {
        calculationId: "LIQ-" + Date.now(),
        bank: elements.bank.value,
        bankName: elements.bank.value,
        type: "Liquidity",
        reportingPeriod: elements.period.value,
        businessDate: elements.businessDate.value,
        executionDate: new Date().toLocaleString("en-IN"),
        status: "Completed",
        metrics: {
          hqla: metrics.hqla,
          netCashOutflows: metrics.netCashOutflows,
          lcr: Number(metrics.lcr.toFixed(2)),
          nsfr: Number(metrics.nsfr.toFixed(2))
        },
        details: rows
      };
      window.baselTrackCalculationData.results.push(latestCalculation);
      elements.results.hidden = false;
      showMessage("Liquidity calculation completed successfully. Result saved to the Calculation Repository.", "success");
    }

    function escapeCsv(value) {
      const text = value === null || value === undefined ? "" : String(value);
      return '"' + text.replace(/"/g, '""') + '"';
    }

    function downloadCsv() {
      if (!latestCalculation) {
        showMessage("Please calculate liquidity before exporting.", "error");
        return;
      }
      const record = latestCalculation;
      const metrics = record.metrics || {};

      const csvRows = [
        ["Liquidity Calculation Summary"],
        ["Calculation ID", record.calculationId],
        ["Bank Name", record.bankName || record.bank],
        ["Reporting Period", record.reportingPeriod],
        ["Business Date", record.businessDate],
        ["Execution Date", record.executionDate],
        ["Status", record.status],
        [],
        ["Metric", "Value"],
        ["HQLA", metrics.hqla],
        ["Net Cash Outflows", metrics.netCashOutflows],
        ["LCR (%)", metrics.lcr],
        ["NSFR (%)", metrics.nsfr],
        [],
        ["Component", "Value", "Description"]
      ];

      (record.details || []).forEach(function (item) {
        csvRows.push([item.component, item.value, item.description]);
      });

      const csvContent = csvRows.map(function (row) { return row.map(escapeCsv).join(","); }).join("\r\n");
      const blob = new Blob(["\uFEFF" + csvContent], { type: "text/csv;charset=utf-8;" });
      const url = URL.createObjectURL(blob);
      const link = document.createElement("a");
      link.href = url;
      link.download = record.calculationId + ".csv";
      document.body.appendChild(link);
      link.click();
      document.body.removeChild(link);
      setTimeout(function () { URL.revokeObjectURL(url); }, 1000);

      showMessage("CSV exported successfully.", "success");
    }

    function resetCalculation() {
      elements.period.value = elements.period.options.length ? elements.period.options[0].value : "Oct 2026";
      if (elements.bank.querySelector('option[value="' + defaultBank + '"]')) {
        elements.bank.value = defaultBank;
      } else if (elements.bank.options.length) {
        elements.bank.selectedIndex = 0;
      }
      elements.businessDate.value = "2026-11-10";

      elements.results.hidden = true;
      elements.componentTable.innerHTML = "";
      elements.chart.innerHTML = "";
      elements.formulaList.innerHTML = "";

      elements.hqlaValue.textContent = "-";
      elements.netOutflowValue.textContent = "-";
      elements.lcrValue.textContent = "-";
      elements.nsfrValue.textContent = "-";

      elements.summaryBank.textContent = "-";
      elements.summaryPeriod.textContent = "-";
      elements.summaryDate.textContent = "-";
      elements.summaryLcr.textContent = "-";
      elements.summaryNsfr.textContent = "-";

      latestCalculation = null;
      clearMessage();
    }

    if (root.dataset.initialized !== "true") {
      root.dataset.initialized = "true";
      elements.calculateBtn.addEventListener("click", calculateLiquidity);
      elements.resetBtn.addEventListener("click", resetCalculation);
      elements.exportBtn.addEventListener("click", downloadCsv);
    }

    resetCalculation();
    loadBanks();
  }

  window.initLiquidityCalculationModule = initLiquidityCalculationModule;
})();
