(function () {
  "use strict";

  const SAMPLE_DATA = {
    cet1Capital: 800,
    additionalTier1Capital: 100,
    onBalanceSheetExposure: 15000,
    offBalanceSheetExposure: 3000,
    derivativeExposure: 1000,
    securitiesFinancingExposure: 1000
  };

  function isServer() {
    return Boolean(window.BTApi && window.BTApi.isServerMode());
  }

  function escapeHTML(value) {
    return String(value ?? "").replace(/[&<>"']/g, function (c) {
      return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c];
    });
  }

  function formatNumber(value) {
    return Number(value || 0).toLocaleString("en-IN", { maximumFractionDigits: 2 });
  }

  function escapeCsv(value) {
    return '"' + String(value ?? "").replace(/"/g, '""') + '"';
  }

  function downloadCsv(filename, rows) {
    const csv = rows.map((row) => row.map(escapeCsv).join(",")).join("\n");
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

  function getSharedRepository() {
    window.baselTrackCalculationData = window.baselTrackCalculationData || {};
    window.baselTrackCalculationData.results = window.baselTrackCalculationData.results || [];
    return window.baselTrackCalculationData.results;
  }

  window.initLeverageCalculationModule = function () {
    const root = document.getElementById("leverageCalculationApp");
    if (!root) return;

    const periodInput = root.querySelector("#levPeriod");
    const bankInput = root.querySelector("#levBank");
    const dateInput = root.querySelector("#levBusinessDate");

    const calculateBtn = root.querySelector("#levCalculateBtn");
    const resetBtn = root.querySelector("#levResetBtn");
    const exportBtn = root.querySelector("#levExportBtn");

    const resultsSection = root.querySelector("#levResults");

    let messageBox = root.querySelector("#levMessage");
    if (!messageBox) {
      messageBox = document.createElement("p");
      messageBox.id = "levMessage";
      messageBox.className = "rwa-message";
      messageBox.hidden = true;
      resultsSection.parentNode.insertBefore(messageBox, resultsSection);
    }

    let currentResult = null;

    function showMessage(text, type) {
      messageBox.textContent = text;
      messageBox.className = "rwa-message " + (type || "success");
      messageBox.hidden = false;
    }

    function clearMessage() {
      messageBox.textContent = "";
      messageBox.hidden = true;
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
            bankInput.innerHTML = '<option value="">Select Bank</option>' + activeBanks.map(function (b) {
              return `<option value="${escapeHTML(b.bankName)}">${escapeHTML(b.bankName)}</option>`;
            }).join("");
            if (activeBanks.length === 1) {
              bankInput.value = activeBanks[0].bankName;
            }
          }
        }
      } catch (e) {
        console.warn("Leverage: could not load banks from server", e);
      }
    }

    async function calculate() {
      clearMessage();
      const bank = bankInput.value;
      const period = periodInput.value;
      const businessDate = dateInput.value;

      if (!bank) {
        showMessage("Please select a bank before calculating.", "error");
        bankInput.focus();
        return;
      }

      if (!period || !businessDate) {
        showMessage("Please select the reporting period and business date.", "error");
        return;
      }

      if (isServer()) {
        calculateBtn.disabled = true;
        try {
          const res = await window.BTApi.post("api/calc/leverage", {
            bankName: bank,
            reportingPeriod: period,
            businessDate: businessDate
          });
          if (!res.ok || !res.data) {
            showMessage(res.message || "Failed to execute leverage calculation.", "error");
            return;
          }
          currentResult = res.data;
          renderResult(currentResult);
          exportBtn.disabled = false;
          const warnText = Array.isArray(currentResult.warnings) && currentResult.warnings.length
            ? " Alert: " + currentResult.warnings.join(" ")
            : "";
          showMessage((res.message || "Leverage calculation completed.") + warnText, "success");
        } catch (err) {
          showMessage("Network error while running leverage calculation.", "error");
        } finally {
          calculateBtn.disabled = false;
        }
        return;
      }

      const data = SAMPLE_DATA;
      const tier1Capital = data.cet1Capital + data.additionalTier1Capital;
      const totalExposure =
        data.onBalanceSheetExposure +
        data.offBalanceSheetExposure +
        data.derivativeExposure +
        data.securitiesFinancingExposure;
      const leverageRatio = (tier1Capital / totalExposure) * 100;

      const result = {
        calculationId: "LEV-" + Date.now(),
        type: "Leverage",
        bank,
        bankName: bank,
        reportingPeriod: period,
        businessDate,
        executionDate: new Date().toLocaleString("en-IN"),
        status: "Completed",
        metrics: {
          cet1Capital: data.cet1Capital,
          tier1Capital,
          totalExposure,
          leverageRatio: Number(leverageRatio.toFixed(2))
        },
        details: {
          ...data,
          tier1Capital,
          totalExposure,
          leverageRatio: Number(leverageRatio.toFixed(2))
        }
      };

      currentResult = result;
      getSharedRepository().push(result);
      renderResult(result);
      exportBtn.disabled = false;
      showMessage("Leverage calculation completed and saved.", "success");
    }

    function renderResult(result) {
      const metrics = result.metrics || {};
      const details = result.details || {};
      const bankLabel = result.bankName || result.bank || "-";

      root.querySelector("#levCET1Metric").textContent = formatNumber(metrics.cet1Capital);
      root.querySelector("#levTier1Metric").textContent = formatNumber(metrics.tier1Capital);
      root.querySelector("#levExposureMetric").textContent = formatNumber(metrics.totalExposure);
      root.querySelector("#levRatioMetric").textContent = Number(metrics.leverageRatio || 0).toFixed(2) + "%";

      const chartItems = [
        { label: "Tier 1 Capital", value: Number(metrics.tier1Capital || 0) },
        { label: "Total Exposure", value: Number(metrics.totalExposure || 0) }
      ];
      const maxValue = Math.max(...chartItems.map((item) => item.value), 1);

      root.querySelector("#levChart").innerHTML = chartItems
        .map((item) => `
          <div class="lev-chart-row">
            <span>${escapeHTML(item.label)}</span>
            <div class="lev-chart-track">
              <div class="lev-chart-bar" style="width:${(item.value / maxValue) * 100}%"></div>
            </div>
            <span class="lev-chart-value">${formatNumber(item.value)}</span>
          </div>
        `)
        .join("");

      const detailRows = [
        ["CET1 Capital", details.cet1Capital],
        ["Additional Tier 1 Capital", details.additionalTier1Capital],
        ["Tier 1 Capital", details.tier1Capital],
        ["On-Balance Sheet Exposure", details.onBalanceSheetExposure],
        ["Off-Balance Sheet Exposure", details.offBalanceSheetExposure],
        ["Derivative Exposure", details.derivativeExposure],
        ["Securities Financing Transaction Exposure", details.securitiesFinancingExposure],
        ["Total Exposure Measure", details.totalExposure]
      ];

      root.querySelector("#levCalculationDetails").innerHTML = detailRows
        .map(([label, value]) => `
          <div class="lev-detail-row">
            <span>${escapeHTML(label)}</span>
            <strong>${formatNumber(value)}</strong>
          </div>
        `)
        .join("");

      root.querySelector("#levSummary").innerHTML = `
        <div class="lev-summary-row"><span>Bank</span><strong>${escapeHTML(bankLabel)}</strong></div>
        <div class="lev-summary-row"><span>Reporting Period</span><strong>${escapeHTML(result.reportingPeriod)}</strong></div>
        <div class="lev-summary-row"><span>Business Date</span><strong>${escapeHTML(result.businessDate)}</strong></div>
        <div class="lev-summary-row"><span>Tier 1 Capital</span><strong>${formatNumber(details.cet1Capital)} + ${formatNumber(details.additionalTier1Capital)} = ${formatNumber(details.tier1Capital)}</strong></div>
        <div class="lev-summary-row"><span>Total Exposure Measure</span><strong>${formatNumber(details.onBalanceSheetExposure)} + ${formatNumber(details.offBalanceSheetExposure)} + ${formatNumber(details.derivativeExposure)} + ${formatNumber(details.securitiesFinancingExposure)} = ${formatNumber(details.totalExposure)}</strong></div>
        <div class="lev-summary-row"><span>Leverage Ratio Formula</span><strong>Tier 1 Capital ÷ Total Exposure × 100</strong></div>
        <div class="lev-summary-row lev-summary-total"><span>Leverage Ratio</span><strong>${formatNumber(details.tier1Capital)} ÷ ${formatNumber(details.totalExposure)} × 100 = ${Number(details.leverageRatio || 0).toFixed(2)}%</strong></div>
      `;

      resultsSection.hidden = false;
    }

    function reset() {
      periodInput.value = periodInput.options.length ? periodInput.options[0].value : "Oct 2026";
      bankInput.value = bankInput.options.length === 2 ? bankInput.options[1].value : "";
      dateInput.value = "2026-11-10";

      currentResult = null;
      resultsSection.hidden = true;
      exportBtn.disabled = true;
      clearMessage();

      root.querySelector("#levCET1Metric").textContent = "-";
      root.querySelector("#levTier1Metric").textContent = "-";
      root.querySelector("#levExposureMetric").textContent = "-";
      root.querySelector("#levRatioMetric").textContent = "-";

      root.querySelector("#levChart").innerHTML = "";
      root.querySelector("#levCalculationDetails").innerHTML = "";
      root.querySelector("#levSummary").innerHTML = "";
    }

    function exportResult() {
      if (!currentResult) return;
      const d = currentResult.details || {};
      const rows = [
        ["Calculation ID", currentResult.calculationId],
        ["Bank Name", currentResult.bankName || currentResult.bank],
        ["Calculation Type", currentResult.type],
        ["Reporting Period", currentResult.reportingPeriod],
        ["Business Date", currentResult.businessDate],
        ["Execution Date", currentResult.executionDate],
        ["Status", currentResult.status],
        [],
        ["Component", "Value"],
        ["CET1 Capital", d.cet1Capital],
        ["Additional Tier 1 Capital", d.additionalTier1Capital],
        ["Tier 1 Capital", d.tier1Capital],
        ["On-Balance Sheet Exposure", d.onBalanceSheetExposure],
        ["Off-Balance Sheet Exposure", d.offBalanceSheetExposure],
        ["Derivative Exposure", d.derivativeExposure],
        ["Securities Financing Transaction Exposure", d.securitiesFinancingExposure],
        ["Total Exposure Measure", d.totalExposure],
        ["Leverage Ratio (%)", d.leverageRatio]
      ];
      downloadCsv(currentResult.calculationId + ".csv", rows);
    }

    if (root.dataset.initialized !== "true") {
      root.dataset.initialized = "true";
      calculateBtn.addEventListener("click", calculate);
      resetBtn.addEventListener("click", reset);
      exportBtn.addEventListener("click", exportResult);
    }

    loadBanks();
  };
})();
