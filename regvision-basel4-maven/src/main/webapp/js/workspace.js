/* =========================================================
   BASELTRACK - WORKSPACE CONTROLLER
   Session guard, topbar (notifications / profile), sidebar,
   page routing and the Manage Profile / Change Password dialogs.
   Works over http(s) and when opened straight from disk.
   Accounts and passwords are a front-end demo (localStorage).
   ========================================================= */

(function () {
  "use strict";

  const $ = function (selector, parent) {
    return (parent || document).querySelector(selector);
  };
  const $$ = function (selector, parent) {
    return Array.from((parent || document).querySelectorAll(selector));
  };

  const Auth = window.BTAuth;
  const NAV = function () {
    return window.BT_NAV || { PAGE_META: {}, getAccessiblePageList: function () { return []; } };
  };

  let toastTimer = null;
  let currentUser = null;
  let currentRole = "";
  let currentPage = "";
  let lastFocus = null;

  const EYE_OPEN =
    '<path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/>';
  const EYE_OFF =
    '<path d="M17.94 17.94A10.94 10.94 0 0 1 12 20C5 20 1 12 1 12a18.5 18.5 0 0 1 5.06-5.94"/>' +
    '<path d="M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19"/>' +
    '<path d="M14.12 14.12a3 3 0 1 1-4.24-4.24"/><line x1="1" y1="1" x2="23" y2="23"/>';

  /* =====================================================
       HELPERS
       ===================================================== */

  function escapeHTML(value) {
    const entities = { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#039;" };
    return String(value == null ? "" : value).replace(/[&<>"']/g, function (c) {
      return entities[c];
    });
  }

  function isDesktop() {
    return window.matchMedia("(min-width: 1024px)").matches;
  }

  function getRoleLabel() {
    return typeof window.getRoleName === "function" ? window.getRoleName(currentRole) : currentRole;
  }

  function formatDateTime(iso) {
    if (!iso) return "-";
    const d = new Date(iso);
    if (isNaN(d)) return "-";
    return d.toLocaleString("en-IN", { day: "2-digit", month: "short", year: "numeric", hour: "2-digit", minute: "2-digit" });
  }

  /* =====================================================
       SESSION
       ===================================================== */

  function redirectToLogin(reason) {
    if (Auth) Auth.clearSession();
    window.location.replace(reason === "expired" ? "index.html?expired=1" : "index.html?login=1");
  }

  async function initUserSession() {
    /* Light theme only - drop any theme saved by older builds. */
    document.documentElement.setAttribute("data-theme", "light");
    try { localStorage.removeItem("baseltrack-theme"); } catch (e) {}

    let hadSession = false;
    try { hadSession = !!localStorage.getItem("baseltrack-user"); } catch (e) {}

    const session = Auth && typeof Auth.syncSessionFromServer === 'function' ? await Auth.syncSessionFromServer() : (Auth ? Auth.getSession() : null);

    if (!session || (typeof window.isValidRole === "function" && !window.isValidRole(session.role))) {
      redirectToLogin(hadSession ? "expired" : "");
      return false;
    }

    const profile = Auth.getProfile(session.employeeId);
    currentUser = Object.assign({}, session, { name: profile.name, email: profile.email });
    currentRole = session.role;

    try { localStorage.setItem("baseltrack-role", currentRole); } catch (e) {}

    refreshUserUI();
    return true;
  }

  function getCurrentUser() { return currentUser; }
  function getCurrentRole() { return currentRole; }
  function getCurrentEmployeeId() { return currentUser ? currentUser.employeeId : ""; }

  /* Idle timeout + sign-out in another tab */
  function initSessionWatch() {
    let lastTouch = 0;
    const touch = function () {
      const now = Date.now();
      if (now - lastTouch > 20000) {
        lastTouch = now;
        Auth.touchSession();
      }
    };
    ["click", "keydown", "mousemove", "scroll", "touchstart"].forEach(function (evt) {
      document.addEventListener(evt, touch, { passive: true });
    });

    setInterval(function () {
      if (!Auth.getSession()) redirectToLogin("expired");
    }, 30000);

    window.addEventListener("storage", function (event) {
      if (event.key === Auth.KEYS.user && !event.newValue) {
        window.location.replace("index.html");
      }
    });
  }

  /* =====================================================
       TOPBAR USER INFO
       ===================================================== */

  /* Show the uploaded photo, or initials when there is none */
  function paintAvatar(el, initials, photo) {
    if (!el) return;
    if (photo) {
      el.textContent = "";
      el.style.backgroundImage = 'url("' + photo + '")';
      el.classList.add("has-photo");
    } else {
      el.textContent = initials;
      el.style.backgroundImage = "";
      el.classList.remove("has-photo");
    }
  }

  /* Centre-crop to a 256px square JPEG so it fits in localStorage */
  function resizeImage(file) {
    return new Promise(function (resolve, reject) {
      if (!/^image\/(png|jpe?g|webp)$/i.test(file.type)) return reject(new Error("Choose a PNG, JPG or WEBP image."));
      if (file.size > 5 * 1024 * 1024) return reject(new Error("Image must be smaller than 5 MB."));
      const reader = new FileReader();
      reader.onerror = function () { reject(new Error("Could not read that image.")); };
      reader.onload = function () {
        const img = new Image();
        img.onerror = function () { reject(new Error("That file is not a valid image.")); };
        img.onload = function () {
          const size = 256;
          const side = Math.min(img.width, img.height);
          const canvas = document.createElement("canvas");
          canvas.width = size;
          canvas.height = size;
          const ctx = canvas.getContext("2d");
          ctx.fillStyle = "#fff";
          ctx.fillRect(0, 0, size, size);
          ctx.drawImage(img, (img.width - side) / 2, (img.height - side) / 2, side, side, 0, 0, size, size);
          resolve(canvas.toDataURL("image/jpeg", 0.85));
        };
        img.src = reader.result;
      };
      reader.readAsDataURL(file);
    });
  }

  function refreshUserUI() {
    if (!currentUser) return;

    const roleLabel = getRoleLabel();
    const profile = Auth.getProfile(currentUser.employeeId);
    const initials = Auth.initialsOf(profile.name);

    currentUser.name = profile.name;
    currentUser.email = profile.email;

    const set = function (selector, text) {
      const el = $(selector);
      if (el) el.textContent = text;
    };

    set("#currentRole", roleLabel);
    set("#pName", profile.name);
    set("#pRole", roleLabel);
    set("#pName2", profile.name);
    set("#pSub", currentUser.employeeId + " · " + roleLabel);
    set("#sbRole", roleLabel + " · " + currentUser.employeeId);

    $$(".avatar.tb").forEach(function (avatar) {
      if (avatar.id !== "pfAvatar") paintAvatar(avatar, initials, profile.photo);
    });

    /* Keep the dashboard greeting in step after a profile edit */
    if (typeof window.initDashboardModule === "function" && $("#welcomeTitle")) {
      window.initDashboardModule();
    }
  }

  /* =====================================================
       PAGE NAVIGATION
       ===================================================== */

  function setActivePage(pageId, label, options) {
    options = options || {};
    const meta = NAV().PAGE_META;

    if (!pageId || (pageId !== "dashboard" && !meta[pageId])) {
      pageId = "dashboard";
    }

    if (pageId !== "dashboard" && typeof window.canRead === "function" && !window.canRead(currentRole, pageId)) {
      showToast("You do not have permission to access this page.");
      return;
    }

    currentPage = pageId;

    /* Sidebar state */
    $$("#sidebarNav [data-page]").forEach(function (link) {
      const isActive = link.dataset.page === pageId;
      link.classList.toggle("active", isActive);
      if (isActive) link.setAttribute("aria-current", "page");
      else link.removeAttribute("aria-current");
    });

    const activeLink = $('#sidebarNav [data-page="' + pageId + '"]');
    $$("#sidebarNav .nav-group").forEach(function (group) {
      const hasActive = !!activeLink && group.contains(activeLink);
      group.classList.toggle("has-active", hasActive);
      if (hasActive) {
        group.classList.add("open");
        const btn = $(".nav-parent", group);
        if (btn) btn.setAttribute("aria-expanded", "true");
      }
    });

    /* Titles (these elements only exist on the dashboard) */
    const info = meta[pageId] || {};
    let title = label || info.title || "BaselTrack";
    let description = info.description || "";

    if (pageId === "dashboard") {
      title = typeof window.getRoleDashboardTitle === "function" ? window.getRoleDashboardTitle(currentRole) : "Dashboard";
      description = typeof window.getRoleDescription === "function" ? window.getRoleDescription(currentRole) : "";
    }

    document.title = (pageId === "dashboard" ? "Dashboard" : info.title || title) + " | BaselTrack";

    if (typeof window.renderWorkspaceModule === "function") {
      window.renderWorkspaceModule(pageId);
    }

    /* Keep the address bar in step so refresh / back keep the same page */
    if (!options.fromHistory && location.hash.slice(1) !== pageId) {
      try { history.pushState(null, "", "#" + pageId); } catch (e) { location.hash = pageId; }
    }

    if (!isDesktop()) closeSidebar();
    window.scrollTo({ top: 0, behavior: "smooth" });
  }

  function restoreDashboardView() {
    setActivePage("dashboard", "Dashboard");
  }

  function pageFromHash() {
    const id = decodeURIComponent(location.hash.replace(/^#/, ""));
    if (!id) return "dashboard";
    if (id === "dashboard") return id;
    const meta = NAV().PAGE_META[id];
    if (meta && typeof window.canRead === "function" && window.canRead(currentRole, id)) return id;
    return "dashboard";
  }

  function initRouting() {
    if (typeof window.applyRoleNavigation === "function") {
      window.applyRoleNavigation(currentRole);
    }
    setActivePage(pageFromHash(), null, { fromHistory: true });

    const onHistory = function () {
      const id = pageFromHash();
      if (id !== currentPage) setActivePage(id, null, { fromHistory: true });
    };
    window.addEventListener("hashchange", onHistory);
    window.addEventListener("popstate", onHistory);
  }

  /* =====================================================
       SIDEBAR
       ===================================================== */

  function syncToggleState() {
    const toggle = $("#sidebarToggle");
    const sidebar = $("#sidebar");
    if (!toggle || !sidebar) return;
    const expanded = isDesktop() ? !document.body.classList.contains("sidebar-collapsed") : sidebar.classList.contains("open");
    toggle.setAttribute("aria-expanded", String(expanded));
  }

  function openSidebar() {
    $("#sidebar").classList.add("open");
    $("#sidebarBackdrop").classList.add("show");
    document.body.classList.add("sidebar-open");
    syncToggleState();
  }

  function closeSidebar() {
    const sidebar = $("#sidebar");
    if (sidebar) sidebar.classList.remove("open");
    const backdrop = $("#sidebarBackdrop");
    if (backdrop) backdrop.classList.remove("show");
    document.body.classList.remove("sidebar-open");
    syncToggleState();
  }

  function initSidebar() {
    const sidebarNav = $("#sidebarNav");

    try {
      if (localStorage.getItem(Auth.KEYS.sidebar) === "collapsed") {
        document.body.classList.add("sidebar-collapsed");
      }
    } catch (e) {}

    $("#sidebarToggle").addEventListener("click", function () {
      if (isDesktop()) {
        const collapsed = document.body.classList.toggle("sidebar-collapsed");
        try { localStorage.setItem(Auth.KEYS.sidebar, collapsed ? "collapsed" : "open"); } catch (e) {}
        syncToggleState();
      } else if ($("#sidebar").classList.contains("open")) {
        closeSidebar();
      } else {
        openSidebar();
      }
    });

    $("#sidebarClose").addEventListener("click", closeSidebar);
    $("#sidebarBackdrop").addEventListener("click", closeSidebar);

    sidebarNav.addEventListener("click", function (event) {
      const link = event.target.closest("[data-page]");
      if (link) {
        event.preventDefault();
        setActivePage(link.dataset.page, null);
        return;
      }

      const parent = event.target.closest(".nav-parent");
      if (!parent) return;

      const group = parent.closest(".nav-group");
      const willOpen = !group.classList.contains("open");

      $$(".nav-group.open", sidebarNav).forEach(function (other) {
        if (other !== group) {
          other.classList.remove("open");
          const b = $(".nav-parent", other);
          if (b) b.setAttribute("aria-expanded", "false");
        }
      });

      group.classList.toggle("open", willOpen);
      parent.setAttribute("aria-expanded", String(willOpen));
    });

    document.addEventListener("click", function (event) {
      const button = event.target.closest("[data-quick-page]");
      if (!button) return;
      const pageId = button.dataset.quickPage;
      if (pageId) setActivePage(pageId, null);
    });

    window.addEventListener("resize", function () {
      if (isDesktop()) closeSidebar();
      syncToggleState();
    });

    syncToggleState();
  }

  /* =====================================================
       NOTIFICATIONS
       ===================================================== */

  const ROLE_NOTICE = {
    superadmin: { type: "info", title: "Access review due", text: "Quarterly user and role review is pending." },
    regulatoryAdmin: { type: "info", title: "Template update", text: "A report template change is waiting to be published." },
    doa: { type: "warn", title: "Feed SLA warning", text: "One data feed is close to its SLA window." },
    dqa: { type: "ok", title: "Validation completed", text: "Latest file validation finished - review the results." },
    rra: { type: "info", title: "Report ready", text: "Calculations are released - you can generate the report." },
    risk: { type: "warn", title: "Calculation needs review", text: "A calculation is waiting for your review." },
    finance: { type: "info", title: "Approval requested", text: "A report is waiting for finance approval." },
    compliance: { type: "info", title: "Approval requested", text: "A report is waiting for compliance approval." },
    manager: { type: "info", title: "Final approval pending", text: "Reports approved by finance and compliance are ready to publish." },
    auditor: { type: "ok", title: "Audit records updated", text: "New activity has been added to the audit trail." },
    rr: { type: "info", title: "New report published", text: "A published report is available for review." },
  };

  const NOTICE_ICONS = {
    warn: '<path d="M12 3 2.5 20h19z"/><path d="M12 10v4"/><path d="M12 17.5h.01"/>',
    ok: '<circle cx="12" cy="12" r="9"/><path d="m8 12.5 2.8 2.8L16 9.5"/>',
    info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v5"/><path d="M12 7.5h.01"/>',
    clock: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
  };

  function buildNotifications() {
    const first = (currentUser.name || "").split(" ")[0] || "there";
    const items = [
      { id: "deadline", type: "clock", title: "Capital Adequacy Ratio due soon", text: "Reporting calendar: submission deadline is in 2 days.", time: "Today · 09:30" },
    ];
    const roleItem = ROLE_NOTICE[currentRole];
    if (roleItem) {
      items.push({ id: "role-" + currentRole, type: roleItem.type, title: roleItem.title, text: roleItem.text, time: "Today · 08:10" });
    }
    items.push({ id: "welcome", type: "ok", title: "Welcome back, " + first, text: "Your workspace is ready.", time: "Last sign-in " + formatDateTime(currentUser.loginTime) });
    return items;
  }

  function readIds() {
    return Auth.read(Auth.KEYS.notif + currentUser.employeeId, []) || [];
  }

  let serverNotifications = null;

  function mapServerNotificationType(priority, notifType) {
    const p = String(priority || "").toUpperCase();
    const t = String(notifType || "").toUpperCase();
    if (p === "CRITICAL" || p === "HIGH" || t.includes("REWORK") || t.includes("ALERT")) return "warn";
    if (t.includes("PUBLISHED") || t.includes("APPROVED") || t.includes("COMPLETED")) return "ok";
    if (t.includes("DEADLINE") || t.includes("REMINDER")) return "clock";
    return "info";
  }

  async function refreshNotificationsFromServer() {
    if (!(window.BTApi && window.BTApi.isServerMode())) return;
    try {
      const res = await window.BTApi.get("api/notifications");
      if (res && res.ok && Array.isArray(res.data)) {
        serverNotifications = res.data.map(function (n) {
          return {
            id: "srv-" + n.notificationId,
            serverId: n.notificationId,
            type: mapServerNotificationType(n.priority, n.notificationType),
            title: n.notificationTitle || "Notification",
            text: n.notificationMessage || "",
            time: formatDateTime(n.createdAt),
            isRead: !!n.read
          };
        });
        renderNotifications();
      }
    } catch (e) {
      /* fallback to local notifications */
    }
  }

  function renderNotifications() {
    const list = $("#notificationList");
    const empty = $("#emptyNotifications");
    const badge = $("#notificationBadge");
    const label = $("#notificationNew");
    if (!list) return;

    const read = readIds();
    const items = Array.isArray(serverNotifications)
      ? serverNotifications
      : buildNotifications().map(function (n) {
          return Object.assign({}, n, { isRead: read.indexOf(n.id) !== -1 });
        });
    const unread = items.filter(function (n) { return !n.isRead; }).length;

    list.innerHTML = items
      .map(function (n) {
        const isRead = !!n.isRead;
        return (
          '<button type="button" class="notif-item ' + n.type + (isRead ? " read" : "") + '" data-notif="' + escapeHTML(n.id) + '"' +
          (n.serverId ? ' data-server-notif-id="' + escapeHTML(n.serverId) + '"' : "") + ">" +
          '<span class="notif-icon"><svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
          (NOTICE_ICONS[n.type] || NOTICE_ICONS.info) + "</svg></span>" +
          '<span class="notif-body"><strong>' + escapeHTML(n.title) + "</strong><span>" + escapeHTML(n.text) + "</span><small>" + escapeHTML(n.time) + "</small></span>" +
          (isRead ? "" : '<span class="notif-unread" aria-label="Unread"></span>') +
          "</button>"
        );
      })
      .join("");

    list.hidden = items.length === 0;
    if (empty) empty.hidden = items.length > 0;

    if (label) {
      label.textContent = unread ? unread + " new" : "All read";
      label.classList.toggle("none", !unread);
    }
    if (badge) {
      badge.hidden = unread === 0;
      badge.textContent = unread > 9 ? "9+" : String(unread);
    }
    const toggle = $("#notificationToggle");
    if (toggle) {
      toggle.setAttribute("aria-label", unread ? "Notifications, " + unread + " unread" : "Notifications");
    }
  }

  /* =====================================================
       POPUPS
       ===================================================== */

  function closeAllPopups() {
    ["notificationPanel", "profilePanel"].forEach(function (id) {
      const panel = document.getElementById(id);
      if (panel) {
        panel.hidden = true;
        panel.classList.remove("show");
      }
    });
    ["notificationToggle", "profileToggle"].forEach(function (id) {
      const t = document.getElementById(id);
      if (t) t.setAttribute("aria-expanded", "false");
    });
  }

  function togglePopup(panel, toggle) {
    if (!panel) return;
    const shouldOpen = panel.hidden;
    closeAllPopups();
    if (shouldOpen) {
      panel.hidden = false;
      panel.classList.add("show");
      toggle.setAttribute("aria-expanded", "true");
    }
  }

  function initPopups() {
    const nToggle = $("#notificationToggle");
    const nPanel = $("#notificationPanel");
    const pToggle = $("#profileToggle");
    const pPanel = $("#profilePanel");

    renderNotifications();
    refreshNotificationsFromServer();

    nToggle.addEventListener("click", function (e) {
      e.stopPropagation();
      togglePopup(nPanel, nToggle);
      if (!nPanel.hidden) refreshNotificationsFromServer();
    });
    pToggle.addEventListener("click", function (e) {
      e.stopPropagation();
      togglePopup(pPanel, pToggle);
    });
    [nPanel, pPanel].forEach(function (panel) {
      panel.addEventListener("click", function (e) { e.stopPropagation(); });
    });
    document.addEventListener("click", closeAllPopups);
    document.addEventListener("keydown", function (e) {
      if (e.key === "Escape") closeAllPopups();
    });

    /* Click a notification to mark it read */
    $("#notificationList").addEventListener("click", async function (e) {
      const item = e.target.closest("[data-notif]");
      if (!item) return;
      const serverId = item.dataset.serverNotifId;
      if (serverId && window.BTApi && window.BTApi.isServerMode()) {
        try {
          await window.BTApi.put("api/notifications/" + encodeURIComponent(serverId) + "/read", {});
        } catch (err) {}
        if (Array.isArray(serverNotifications)) {
          serverNotifications.forEach(function (n) {
            if (String(n.serverId) === String(serverId)) n.isRead = true;
          });
          renderNotifications();
        }
        return;
      }
      const read = readIds();
      if (read.indexOf(item.dataset.notif) === -1) {
        read.push(item.dataset.notif);
        Auth.write(Auth.KEYS.notif + currentUser.employeeId, read);
        renderNotifications();
      }
    });

    $$("[data-profile-action]").forEach(function (button) {
      button.addEventListener("click", function () {
        closeAllPopups();
        if (button.dataset.profileAction === "profile") openProfileModal();
        if (button.dataset.profileAction === "password") openPasswordModal();
      });
    });
  }

  /* =====================================================
       MODAL
       ===================================================== */

  function openModal(title, content, options) {
    options = options || {};
    const backdrop = $("#modalBackdrop");
    if (!backdrop) return;

    lastFocus = document.activeElement;
    $("#modalTitle").textContent = title;
    $("#modalBody").innerHTML = content;
    $("#modalBox").classList.toggle("modal-wide", !!options.wide);

    backdrop.hidden = false;
    backdrop.classList.add("show");
    document.body.classList.add("modal-open");

    const first = $("#modalBody input:not([readonly]):not([type=hidden]), #modalBody button");
    if (first) setTimeout(function () { first.focus(); }, 30);
  }

  function closeModal() {
    const backdrop = $("#modalBackdrop");
    if (!backdrop || backdrop.hidden) return;
    backdrop.hidden = true;
    backdrop.classList.remove("show");
    document.body.classList.remove("modal-open");
    $("#modalBody").innerHTML = "";
    if (lastFocus && typeof lastFocus.focus === "function") lastFocus.focus();
  }

  function initModal() {
    $("#modalClose").addEventListener("click", closeModal);
    $("#modalBackdrop").addEventListener("click", function (e) {
      if (e.target.id === "modalBackdrop") closeModal();
    });
    document.addEventListener("keydown", function (e) {
      if (e.key === "Escape") closeModal();
    });
  }

  /* ---------- shared form bits ---------- */

  function setFieldError(input, message) {
    const field = input.closest(".fld");
    if (!field) return;
    let err = $(".fld-error", field);
    if (!err) {
      err = document.createElement("small");
      err.className = "fld-error";
      err.setAttribute("role", "alert");
      field.appendChild(err);
    }
    err.textContent = message || "";
    field.classList.toggle("invalid", !!message);
    if (message) input.setAttribute("aria-invalid", "true");
    else input.removeAttribute("aria-invalid");
  }

  function passwordField(id, label, autocomplete) {
    return (
      '<div class="fld">' +
      '<label for="' + id + '">' + label + ' <i class="req" title="Required">*</i></label>' +
      '<div class="pw-wrap"><input type="password" id="' + id + '" autocomplete="' + autocomplete + '" maxlength="64">' +
      '<button type="button" class="pw-eye" data-eye="' + id + '" aria-label="Show password" data-tip="Show password">' +
      '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
      EYE_OPEN + "</svg></button></div></div>"
    );
  }

  function wireEyes(root) {
    $$("[data-eye]", root).forEach(function (btn) {
      btn.addEventListener("click", function () {
        const input = document.getElementById(btn.dataset.eye);
        const show = input.type === "password";
        input.type = show ? "text" : "password";
        btn.setAttribute("aria-label", show ? "Hide password" : "Show password");
        btn.setAttribute("data-tip", show ? "Hide password" : "Show password");
        $("svg", btn).innerHTML = show ? EYE_OFF : EYE_OPEN;
      });
    });
  }

  /* ---------- Manage Profile ---------- */

  function openProfileModal() {
    const user = currentUser;
    const profile = Auth.getProfile(user.employeeId);
    const roleLabel = getRoleLabel();

    const field = function (id, label, value, opts) {
      opts = opts || {};
      return (
        '<div class="fld"><label for="' + id + '">' + label + (opts.required ? ' <i class="req" title="Required">*</i>' : "") + "</label>" +
        '<input id="' + id + '" type="' + (opts.type || "text") + '" value="' + escapeHTML(value) + '"' +
        (opts.placeholder ? ' placeholder="' + escapeHTML(opts.placeholder) + '"' : "") +
        (opts.readonly ? ' readonly tabindex="-1" data-tip="Read only"' : "") + ' maxlength="' + (opts.max || 60) + '" autocomplete="off"></div>'
      );
    };

    openModal(
      "Manage Profile",
      '<div class="pf">' +
        '<div class="pf-hero">' +
        '<div class="pf-photo">' +
        '<span class="avatar xl tb" id="pfAvatar"></span>' +
        '<button type="button" class="pf-cam" id="pfPick" aria-label="Upload profile photo" data-tip="Upload photo">' +
        '<svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M23 19a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h4l2-3h6l2 3h4a2 2 0 0 1 2 2z"/><circle cx="12" cy="13" r="4"/></svg></button>' +
        '<input type="file" id="pfFile" accept="image/png,image/jpeg,image/webp" hidden>' +
        "</div>" +
        '<div class="pf-hero-text"><h3 id="pfName">' + escapeHTML(profile.name) + "</h3><p>" + escapeHTML(roleLabel) + "</p>" +
        '<div class="pf-chips"><span class="chip">' + escapeHTML(user.employeeId) + '</span><span class="chip ok">● Active</span>' +
        '<button type="button" class="chip chip-btn" id="pfRemove" hidden>Remove photo</button></div></div>' +
        "</div>" +
        '<small class="fld-error pf-photo-error" id="pfPhotoError" role="alert"></small>' +
        '<form id="profileForm" novalidate>' +
        '<div class="pf-title">Personal information</div>' +
        '<div class="pf-grid">' +
        field("pfUsername", "Username", user.employeeId, { readonly: true }) +
        field("pfFullName", "Full name", profile.name, { required: true }) +
        field("pfPhone", "Mobile number", profile.phone, { type: "tel", placeholder: "+91 98765 43210", max: 20 }) +
        field("pfEmail", "Email", profile.email, { readonly: true, max: 80 }) +
        field("pfDept", "Department", profile.department, { readonly: true }) +
        field("pfRole", "Role", roleLabel, { readonly: true }) +
        "</div>" +
        '<p class="form-hint pf-note">Only your full name, mobile number and photo can be changed here. Contact your administrator to update other details.</p>' +
        '<div class="pf-title">Account</div>' +
        '<div class="pf-grid">' +
        field("pfLast", "Last sign-in", formatDateTime(user.loginTime), { readonly: true }) +
        field("pfIdle", "Session timeout", Auth.IDLE_MINUTES + " minutes of inactivity", { readonly: true }) +
        "</div>" +
        '<div class="pf-actions">' +
        '<button type="button" class="btn btn-link" id="pfChangePw">Change password</button>' +
        '<span class="pf-spacer"></span>' +
        '<button type="button" class="btn btn-secondary" id="pfCancel">Cancel</button>' +
        '<button type="submit" class="btn btn-primary" id="pfSave" disabled>Save changes</button>' +
        "</div></form></div>",
      { wide: true },
    );

    const form = $("#profileForm");
    const save = $("#pfSave");
    const inputs = { name: $("#pfFullName"), phone: $("#pfPhone") };
    let photo = profile.photo || "";          /* what is shown now */
    let photoChanged = false;                 /* pending until Save */

    const paintHero = function () {
      paintAvatar($("#pfAvatar"), Auth.initialsOf(inputs.name.value || profile.name), photo);
      $("#pfRemove").hidden = !photo;
    };
    paintHero();

    const initial = JSON.stringify([inputs.name.value, inputs.phone.value]);
    const refreshSave = function () {
      save.disabled = !(photoChanged || JSON.stringify([inputs.name.value, inputs.phone.value]) !== initial);
    };

    inputs.name.addEventListener("input", function () { setFieldError(inputs.name, ""); refreshSave(); });
    inputs.phone.addEventListener("input", function () { setFieldError(inputs.phone, ""); refreshSave(); });
    inputs.name.addEventListener("blur", function () { setFieldError(inputs.name, Auth.validateName(inputs.name.value)); });
    inputs.phone.addEventListener("blur", function () { setFieldError(inputs.phone, Auth.validatePhone(inputs.phone.value)); });

    $("#pfPick").addEventListener("click", function () { $("#pfFile").click(); });
    $("#pfFile").addEventListener("change", function (e) {
      const file = e.target.files && e.target.files[0];
      e.target.value = "";
      if (!file) return;
      $("#pfPhotoError").textContent = "";
      resizeImage(file)
        .then(function (dataUrl) {
          photo = dataUrl;
          photoChanged = true;
          paintHero();
          refreshSave();
        })
        .catch(function (err) { $("#pfPhotoError").textContent = err.message; });
    });
    $("#pfRemove").addEventListener("click", function () {
      photo = "";
      photoChanged = true;
      paintHero();
      refreshSave();
    });

    form.addEventListener("submit", async function (e) {
      e.preventDefault();
      const result = await Auth.saveProfile(user.employeeId, {
        name: inputs.name.value,
        phone: inputs.phone.value,
        photo: photoChanged ? photo : undefined,
      });

      if (!result.ok) {
        setFieldError(inputs.name, (result.errors && result.errors.name) || "");
        setFieldError(inputs.phone, (result.errors && result.errors.phone) || "");
        if (result.errors && result.errors.name) inputs.name.focus();
        else if (result.errors && result.errors.phone) inputs.phone.focus();
        else if (result.errors && result.errors._form) showToast(result.errors._form);
        return;
      }

      refreshUserUI();
      renderNotifications();
      closeModal();
      showToast("Profile updated.");
    });

    $("#pfCancel").addEventListener("click", closeModal);
    $("#pfChangePw").addEventListener("click", function () {
      closeModal();
      openPasswordModal();
    });
  }

  /* ---------- Change Password ---------- */

  function openPasswordModal() {
    openModal(
      "Change Password",
      '<form id="passwordForm" class="pw-form" novalidate>' +
        '<p class="form-hint">Choose a strong password you do not use anywhere else.</p>' +
        passwordField("pwCurrent", "Current password", "current-password") +
        passwordField("pwNew", "New password", "new-password") +
        '<div class="pw-meter" aria-hidden="true"><span id="pwMeterBar"></span></div>' +
        '<ul class="pw-rules" id="pwRules"></ul>' +
        passwordField("pwConfirm", "Confirm new password", "new-password") +
        '<div class="modal-actions">' +
        '<button type="button" class="btn btn-secondary" id="pwCancel">Cancel</button>' +
        '<button type="submit" class="btn btn-primary" id="pwSubmit">Update password</button>' +
        "</div></form>",
    );

    const form = $("#passwordForm");
    wireEyes(form);

    const cur = $("#pwCurrent");
    const nw = $("#pwNew");
    const cf = $("#pwConfirm");

    const renderRules = function () {
      const rules = Auth.passwordRules(nw.value);
      const passed = rules.filter(function (r) { return r.ok; }).length;
      $("#pwRules").innerHTML = rules
        .map(function (r) {
          return '<li class="' + (r.ok ? "ok" : "") + '"><span>' + (r.ok ? "✓" : "○") + "</span>" + r.label + "</li>";
        })
        .join("");
      const bar = $("#pwMeterBar");
      bar.style.width = (nw.value ? (passed / rules.length) * 100 : 0) + "%";
      bar.className = passed <= 2 ? "weak" : passed < 5 ? "fair" : "strong";
    };
    renderRules();

    nw.addEventListener("input", function () {
      renderRules();
      setFieldError(nw, "");
      if (cf.value) setFieldError(cf, cf.value === nw.value ? "" : "Passwords do not match.");
    });
    cur.addEventListener("input", function () { setFieldError(cur, ""); });
    cf.addEventListener("input", function () {
      setFieldError(cf, cf.value && cf.value !== nw.value ? "Passwords do not match." : "");
    });

    form.addEventListener("submit", async function (e) {
      e.preventDefault();
      const result = await Auth.changePassword(currentUser.employeeId, cur.value, nw.value, cf.value);

      if (!result.ok) {
        setFieldError(cur, result.errors.current || "");
        setFieldError(nw, result.errors.next || "");
        setFieldError(cf, result.errors.confirm || "");
        const first = [cur, nw, cf].filter(function (i) { return i.closest(".fld").classList.contains("invalid"); })[0];
        if (first) first.focus();
        else if (result.errors._form) showToast(result.errors._form);
        return;
      }

      closeModal();
      showToast("Password updated. Use it the next time you sign in.");
    });

    $("#pwCancel").addEventListener("click", closeModal);
  }

  /* =====================================================
       SIGN OUT
       ===================================================== */

  function logout() {
    openModal(
      "Sign out",
      '<p class="confirm-text">Are you sure you want to sign out of BaselTrack?</p>' +
        '<div class="modal-actions">' +
        '<button type="button" class="btn btn-secondary" id="soCancel">Stay signed in</button>' +
        '<button type="button" class="btn btn-danger" id="soConfirm">Sign out</button></div>',
    );
    $("#soCancel").addEventListener("click", closeModal);
    $("#soConfirm").addEventListener("click", async function () {
      if (Auth.signOut) await Auth.signOut();
      else Auth.clearSession();
      window.location.replace("index.html");
    });
  }

  function initLogout() {
    $("#logoutButton").addEventListener("click", function () {
      closeAllPopups();
      logout();
    });
  }

  /* =====================================================
       BACK TO TOP + TOAST
       ===================================================== */

  function initBackToTop() {
    const button = $("#backToTop");
    if (!button) return;
    window.addEventListener("scroll", function () {
      button.classList.toggle("show", window.scrollY > 300);
    });
    button.addEventListener("click", function () {
      window.scrollTo({ top: 0, behavior: "smooth" });
    });
  }

  function showToast(message) {
    const toast = $("#toast");
    if (!toast) return;
    toast.textContent = message;
    toast.classList.add("show");
    if (toastTimer) clearTimeout(toastTimer);
    toastTimer = setTimeout(function () { toast.classList.remove("show"); }, 3200);
  }

  /* =====================================================
       EXPOSE + INIT
       ===================================================== */

  window.setActivePage = setActivePage;
  window.restoreDashboardView = restoreDashboardView;
  window.getCurrentRole = getCurrentRole;
  window.getCurrentUser = getCurrentUser;
  window.getCurrentEmployeeId = getCurrentEmployeeId;
  window.showToast = showToast;
  window.openModal = openModal;
  window.closeModal = closeModal;
  window.logoutBaselTrack = logout;

  async function initWorkspace() {
    if (!(await initUserSession())) return;

    initSidebar();
    initPopups();
    initModal();
    initLogout();
    initBackToTop();
    initSessionWatch();
    initRouting();
  }

  document.addEventListener("DOMContentLoaded", initWorkspace);
})();
