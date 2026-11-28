/* BaselTrack - Dashboard module
   Fills in the signed-in user's greeting, today's date, relative
   deadlines and role-based quick access. Safe to call repeatedly. */
window.initDashboardModule = function () {
  const root = document.getElementById("dashboardView");
  if (!root) return;

  const role =
    typeof window.getCurrentRole === "function" ? window.getCurrentRole() : "";
  const user =
    typeof window.getCurrentUser === "function" ? window.getCurrentUser() : null;
  const firstName = ((user && user.name) || "").split(" ")[0];

  const setText = function (selector, text) {
    const el = root.querySelector(selector);
    if (el && text) el.textContent = text;
  };

  /* Titles */
  if (typeof window.getRoleDashboardTitle === "function") {
    setText("#pageTitle", window.getRoleDashboardTitle(role));
  }
  const description =
    typeof window.getRoleDescription === "function"
      ? window.getRoleDescription(role)
      : "";
  setText("#pageDescription", description);
  setText("#breadcrumb", "Dashboard");

  /* Welcome banner */
  setText("#welcomeTitle", firstName ? "Welcome back, " + firstName : "Welcome to BaselTrack");
  setText("#welcomeDescription", description || "Your central workspace for Basel IV reporting governance, controls and approvals.");
  const mark = root.querySelector("#welcomeMark");
  if (mark && user && user.name && window.BTAuth) {
    const photo = window.BTAuth.getPhoto(user.employeeId);
    if (photo) {
      mark.textContent = "";
      mark.style.backgroundImage = 'url("' + photo + '")';
      mark.classList.add("has-photo");
    } else {
      mark.textContent = window.BTAuth.initialsOf(user.name);
      mark.style.backgroundImage = "";
      mark.classList.remove("has-photo");
    }
  }

  /* Today */
  setText(
    "#currentDate",
    new Date().toLocaleDateString("en-IN", {
      weekday: "long",
      day: "2-digit",
      month: "long",
      year: "numeric",
    }),
  );

  /* Deadlines relative to today */
  root.querySelectorAll(".deadline-item[data-days]").forEach(function (item) {
    const days = parseInt(item.dataset.days, 10) || 0;
    const due = new Date();
    due.setDate(due.getDate() + days);
    const d = item.querySelector("[data-d]");
    const m = item.querySelector("[data-m]");
    const s = item.querySelector("[data-s]");
    if (d) d.textContent = String(due.getDate()).padStart(2, "0");
    if (m) m.textContent = due.toLocaleDateString("en-GB", { month: "short" }).toUpperCase();
    if (s) s.textContent = days === 0 ? "Today" : days === 1 ? "Tomorrow" : "In " + days + " days";
  });

  /* Quick access: pages this role can actually open */
  const quick = root.querySelector("#quickLinks");
  const panel = root.querySelector("#quickPanel");
  if (quick && window.BT_NAV) {
    const pages = window.BT_NAV.getAccessiblePageList(role);
    const priority = [
      "generate-report", "reporting-dashboard", "manage-reports", "view-reports",
      "raise-query", "manage-query", "manage-user", "manage-role", "module",
      "file-intake-center", "operations-center", "data-ingestion", "sla-escalations",
      "risk-reconciliation", "exception-management", "audit-trail", "rwa-calculation",
    ];
    const rank = function (id) {
      const i = priority.indexOf(id);
      return i === -1 ? 999 : i;
    };
    const picks = pages
      .slice()
      .sort(function (a, b) { return rank(a.id) - rank(b.id); })
      .slice(0, 4);

    quick.innerHTML = picks
      .map(function (page) {
        return (
          '<button type="button" data-quick-page="' + page.id + '">' +
          "<span>" + window.BT_NAV.ICONS[page.icon] + "</span>" +
          "<strong></strong><small></small></button>"
        );
      })
      .join("");
    quick.querySelectorAll("button").forEach(function (btn, i) {
      btn.querySelector("strong").textContent = picks[i].label;
      btn.querySelector("small").textContent = picks[i].module;
    });
    if (panel) panel.hidden = picks.length === 0;
  }

  /* "View all" activities -> first page that holds activity history */
  const viewAll = root.querySelector("#viewActivities");
  if (viewAll && !viewAll.dataset.bound) {
    viewAll.dataset.bound = "true";
    viewAll.addEventListener("click", function () {
      const targets = ["audit-trail", "reconciliation-audit-logs", "manage-reports", "calculation-repository"];
      const page = targets.filter(function (id) {
        return typeof window.canRead === "function" && window.canRead(role, id);
      })[0];
      if (page && typeof window.setActivePage === "function") window.setActivePage(page);
      else if (typeof window.showToast === "function") window.showToast("No activity log is available for your role.");
    });
  }

  /* Live DB dashboard summary in server mode */
  if (window.BTApi && window.BTApi.isServerMode()) {
    const esc = function (v) {
      return String(v == null ? "" : v).replace(/[&<>"']/g, function (c) {
        return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#039;" }[c];
      });
    };
    const statusClass = function (s) {
      const up = String(s || "").toUpperCase();
      if (up.includes("APPROV") || up.includes("PUBLISH") || up.includes("SUCC") || up.includes("COMPLET")) return "approved";
      if (up.includes("FAIL") || up.includes("REJECT") || up.includes("OVERDUE") || up.includes("REWORK")) return "pending";
      if (up.includes("REVIEW") || up.includes("PROGRESS")) return "review";
      return "draft";
    };
    window.BTApi.get("api/dashboard/summary").then(function (res) {
      if (!res || !res.ok || !res.data) return;
      const kpis = res.data.kpis || {};
      const cards = root.querySelectorAll(".stat-grid .stat-card strong");
      if (cards.length >= 4) {
        cards[0].textContent = String(kpis.totalReports ?? 0).padStart(2, "0");
        cards[1].textContent = String(kpis.pendingReviews ?? 0).padStart(2, "0");
        cards[2].textContent = String(kpis.approvedReports ?? 0).padStart(2, "0");
        cards[3].textContent = String(kpis.openExceptions ?? 0).padStart(2, "0");
      }

      const tbody = root.querySelector(".activity-panel tbody");
      if (tbody && Array.isArray(res.data.recentActivities) && res.data.recentActivities.length) {
        tbody.innerHTML = res.data.recentActivities.map(function (a) {
          return (
            "<tr>" +
            "<td><strong>" + esc(a.title || "Activity") + "</strong><small>" + esc(a.subtitle || "Workspace") + "</small></td>" +
            "<td>" + esc(a.reference || "-") + "</td>" +
            '<td><span class="status ' + statusClass(a.status) + '">' + esc(a.status || "INFO") + "</span></td>" +
            "<td>" + esc(a.updatedAt || "-") + "</td>" +
            "</tr>"
          );
        }).join("");
      }

      const deadlinePanel = root.querySelector(".deadline-panel");
      if (deadlinePanel && Array.isArray(res.data.upcomingDeadlines) && res.data.upcomingDeadlines.length) {
        const heading = deadlinePanel.querySelector(".panel-heading");
        const itemsHtml = res.data.upcomingDeadlines.slice(0, 4).map(function (d) {
          return (
            '<div class="deadline-item">' +
            '<div class="deadline-date"><strong>' + esc(d.day) + "</strong><small>" + esc(d.month) + "</small></div>" +
            "<div><strong>" + esc(d.reportName || d.reportCode) + "</strong><small>" + esc((d.reportingPeriod || "") + " · " + (d.bankStatus || "OPEN")) + "</small></div>" +
            '<span class="status ' + statusClass(d.daysRemaining <= 2 ? "PENDING" : "REVIEW") + '">' + esc(d.dueLabel || d.dueDate) + "</span>" +
            "</div>"
          );
        }).join("");
        deadlinePanel.innerHTML = "";
        if (heading) deadlinePanel.appendChild(heading);
        deadlinePanel.insertAdjacentHTML("beforeend", itemsHtml);
      }
    }).catch(function () {});
  }
};
