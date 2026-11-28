/* =========================================================
   BASELTRACK - AUTHENTICATION, SESSION & PROFILE STORE
   Front-end demo only: accounts, password hashes and profile
   data live in this browser's localStorage. Nothing is sent
   to a server. Clear site storage to reset all demo data.
   ========================================================= */
(function () {
  "use strict";

  var DEFAULT_PASSWORD = "Basel@123";
  var MAX_ATTEMPTS = 5;
  var LOCK_MINUTES = 15;
  var IDLE_MINUTES = 30;

  var KEYS = {
    user: "baseltrack-user",
    role: "baseltrack-role",
    sess: "bt.sess",
    pw: "bt.pw.",
    lock: "bt.lock.",
    profile: "bt.profile.",
    notif: "bt.notif.",
    photo: "bt.photo.",
    sidebar: "bt.sidebar",
  };

  /* Employee directory (role keys match js/roles.js) */
  var USERS = {
    EMP1001: { name: "Arjun Mehta", role: "superadmin", dept: "Platform Administration" },
    EMP1002: { name: "Priya Nair", role: "regulatoryAdmin", dept: "Regulatory Affairs" },
    EMP1003: { name: "Karthik Raman", role: "doa", dept: "Data Operations" },
    EMP1004: { name: "Divya Lakshmi", role: "dqa", dept: "Data Quality" },
    EMP1005: { name: "Rahul Sharma", role: "rra", dept: "Regulatory Reporting" },
    EMP1006: { name: "Sneha Rao", role: "risk", dept: "Risk Management" },
    EMP1007: { name: "Mahendra Kumar", role: "finance", dept: "Finance" },
    EMP1008: { name: "Anita Desai", role: "compliance", dept: "Compliance" },
    EMP1009: { name: "Vikram Singh", role: "manager", dept: "Senior Management" },
    EMP1010: { name: "Meera Iyer", role: "auditor", dept: "Internal Audit" },
    EMP1011: { name: "Rohit Verma", role: "rr", dept: "Regulatory Review" },
  };

  /* ---------- storage helpers (never throw) ---------- */
  function read(key, fallback) {
    try {
      var raw = localStorage.getItem(key);
      return raw === null ? fallback : JSON.parse(raw);
    } catch (e) {
      return fallback;
    }
  }
  function write(key, value) {
    try {
      localStorage.setItem(key, JSON.stringify(value));
      return true;
    } catch (e) {
      return false;
    }
  }
  function remove(key) {
    try {
      localStorage.removeItem(key);
    } catch (e) {}
  }

  /* ---------- tiny synchronous hash (demo grade) ---------- */
  function hash(str) {
    var h1 = 0xdeadbeef, h2 = 0x41c6ce57;
    str = "bt|" + str;
    for (var i = 0; i < str.length; i++) {
      var ch = str.charCodeAt(i);
      h1 = Math.imul(h1 ^ ch, 2654435761);
      h2 = Math.imul(h2 ^ ch, 1597334677);
    }
    h1 = Math.imul(h1 ^ (h1 >>> 16), 2246822507) ^ Math.imul(h2 ^ (h2 >>> 13), 3266489909);
    h2 = Math.imul(h2 ^ (h2 >>> 16), 2246822507) ^ Math.imul(h1 ^ (h1 >>> 13), 3266489909);
    return (4294967296 * (2097151 & h2) + (h1 >>> 0)).toString(36);
  }

  function normId(id) {
    return String(id || "").trim().toUpperCase();
  }

  function passwordHashFor(id) {
    return read(KEYS.pw + id, null) || hash(DEFAULT_PASSWORD);
  }

  /* ---------- validation ---------- */
  function validateEmployeeId(value) {
    var id = String(value || "").trim();
    if (!id) return "Enter your Employee ID.";
    if (!/^[A-Za-z0-9]{4,12}$/.test(id)) return "Employee ID should be 4-12 letters or digits (e.g. EMP1001).";
    return "";
  }

  function validateLoginPassword(value) {
    if (!value) return "Enter your password.";
    return "";
  }

  /* Rules for a NEW password */
  function passwordRules(pw) {
    pw = String(pw || "");
    return [
      { id: "len", label: "At least 8 characters", ok: pw.length >= 8 },
      { id: "upper", label: "One uppercase letter", ok: /[A-Z]/.test(pw) },
      { id: "lower", label: "One lowercase letter", ok: /[a-z]/.test(pw) },
      { id: "num", label: "One number", ok: /\d/.test(pw) },
      { id: "sym", label: "One special character", ok: /[^A-Za-z0-9]/.test(pw) },
    ];
  }

  function validateEmail(value) {
    value = String(value || "").trim();
    if (!value) return "Email is required.";
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(value)) return "Enter a valid email address.";
    return "";
  }
  function validatePhone(value) {
    value = String(value || "").trim();
    if (!value) return "";
    if (!/^[+]?[\d\s()-]{7,16}$/.test(value)) return "Enter a valid phone number.";
    return "";
  }
  function validateName(value) {
    value = String(value || "").trim();
    if (value.length < 2) return "Enter your full name.";
    if (value.length > 60) return "Name is too long (max 60 characters).";
    if (!/^[A-Za-z][A-Za-z .'-]*$/.test(value)) return "Name can contain letters, spaces, . ' and - only.";
    return "";
  }

  /* ---------- lockout ---------- */
  function lockState(id) {
    var s = read(KEYS.lock + id, null);
    if (!s) return { locked: false, count: 0, minutesLeft: 0 };
    if (s.until && s.until > Date.now()) {
      return { locked: true, count: s.count || 0, minutesLeft: Math.ceil((s.until - Date.now()) / 60000) };
    }
    if (s.until && s.until <= Date.now()) {
      remove(KEYS.lock + id);
      return { locked: false, count: 0, minutesLeft: 0 };
    }
    return { locked: false, count: s.count || 0, minutesLeft: 0 };
  }

  /* ---------- directory "Inactive" check (Manage Users module) ---------- */
  function isDeactivated(id) {
    var list = read("baseltrack-user-directory-v2", null);
    if (!Array.isArray(list)) return false;
    var match = list.filter(function (u) {
      return normId(u.username) === id;
    })[0];
    return !!match && String(match.status).toLowerCase() === "inactive";
  }

  /* ---------- sign in ---------- */
  function signIn(idInput, password) {
    var id = normId(idInput);
    var idErr = validateEmployeeId(idInput);
    if (idErr) return { ok: false, field: "employeeId", message: idErr };
    var pwErr = validateLoginPassword(password);
    if (pwErr) return { ok: false, field: "password", message: pwErr };

    var lock = lockState(id);
    if (lock.locked) {
      return {
        ok: false,
        locked: true,
        message: "This account is locked after too many failed attempts. Try again in " + lock.minutesLeft + " minute" + (lock.minutesLeft === 1 ? "" : "s") + ".",
      };
    }

    var user = USERS[id];
    if (!user || hash(password) !== passwordHashFor(id)) {
      if (user) {
        var count = lock.count + 1;
        if (count >= MAX_ATTEMPTS) {
          write(KEYS.lock + id, { count: count, until: Date.now() + LOCK_MINUTES * 60000 });
          return { ok: false, locked: true, message: "Too many failed attempts. The account is locked for " + LOCK_MINUTES + " minutes." };
        }
        write(KEYS.lock + id, { count: count });
        var left = MAX_ATTEMPTS - count;
        return { ok: false, message: "Invalid Employee ID or password. " + left + " attempt" + (left === 1 ? "" : "s") + " remaining." };
      }
      return { ok: false, message: "Invalid Employee ID or password." };
    }

    if (isDeactivated(id)) {
      return { ok: false, message: "This account is inactive. Contact your administrator." };
    }

    remove(KEYS.lock + id);
    var now = Date.now();
    var prof = getProfile(id);
    var session = {
      employeeId: id,
      name: prof.name,
      role: user.role,
      loginTime: new Date(now).toISOString(),
      lastActive: now,
    };
    write(KEYS.user, session);
    try { localStorage.setItem(KEYS.role, user.role); } catch (e) {}
    write(KEYS.sess, { id: id, role: user.role, t: now }); /* used by 404.html */
    return { ok: true, session: session };
  }

  /* ---------- session ---------- */
  function getSession() {
    var s = read(KEYS.user, null);
    if (!s || typeof s !== "object" || !s.employeeId || !USERS[normId(s.employeeId)]) return null;
    var last = s.lastActive || (s.loginTime ? Date.parse(s.loginTime) : 0);
    if (!last || Date.now() - last > IDLE_MINUTES * 60000) {
      clearSession();
      return null;
    }
    s.employeeId = normId(s.employeeId);
    s.role = USERS[s.employeeId].role; /* role always comes from the directory */
    return s;
  }

  function touchSession() {
    var s = read(KEYS.user, null);
    if (!s) return;
    s.lastActive = Date.now();
    write(KEYS.user, s);
  }

  function clearSession() {
    remove(KEYS.user);
    remove(KEYS.role);
    remove(KEYS.sess);
  }

  /* ---------- profile (persists across sign-ins) ---------- */
  function getProfile(id) {
    id = normId(id);
    var base = USERS[id] || { name: id, role: "", dept: "" };
    var saved = read(KEYS.profile + id, {}) || {};
    return {
      username: id,
      employeeId: id,
      name: saved.name || base.name,
      /* Email and department come from the directory - not user-editable */
      email: id.toLowerCase() + "@baseltrack.com",
      department: base.dept,
      phone: saved.phone || "",
      photo: getPhoto(id),
      updatedAt: saved.updatedAt || null,
    };
  }

  function getPhoto(id) {
    try {
      return localStorage.getItem(KEYS.photo + normId(id)) || "";
    } catch (e) {
      return "";
    }
  }

  /* Only the full name, mobile number and photo can be changed.
     photo: undefined = leave as is, "" = remove, data URL = replace. */
  function saveProfile(id, data) {
    id = normId(id);
    var errs = {};
    var nameErr = validateName(data.name);
    var phoneErr = validatePhone(data.phone);
    if (nameErr) errs.name = nameErr;
    if (phoneErr) errs.phone = phoneErr;
    if (Object.keys(errs).length) return { ok: false, errors: errs };

    var rec = {
      name: data.name.trim().replace(/\s+/g, " "),
      phone: String(data.phone || "").trim(),
      updatedAt: new Date().toISOString(),
    };
    if (!write(KEYS.profile + id, rec)) return { ok: false, errors: { _form: "Could not save - browser storage is unavailable." } };

    if (data.photo !== undefined) {
      try {
        if (data.photo) localStorage.setItem(KEYS.photo + id, data.photo);
        else localStorage.removeItem(KEYS.photo + id);
      } catch (e) {
        return { ok: false, errors: { _form: "Photo is too large for browser storage. Try a smaller image." } };
      }
    }

    var s = read(KEYS.user, null);
    if (s && normId(s.employeeId) === id) {
      s.name = rec.name;
      write(KEYS.user, s);
    }
    return { ok: true, profile: getProfile(id) };
  }

  /* ---------- password change ---------- */
  function changePassword(id, current, next, confirm) {
    id = normId(id);
    var errs = {};
    if (!current) errs.current = "Enter your current password.";
    else if (hash(current) !== passwordHashFor(id)) errs.current = "Current password is incorrect.";

    if (!next) errs.next = "Enter a new password.";
    else {
      var failed = passwordRules(next).filter(function (r) { return !r.ok; });
      if (failed.length) errs.next = "Password must have: " + failed.map(function (r) { return r.label.toLowerCase(); }).join(", ") + ".";
      else if (current && next === current) errs.next = "New password must be different from the current password.";
    }

    if (!confirm) errs.confirm = "Confirm your new password.";
    else if (next !== confirm) errs.confirm = "Passwords do not match.";

    if (Object.keys(errs).length) return { ok: false, errors: errs };
    if (!write(KEYS.pw + id, hash(next))) return { ok: false, errors: { _form: "Could not save - browser storage is unavailable." } };
    return { ok: true };
  }

  /* ---------- helpers for other scripts ---------- */
  function initialsOf(name) {
    var parts = String(name || "").trim().split(/\s+/).filter(Boolean);
    if (!parts.length) return "BT";
    return (parts[0][0] + (parts.length > 1 ? parts[parts.length - 1][0] : parts[0][1] || "")).toUpperCase();
  }

  window.BTAuth = {
    KEYS: KEYS,
    USERS: USERS,
    IDLE_MINUTES: IDLE_MINUTES,
    signIn: signIn,
    getSession: getSession,
    touchSession: touchSession,
    clearSession: clearSession,
    getProfile: getProfile,
    getPhoto: getPhoto,
    saveProfile: saveProfile,
    changePassword: changePassword,
    passwordRules: passwordRules,
    validateEmployeeId: validateEmployeeId,
    validateLoginPassword: validateLoginPassword,
    validateEmail: validateEmail,
    validatePhone: validatePhone,
    validateName: validateName,
    initialsOf: initialsOf,
    read: read,
    write: write,
  };
})();
