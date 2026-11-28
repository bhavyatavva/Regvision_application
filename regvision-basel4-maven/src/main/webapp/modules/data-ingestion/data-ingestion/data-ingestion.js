/* BASELTRACK - DATA INGESTION MODULE */
(function () {
  "use strict";

  const isServer = Boolean(window.BTApi && window.BTApi.isServerMode());

  let sources = [
    { id: "SRC001", name: "Core Banking System", category: "Core Banking", connection: "Database", status: "Connected" },
    { id: "SRC002", name: "Loan Management System", category: "Loans", connection: "API", status: "Connected" },
    { id: "SRC003", name: "Treasury Management", category: "Treasury", connection: "SFTP", status: "Connected" },
    { id: "SRC004", name: "Finance System", category: "Finance", connection: "Database", status: "Disconnected" }
  ];

  let feeds = [
    { id: "FD001", name: "Customer Data Feed", source: "Core Banking System", format: "CSV", frequency: "Daily", lastRun: "14 Nov 2026, 02:00 AM", records: 45000, status: "Success" },
    { id: "FD002", name: "Loan Exposure Feed", source: "Loan Management System", format: "JSON", frequency: "Daily", lastRun: "14 Nov 2026, 02:15 AM", records: 32000, status: "Success" },
    { id: "FD003", name: "Treasury Position Feed", source: "Treasury Management", format: "XML", frequency: "Daily", lastRun: "14 Nov 2026, 02:30 AM", records: 18580, status: "Success" },
    { id: "FD004", name: "Financial Balances Feed", source: "Finance System", format: "CSV", frequency: "Daily", lastRun: "14 Nov 2026, 03:00 AM", records: 0, status: "Failed" },
    { id: "FD005", name: "Risk Exposure Feed", source: "Core Banking System", format: "CSV", frequency: "Weekly", lastRun: "14 Nov 2026, 03:30 AM", records: 29000, status: "Success" }
  ];

  let activities = [
    { title: "Customer Data Feed executed", detail: "45,000 records received · Successful" },
    { title: "Loan Exposure Feed executed", detail: "32,000 records received · Successful" },
    { title: "Treasury Position Feed executed", detail: "18,580 records received · Successful" },
    { title: "Financial Balances Feed failed", detail: "Source connection unavailable · Failed" }
  ];

  let extraUploadedRecords = 0;

  function formatLabel(val) {
    return String(val || "").replace(/_/g, " ").toLowerCase().replace(/\b\w/g, function (c) { return c.toUpperCase(); });
  }

  function mapRunStatus(status) {
    const s = String(status || "").toUpperCase();
    if (s === "SUCCEEDED" || s === "COMPLETED" || s === "SUCCESS" || s === "VALIDATED" || s === "ACCEPTED") return "Success";
    if (s === "FAILED" || s === "REJECTED") return "Failed";
    if (s === "DELAYED") return "Delayed";
    return "In Progress";
  }

  async function loadIngestionFromServer() {
    if (!isServer) return;
    try {
      const res = await window.BTApi.get("api/ingestion/dashboard");
      if (!res.ok || !res.data) return;

      const srcById = {};
      const rawSources = res.data.sources || [];
      sources = rawSources.map(function (s) {
        const mapped = {
          sourceId: s.sourceId,
          id: s.sourceCode,
          name: s.sourceName,
          category: formatLabel(s.sourceType),
          connection: formatLabel(s.submissionChannel),
          status: String(s.status || "").toUpperCase() === "ACTIVE" ? "Connected" : "Disconnected"
        };
        srcById[s.sourceId] = mapped;
        return mapped;
      });

      const runsByFeedId = {};
      (res.data.runs || []).forEach(function (r) {
        if (!runsByFeedId[r.feedId]) {
          runsByFeedId[r.feedId] = r;
        }
      });

      const subsByFeedId = {};
      (res.data.submissions || []).forEach(function (sub) {
        if (!subsByFeedId[sub.feedId]) {
          subsByFeedId[sub.feedId] = sub;
        }
      });

      feeds = (res.data.feeds || []).map(function (f) {
        const src = srcById[f.sourceId];
        const latestRun = runsByFeedId[f.feedId];
        const latestSub = subsByFeedId[f.feedId];
        let lastRunStr = "Not executed";
        let records = 0;
        let runStatus = String(f.status || "").toUpperCase() === "ACTIVE" ? "In Progress" : "Failed";

        if (latestRun) {
          lastRunStr = latestRun.completedAt || latestRun.startedAt || latestRun.scheduledAt || "Executed";
          records = Number(latestRun.recordsLoaded || 0);
          runStatus = mapRunStatus(latestRun.runStatus);
        } else if (latestSub) {
          lastRunStr = latestSub.receivedAt || "Uploaded";
          records = Number(latestSub.recordCount || 0);
          runStatus = mapRunStatus(latestSub.submissionStatus);
        }

        return {
          feedId: f.feedId,
          sourceId: f.sourceId,
          id: f.feedCode,
          name: f.feedName,
          source: src ? src.name : ("SRC#" + f.sourceId),
          format: f.feedFormat,
          frequency: formatLabel(f.frequency),
          lastRun: String(lastRunStr).replace("T", " ").slice(0, 19),
          records: records,
          status: runStatus
        };
      });

      const nextActivities = [];
      (res.data.submissions || []).slice(0, 4).forEach(function (sub) {
        nextActivities.push({
          title: "File uploaded: " + (sub.fileName || sub.submissionUuid),
          detail: Number(sub.recordCount || 0).toLocaleString("en-IN") + " rows · " + formatLabel(sub.submissionStatus)
        });
      });
      (res.data.runs || []).slice(0, 4).forEach(function (r) {
        const matchedFeed = feeds.find(function (f) { return f.feedId === r.feedId; });
        const feedLabel = matchedFeed ? matchedFeed.name : ("Feed #" + r.feedId);
        nextActivities.push({
          title: feedLabel + " " + mapRunStatus(r.runStatus).toLowerCase(),
          detail: Number(r.recordsLoaded || 0).toLocaleString("en-IN") + " records · " + (r.errorMessage || mapRunStatus(r.runStatus))
        });
      });
      if (nextActivities.length > 0) {
        activities = nextActivities.slice(0, 8);
      }

      const pill = $("apiStatusPill");
      if (pill) {
        pill.className = "di-status-pill";
        pill.textContent = "● Server Connected";
      }

      renderAll();
    } catch (err) {
      console.error("Failed to fetch ingestion dashboard:", err);
    }
  }

  function rootEl() {
    return document.getElementById("dataIngestionApp");
  }

  function $(id) {
    const root = rootEl();
    return root ? root.querySelector("#" + id) : null;
  }

  function escapeHtml(value) {
    return String(value == null ? "" : value).replace(/[&<>"']/g, function (c) {
      return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#039;" }[c];
    });
  }

  function notify(msg) {
    if (typeof window.showToast === "function") {
      window.showToast(msg);
    }
  }

  function badge(status) {
    let type = "neutral";
    if (status === "Success" || status === "Connected") {
      type = "success";
    } else if (status === "Failed" || status === "Disconnected") {
      type = "failed";
    } else if (status === "Delayed" || status === "In Progress") {
      type = "warning";
    }
    return '<span class="di-badge ' + type + '">' + escapeHtml(status) + "</span>";
  }

  function addActivity(title, detail) {
    activities.unshift({ title: title, detail: detail });
    activities = activities.slice(0, 8);
    renderDashboard();
  }

  function updateRecordCount() {
    const totalFeedRecords = feeds.reduce(function (sum, f) {
      return sum + (Number(f.records) || 0);
    }, 0) + extraUploadedRecords;
    const el = $("recordCount");
    if (el) {
      el.textContent = totalFeedRecords.toLocaleString("en-IN");
    }
  }

  function populateSourceDropdowns() {
    const select = $("newFeedSource");
    if (!select) return;
    select.innerHTML = sources.map(function (source) {
      return '<option value="' + escapeHtml(source.name) + '">' + escapeHtml(source.name) + "</option>";
    }).join("");
  }

  function populateFeedDropdowns() {
    const select = $("scheduleFeed");
    if (!select) return;
    const prev = select.value;
    select.innerHTML = feeds.map(function (feed) {
      return '<option value="' + escapeHtml(feed.id) + '">' + escapeHtml(feed.id + " - " + feed.name) + "</option>";
    }).join("");
    if (prev && feeds.some(function (f) { return f.id === prev; })) {
      select.value = prev;
    }
  }

  function renderSources() {
    const tbody = $("sourceTable");
    if (!tbody) return;
    tbody.innerHTML = sources.map(function (source) {
      return (
        "<tr>" +
        "<td><strong>" + escapeHtml(source.id) + "</strong></td>" +
        "<td>" + escapeHtml(source.name) + "</td>" +
        "<td>" + escapeHtml(source.category) + "</td>" +
        "<td>" + escapeHtml(source.connection) + "</td>" +
        "<td>" + badge(source.status) + "</td>" +
        '<td><button type="button" class="di-table-action" data-toggle-source="' + escapeHtml(source.id) + '">' +
        (source.status === "Connected" ? "Disconnect" : "Connect") +
        "</button></td>" +
        "</tr>"
      );
    }).join("");

    const countEl = $("sourceCount");
    if (countEl) countEl.textContent = String(sources.length);
    populateSourceDropdowns();
  }

  function openSourceModal() {
    const err = $("sourceModalError");
    if (err) err.textContent = "";
    const modal = $("sourceModal");
    if (modal) modal.classList.add("show");
  }

  async function registerSource() {
    const nameInput = $("newSourceName");
    const catSelect = $("newSourceCategory");
    const connSelect = $("newSourceConnection");
    const err = $("sourceModalError");
    if (!nameInput || !catSelect || !connSelect) return;

    const name = nameInput.value.trim();
    const category = catSelect.value;
    const connection = connSelect.value;

    if (!name) {
      if (err) err.textContent = "Please enter a source system name.";
      notify("Please enter a source system name.");
      return;
    }

    if (isServer) {
      const code = "SRC" + String(sources.length + 1).padStart(3, "0");
      const res = await window.BTApi.post("api/ingestion/sources", {
        bankId: 0,
        sourceCode: code,
        sourceName: name,
        sourceType: category,
        submissionChannel: connection
      });
      if (!res.ok) {
        if (err) err.textContent = res.message || "Unable to register source.";
        return;
      }
      closeModal("sourceModal");
      nameInput.value = "";
      if (err) err.textContent = "";
      await loadIngestionFromServer();
      notify(res.message || "Source system registered successfully.");
      return;
    }

    const id = "SRC" + String(sources.length + 1).padStart(3, "0");
    sources.push({
      id: id,
      name: name,
      category: category,
      connection: connection,
      status: "Connected"
    });

    renderSources();
    closeModal("sourceModal");
    nameInput.value = "";
    if (err) err.textContent = "";

    addActivity("New source registered", name);
    notify("Source system registered successfully.");
  }

  async function toggleSource(id) {
    const source = sources.find(function (s) { return s.id === id; });
    if (!source) return;
    const nextConnected = source.status !== "Connected";

    if (isServer && source.sourceId) {
      const res = await window.BTApi.put("api/ingestion/sources/" + source.sourceId + "/status", {
        status: nextConnected ? "ACTIVE" : "INACTIVE"
      });
      if (!res.ok) {
        notify(res.message || "Unable to update source status.");
        return;
      }
      await loadIngestionFromServer();
      notify(res.message || (source.name + " status updated."));
      return;
    }

    source.status = nextConnected ? "Connected" : "Disconnected";
    renderSources();
    addActivity("Source connection updated", source.name + " · " + source.status);
    notify(source.name + " is now " + source.status + ".");
  }

  function renderFeeds() {
    const tbody = $("feedTable");
    if (!tbody) return;
    tbody.innerHTML = feeds.map(function (feed) {
      return (
        "<tr>" +
        "<td><strong>" + escapeHtml(feed.id) + "</strong></td>" +
        "<td>" + escapeHtml(feed.name) + "</td>" +
        "<td>" + escapeHtml(feed.source) + "</td>" +
        "<td>" + escapeHtml(feed.format) + "</td>" +
        "<td>" + escapeHtml(feed.frequency) + "</td>" +
        "<td>" + badge(feed.status) + "</td>" +
        "</tr>"
      );
    }).join("");

    const countEl = $("feedCount");
    if (countEl) countEl.textContent = String(feeds.length);
    populateFeedDropdowns();
  }

  function openFeedModal() {
    populateSourceDropdowns();
    const err = $("feedModalError");
    if (err) err.textContent = "";
    const modal = $("feedModal");
    if (modal) modal.classList.add("show");
  }

  async function createFeed() {
    const nameInput = $("newFeedName");
    const sourceSelect = $("newFeedSource");
    const formatSelect = $("newFeedFormat");
    const freqSelect = $("newFeedFrequency");
    const err = $("feedModalError");
    if (!nameInput || !sourceSelect || !formatSelect || !freqSelect) return;

    const name = nameInput.value.trim();
    const sourceName = sourceSelect.value;
    const format = formatSelect.value;
    const frequency = freqSelect.value;

    if (!name || !sourceName) {
      if (err) err.textContent = "Enter a feed name and select a source.";
      notify("Enter a feed name and select a source.");
      return;
    }

    if (isServer) {
      const matchedSource = sources.find(function (s) { return s.name === sourceName; });
      const code = "FD" + String(feeds.length + 1).padStart(3, "0");
      const res = await window.BTApi.post("api/ingestion/feeds", {
        sourceId: matchedSource ? matchedSource.sourceId : 0,
        feedCode: code,
        feedName: name,
        feedFormat: format,
        frequency: frequency.toUpperCase()
      });
      if (!res.ok) {
        if (err) err.textContent = res.message || "Unable to create feed.";
        return;
      }
      closeModal("feedModal");
      nameInput.value = "";
      if (err) err.textContent = "";
      await loadIngestionFromServer();
      notify(res.message || "Data feed created successfully.");
      return;
    }

    const id = "FD" + String(feeds.length + 1).padStart(3, "0");
    feeds.push({
      id: id,
      name: name,
      source: sourceName,
      format: format,
      frequency: frequency,
      lastRun: "Not executed",
      records: 0,
      status: "In Progress"
    });

    renderFeeds();
    renderMonitoring();
    closeModal("feedModal");
    nameInput.value = "";
    if (err) err.textContent = "";

    addActivity("New data feed created", name);
    notify("Data feed created successfully.");
  }

  async function saveSchedule() {
    const feedSelect = $("scheduleFeed");
    const freqSelect = $("scheduleFrequency");
    const msgEl = $("scheduleMessage");
    if (!feedSelect || !freqSelect || !msgEl) return;

    const feedId = feedSelect.value;
    const frequency = freqSelect.value;
    const feed = feeds.find(function (f) { return f.id === feedId; });

    if (!feed) {
      msgEl.classList.add("di-error");
      msgEl.textContent = "Please create a feed first.";
      notify("Please create a feed first.");
      return;
    }

    if (isServer && feed.feedId) {
      const cron = frequency === "Weekly" ? "0 3 * * 0" : (frequency === "Monthly" ? "0 4 1 * *" : "0 2 * * *");
      const res = await window.BTApi.post("api/ingestion/schedules", {
        feedId: feed.feedId,
        scheduleExpression: cron,
        timeZone: "UTC"
      });
      if (!res.ok) {
        msgEl.classList.add("di-error");
        msgEl.textContent = res.message || "Unable to save schedule.";
        return;
      }
      msgEl.classList.remove("di-error");
      msgEl.textContent = res.message || ("Schedule updated for " + feed.name + " (" + frequency + ").");
      await loadIngestionFromServer();
      notify(msgEl.textContent);
      return;
    }

    feed.frequency = frequency;
    renderFeeds();

    msgEl.classList.remove("di-error");
    msgEl.textContent = "Schedule updated successfully for " + feed.name + " (" + frequency + ").";
    addActivity("Ingestion schedule updated", feed.name + " · " + frequency);
    notify("Schedule updated for " + feed.name + ".");
  }

  async function uploadFile() {
    const fileInput = $("dataFile");
    const message = $("uploadMessage");
    if (!fileInput || !message) return;
    const file = fileInput.files && fileInput.files[0];

    if (!file) {
      message.classList.add("di-error");
      message.textContent = "Please select a CSV file.";
      return;
    }

    if (!file.name.toLowerCase().endsWith(".csv")) {
      message.classList.add("di-error");
      message.textContent = "Only CSV files are supported.";
      return;
    }

    if (isServer) {
      const selectedFeedCode = $("scheduleFeed") ? $("scheduleFeed").value : "";
      const targetFeed = feeds.find(function (f) { return f.id === selectedFeedCode; }) || feeds[0];
      const fd = new FormData();
      if (targetFeed && targetFeed.feedId) {
        fd.append("feedId", String(targetFeed.feedId));
      }
      fd.append("submissionType", "INITIAL");
      fd.append("reportingPeriod", "Q4-2026");
      fd.append("file", file, file.name);

      message.classList.remove("di-error");
      message.textContent = "Uploading and staging file for Data Quality intake...";
      const res = await window.BTApi.post("api/ingestion/upload", fd);
      if (!res.ok) {
        message.classList.add("di-error");
        message.textContent = res.message || "CSV upload failed.";
        notify(message.textContent);
        return;
      }
      const sub = res.data || {};
      message.classList.remove("di-error");
      message.textContent =
        (res.message || "Uploaded and staged for Data Quality validation.") +
        " Rows: " + Number(sub.recordCount || 0).toLocaleString("en-IN") +
        " · Checksum: " + String(sub.checksumSha256 || "").slice(0, 12) + "...";
      fileInput.value = "";
      await loadIngestionFromServer();
      notify("Uploaded " + file.name + " (" + Number(sub.recordCount || 0) + " rows) to Data Quality intake.");
      return;
    }

    const reader = new FileReader();
    reader.onload = function (event) {
      const content = String(event.target.result || "").trim();
      const rows = content ? Math.max(content.split(/\r?\n/).length - 1, 0) : 0;

      extraUploadedRecords += rows;
      updateRecordCount();

      message.classList.remove("di-error");
      message.textContent = "File processed in demo mode. Approximate data rows: " + rows.toLocaleString("en-IN");

      addActivity("CSV file uploaded", file.name + " · " + rows.toLocaleString("en-IN") + " data rows");
      notify("Uploaded " + file.name + " (" + rows + " rows).");
    };
    reader.readAsText(file);
  }

  async function testAPI() {
    const apiMessage = $("apiMessage");
    if (isServer) {
      const res = await window.BTApi.get("api/ingestion/dashboard");
      const ok = res && res.ok;
      if (apiMessage) {
        apiMessage.textContent = ok
          ? "Server API Connected: Verified live PostgreSQL ingestion hub (" + feeds.length + " feeds active)."
          : ("API verification warning: " + (res ? res.message : "Unable to reach endpoint."));
      }
      notify(ok ? "Ingestion API connectivity verified." : "API verification failed.");
      return;
    }
    if (apiMessage) {
      apiMessage.textContent = "Demo Mode: API configuration verified locally (no external endpoint connected).";
    }
    notify("Demo Mode: API configuration is not connected to a real external system.");
  }

  function updateHealth() {
    const total = feeds.length;
    const successful = feeds.filter(function (f) { return f.status === "Success"; }).length;
    const health = total ? Math.round((successful / total) * 100) : 0;
    const el = $("healthValue");
    if (el) el.textContent = health + "%";
  }

  function renderMonitoring() {
    const tbody = $("monitorTable");
    if (!tbody) return;
    tbody.innerHTML = feeds.map(function (feed) {
      return (
        "<tr>" +
        "<td><strong>" + escapeHtml(feed.id) + "</strong></td>" +
        "<td>" + escapeHtml(feed.source) + "</td>" +
        "<td>" + escapeHtml(feed.lastRun) + "</td>" +
        "<td>" + Number(feed.records || 0).toLocaleString("en-IN") + "</td>" +
        "<td>" + badge(feed.status) + "</td>" +
        '<td><button type="button" class="di-table-action" data-run-feed="' + escapeHtml(feed.id) + '">Run Feed</button></td>' +
        "</tr>"
      );
    }).join("");

    updateHealth();
    updateRecordCount();
  }

  async function runFeed(id) {
    const feed = feeds.find(function (f) { return f.id === id; });
    if (!feed) return;

    if (isServer && feed.feedId) {
      const res = await window.BTApi.post("api/ingestion/feeds/" + feed.feedId + "/run", {});
      await loadIngestionFromServer();
      notify((res && res.message) || "Feed execution completed.");
      return;
    }

    const source = sources.find(function (s) { return s.name === feed.source; });
    if (!source || source.status !== "Connected") {
      feed.status = "Failed";
      feed.lastRun = "Connection unavailable";
      feed.records = 0;

      addActivity("Feed execution failed", feed.name + " · Source unavailable");
      renderAll();
      notify("Feed failed. Please check the source system connection.");
      return;
    }

    feed.status = "Success";
    feed.lastRun = new Date().toLocaleString("en-IN");
    feed.records = Math.floor(Math.random() * 10000) + 1000;

    addActivity("Feed executed successfully", feed.name + " · " + feed.records.toLocaleString("en-IN") + " records");
    renderAll();
    notify("Feed execution simulated successfully.");
  }

  function renderDashboard() {
    const success = feeds.filter(function (f) { return f.status === "Success"; }).length;
    const failed = feeds.filter(function (f) { return f.status === "Failed"; }).length;
    const pending = feeds.filter(function (f) { return f.status === "In Progress" || f.status === "Delayed"; }).length;
    const total = feeds.length || 1;

    const statuses = [
      { name: "Successful", count: success },
      { name: "Failed", count: failed },
      { name: "Pending / Delayed", count: pending }
    ];

    const distEl = $("statusDistribution");
    if (distEl) {
      distEl.innerHTML = statuses.map(function (item) {
        const pct = (item.count / total) * 100;
        return (
          '<div class="di-distribution-row">' +
          '<div class="di-distribution-label"><span>' + escapeHtml(item.name) + "</span><strong>" + item.count + "</strong></div>" +
          '<div class="di-progress"><span style="width:' + pct + '%"></span></div>' +
          "</div>"
        );
      }).join("");
    }

    const actEl = $("recentActivity");
    if (actEl) {
      actEl.innerHTML = activities.map(function (item) {
        return (
          '<div class="di-activity-item">' +
          "<strong>" + escapeHtml(item.title) + "</strong>" +
          "<small>" + escapeHtml(item.detail) + "</small>" +
          "</div>"
        );
      }).join("");
    }

    updateHealth();
  }

  function closeModal(id) {
    const modal = $(id);
    if (modal) modal.classList.remove("show");
  }

  function renderAll() {
    renderSources();
    renderFeeds();
    renderMonitoring();
    renderDashboard();
  }

  const SECTION_META = {
    "source-registration": {
      pageId: "data-ingestion",
      title: "Source System Registration",
      desc: "Register and maintain systems that provide regulatory reporting data."
    },
    "feed-management": {
      pageId: "feed-management",
      title: "Data Feed Management",
      desc: "Configure data feeds, source mapping, formats and ingestion frequency."
    },
    "scheduled-ingestion": {
      pageId: "scheduled-ingestion",
      title: "Scheduled Ingestion",
      desc: "Manage planned execution schedules for automated data collection."
    },
    "file-upload": {
      pageId: "file-upload",
      title: "File Upload / API Integration",
      desc: "Import reporting data using supported file formats or configured API connections."
    },
    "feed-monitoring": {
      pageId: "feed-monitoring",
      title: "Feed Monitoring",
      desc: "Track ingestion execution, record counts, delays and failures."
    },
    "feed-dashboard": {
      pageId: "feed-dashboard",
      title: "Feed Status Dashboard",
      desc: "Consolidated view of ingestion activity and feed execution health."
    }
  };

  function syncNavPermissions() {
    const root = rootEl();
    if (!root || typeof window.canRead !== "function") return;
    const role = typeof window.getCurrentRole === "function" ? window.getCurrentRole() : "";
    if (!role) return;

    root.querySelectorAll(".di-nav-item").forEach(function (item) {
      const meta = SECTION_META[item.dataset.section];
      if (meta && meta.pageId) {
        item.hidden = !window.canRead(role, meta.pageId);
      }
    });
  }

  function focusSection(sectionId) {
    const root = rootEl();
    if (!root) return;
    const targetId = SECTION_META[sectionId] ? sectionId : "source-registration";
    const meta = SECTION_META[targetId];

    root.querySelectorAll(".di-nav-item").forEach(function (item) {
      item.classList.toggle("active", item.dataset.section === targetId);
    });

    root.querySelectorAll(".di-screen").forEach(function (screen) {
      const isMatch = screen.id === targetId;
      screen.classList.toggle("active", isMatch);
      screen.hidden = !isMatch;
    });

    const crumbEl = $("diBreadcrumbFeature");
    const titleEl = $("diPageTitle");
    const descEl = $("diPageDesc");
    if (crumbEl && meta) crumbEl.textContent = meta.title;
    if (titleEl && meta) titleEl.textContent = meta.title;
    if (descEl && meta) descEl.textContent = meta.desc;

    window.scrollTo({ top: 0, behavior: "auto" });
  }

  function bindEvents() {
    const root = rootEl();
    if (!root || root.dataset.bound === "true") return;
    root.dataset.bound = "true";

    const openSourceBtn = $("openSourceModalBtn");
    if (openSourceBtn) openSourceBtn.addEventListener("click", openSourceModal);

    const openFeedBtn = $("openFeedModalBtn");
    if (openFeedBtn) openFeedBtn.addEventListener("click", openFeedModal);

    const regSourceBtn = $("registerSourceBtn");
    if (regSourceBtn) regSourceBtn.addEventListener("click", registerSource);

    const crtFeedBtn = $("createFeedBtn");
    if (crtFeedBtn) crtFeedBtn.addEventListener("click", createFeed);

    const saveSchedBtn = $("saveScheduleBtn");
    if (saveSchedBtn) saveSchedBtn.addEventListener("click", saveSchedule);

    const uploadBtn = $("uploadFileBtn");
    if (uploadBtn) uploadBtn.addEventListener("click", uploadFile);

    const apiBtn = $("testApiBtn");
    if (apiBtn) apiBtn.addEventListener("click", testAPI);

    const refreshBtn = $("refreshFeedsBtn");
    if (refreshBtn) refreshBtn.addEventListener("click", async function () {
      if (isServer) {
        await loadIngestionFromServer();
      } else {
        renderAll();
      }
      notify("Feed monitoring status refreshed.");
    });

    root.addEventListener("click", function (event) {
      const navItem = event.target.closest(".di-nav-item");
      if (navItem) {
        const sectionId = navItem.dataset.section;
        const meta = SECTION_META[sectionId];
        if (meta && typeof window.setActivePage === "function") {
          const role = typeof window.getCurrentRole === "function" ? window.getCurrentRole() : "";
          if (!role || typeof window.canRead !== "function" || window.canRead(role, meta.pageId)) {
            window.setActivePage(meta.pageId);
            return;
          }
        }
        focusSection(sectionId);
        return;
      }

      const toggleBtn = event.target.closest("[data-toggle-source]");
      if (toggleBtn) {
        toggleSource(toggleBtn.dataset.toggleSource);
        return;
      }

      const runBtn = event.target.closest("[data-run-feed]");
      if (runBtn) {
        runFeed(runBtn.dataset.runFeed);
        return;
      }

      const closeBtn = event.target.closest("[data-close-modal]");
      if (closeBtn) {
        closeModal(closeBtn.dataset.closeModal);
        return;
      }

      if (event.target.classList.contains("di-modal")) {
        event.target.classList.remove("show");
      }
    });
  }

  window.initDataIngestionModule = function (sectionId) {
    bindEvents();
    syncNavPermissions();
    renderAll();
    if (isServer) {
      loadIngestionFromServer();
    }
    focusSection(sectionId || "source-registration");
  };
})();
