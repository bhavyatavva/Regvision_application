/* =========================================================
   REG VISION / BASELTRACK - AUTHENTICATION & SESSION STORE
   Uses backend Jakarta Servlet /api/auth/* over HTTP(S).
   ========================================================= */
(function () {
  "use strict";

  var IDLE_MINUTES = 30;
  var KEYS = {
    user: "baseltrack-user",
    role: "baseltrack-role",
    sess: "bt.sess",
    photo: "bt.photo.",
    sidebar: "bt.sidebar"
  };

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
    try { localStorage.removeItem(key); } catch (e) {}
  }
  function normId(id) {
    return String(id || "").trim().toUpperCase();
  }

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
  function passwordRules(pw) {
    pw = String(pw || "");
    return [
      { id: "len", label: "At least 8 characters", ok: pw.length >= 8 },
      { id: "upper", label: "One uppercase letter", ok: /[A-Z]/.test(pw) },
      { id: "lower", label: "One lowercase letter", ok: /[a-z]/.test(pw) },
      { id: "num", label: "One number", ok: /\d/.test(pw) },
      { id: "sym", label: "One special character", ok: /[^A-Za-z0-9]/.test(pw) }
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
    if (!/^[+]?[\d\s()-]{7,20}$/.test(value)) return "Enter a valid phone number.";
    return "";
  }
  function validateName(value) {
    value = String(value || "").trim();
    if (value.length < 2) return "Enter your full name.";
    if (value.length > 60) return "Name is too long (max 60 characters).";
    if (!/^[A-Za-z][A-Za-z .'-]*$/.test(value)) return "Name can contain letters, spaces, . ' and - only.";
    return "";
  }

  function persistSession(u) {
    if (!u) return null;
    var session = {
      userId: u.userId,
      employeeId: u.employeeId || u.username,
      username: u.username,
      name: u.fullName || u.name,
      email: u.email,
      department: u.department || "",
      phone: u.mobileNumber || "",
      role: u.roleCode || u.role,
      loginTime: u.loginTime || new Date().toISOString(),
      lastActive: Date.now()
    };
    write(KEYS.user, session);
    try { localStorage.setItem(KEYS.role, session.role); } catch (e) {}
    write(KEYS.sess, { id: session.employeeId, role: session.role, t: Date.now() });
    return session;
  }

  async function signIn(idInput, password) {
    var idErr = validateEmployeeId(idInput);
    if (idErr) return { ok: false, field: "employeeId", message: idErr };
    var pwErr = validateLoginPassword(password);
    if (pwErr) return { ok: false, field: "password", message: pwErr };

    if (!window.BTApi) return { ok: false, message: "API client unavailable." };
    var res = await window.BTApi.post("api/auth/login", {
      employeeId: normId(idInput),
      password: password
    });
    if (!res.ok || !res.data) {
      return { ok: false, message: res.message || "Invalid Employee ID or password." };
    }
    var session = persistSession(res.data);
    return { ok: true, session: session };
  }

  async function syncSessionFromServer() {
    if (!window.BTApi) return getSession();
    var res = await window.BTApi.get("api/auth/session");
    if (!res.ok || !res.data) {
      clearSession();
      return null;
    }
    return persistSession(res.data);
  }

  function getSession() {
    var s = read(KEYS.user, null);
    if (!s || typeof s !== "object" || !s.employeeId || !s.role) return null;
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

  async function signOut() {
    if (window.BTApi) {
      try { await window.BTApi.post("api/auth/logout", {}); } catch (e) {}
    }
    clearSession();
  }

  function getProfile(id) {
    var s = getSession() || {};
    id = normId(id || s.employeeId);
    return {
      username: id,
      employeeId: id,
      name: s.name || id,
      email: s.email || (id.toLowerCase() + "@baseltrack.com"),
      department: s.department || "",
      phone: s.phone || "",
      photo: getPhoto(id)
    };
  }

  function getPhoto(id) {
    try { return localStorage.getItem(KEYS.photo + normId(id)) || ""; } catch (e) { return ""; }
  }

  async function saveProfile(id, data) {
    var errs = {};
    var nameErr = validateName(data.name);
    var phoneErr = validatePhone(data.phone);
    if (nameErr) errs.name = nameErr;
    if (phoneErr) errs.phone = phoneErr;
    if (Object.keys(errs).length) return { ok: false, errors: errs };

    if (data.photo !== undefined) {
      try {
        if (data.photo) localStorage.setItem(KEYS.photo + normId(id), data.photo);
        else localStorage.removeItem(KEYS.photo + normId(id));
      } catch (e) {}
    }

    var res = await window.BTApi.put("api/auth/profile", {
      name: data.name,
      phone: data.phone
    });
    if (!res.ok) {
      return { ok: false, errors: { _form: res.message || "Unable to update profile." } };
    }
    persistSession(res.data);
    return { ok: true, profile: getProfile(id) };
  }

  async function changePassword(id, current, next, confirm) {
    var errs = {};
    if (!current) errs.current = "Enter your current password.";
    if (!next) errs.next = "Enter a new password.";
    else {
      var failed = passwordRules(next).filter(function (r) { return !r.ok; });
      if (failed.length) errs.next = "Password must have: " + failed.map(function (r) { return r.label.toLowerCase(); }).join(", ") + ".";
      else if (current && next === current) errs.next = "New password must be different from the current password.";
    }
    if (!confirm) errs.confirm = "Confirm your new password.";
    else if (next !== confirm) errs.confirm = "Passwords do not match.";
    if (Object.keys(errs).length) return { ok: false, errors: errs };

    var res = await window.BTApi.put("api/auth/password", {
      currentPassword: current,
      newPassword: next,
      confirmPassword: confirm
    });
    if (!res.ok) {
      return { ok: false, errors: { _form: res.message || "Unable to change password." } };
    }
    return { ok: true };
  }

  function initialsOf(name) {
    var parts = String(name || "").trim().split(/\s+/).filter(Boolean);
    if (!parts.length) return "BT";
    return (parts[0][0] + (parts.length > 1 ? parts[parts.length - 1][0] : parts[0][1] || "")).toUpperCase();
  }

  window.BTAuth = {
    KEYS: KEYS,
    IDLE_MINUTES: IDLE_MINUTES,
    signIn: signIn,
    signOut: signOut,
    syncSessionFromServer: syncSessionFromServer,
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
    write: write
  };
})();
