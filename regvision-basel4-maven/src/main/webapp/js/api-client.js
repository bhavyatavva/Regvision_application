/* =========================================================
   REG VISION / BASELTRACK - SHARED HTTP API CLIENT
   Uses relative URLs so it works under any WAR context path.
   ========================================================= */
(function () {
  "use strict";

  async function request(path, options) {
    var opts = Object.assign({
      method: "GET",
      credentials: "same-origin",
      headers: {}
    }, options || {});

    if (opts.body && typeof opts.body === "object" && !(opts.body instanceof FormData)) {
      opts.headers["Content-Type"] = "application/json";
      opts.body = JSON.stringify(opts.body);
    }

    var cleanPath = String(path || "").replace(/^\/+/, "");
    var response = await fetch(cleanPath, opts);
    var json = null;
    try {
      json = await response.json();
    } catch (e) {
      json = { ok: false, message: "Unexpected server response (" + response.status + ")." };
    }

    if (response.status === 401 && cleanPath !== "api/auth/login" && cleanPath !== "api/auth/session") {
      try {
        localStorage.removeItem("baseltrack-user");
        localStorage.removeItem("baseltrack-role");
      } catch (e) {}
    }

    return {
      status: response.status,
      ok: !!(json && json.ok && response.ok),
      message: (json && json.message) || "",
      data: json ? json.data : null,
      errors: json ? json.errors : null
    };
  }

  window.BTApi = {
    get: function (path) { return request(path, { method: "GET" }); },
    post: function (path, body) { return request(path, { method: "POST", body: body }); },
    put: function (path, body) { return request(path, { method: "PUT", body: body }); },
    del: function (path) { return request(path, { method: "DELETE" }); },
    isServerMode: function () { return location.protocol === "http:" || location.protocol === "https:"; }
  };
})();
