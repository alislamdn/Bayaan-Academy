// Bayaan Academy staff hook: shows staff banner/announcements/maintenance
// from the Staff Control Center (/staff.html) and reports browser errors
// to the staff error log. Safe no-op if the API is unavailable.
(function () {
  var reported = {};
  function report(message, source, stack) {
    try {
      var key = String(message || "").slice(0, 200);
      if (!key || reported[key]) return;
      reported[key] = true;
      fetch("/api/staff/errors", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          message: key,
          source: String(source || "").slice(0, 300),
          stack: String(stack || "").slice(0, 2000),
          page: location.pathname + location.hash,
          userAgent: navigator.userAgent,
        }),
        keepalive: true,
      }).catch(function () {});
    } catch (e) { /* never break the portal */ }
  }
  window.addEventListener("error", function (e) {
    report(e.message, (e.filename || "") + ":" + (e.lineno || ""), e.error && e.error.stack);
  });
  window.addEventListener("unhandledrejection", function (e) {
    var r = e.reason || {};
    report("Unhandled rejection: " + (r.message || r), "", r.stack);
  });

  function el(tag, css, text) {
    var n = document.createElement(tag);
    if (css) n.style.cssText = css;
    if (text) n.textContent = text;
    return n;
  }

  try { if (!sessionStorage.getItem("bayaan_visit")) { sessionStorage.setItem("bayaan_visit","1"); fetch("/api/staff/visit",{method:"POST",headers:{"Content-Type":"application/json"},body:"{}",keepalive:true}).catch(function(){}); } } catch(e) {}
  fetch("/api/staff/content", { headers: { Accept: "application/json" } })
    .then(function (r) { return r.ok ? r.json() : null; })
    .then(function (data) {
      if (!data || !data.ok || !data.content) return;
      var c = data.content;
      window.__BAYAAN_STAFF_CONTENT__ = c;

      if (c.maintenance && c.maintenance.enabled) {
        var overlay = el("div",
          "position:fixed;inset:0;z-index:99998;background:#06281d;color:#ecfdf5;display:flex;align-items:center;justify-content:center;padding:24px;text-align:center;font-family:Inter,system-ui,sans-serif");
        var box = el("div", "max-width:520px");
        box.appendChild(el("div", "font-size:42px;margin-bottom:12px", "🕌"));
        box.appendChild(el("h1", "font-size:26px;font-weight:800;margin:0 0 10px", "Bayaan Academy"));
        box.appendChild(el("p", "font-size:16px;line-height:1.6;opacity:.92", c.maintenance.message || "Briefly down for maintenance."));
        var staffLink = el("a", "display:inline-block;margin-top:18px;color:#fbbf24;font-weight:700", "Staff login →");
        staffLink.href = "/staff.html";
        box.appendChild(staffLink);
        overlay.appendChild(box);
        document.body.appendChild(overlay);
        return;
      }

      var pinned = (c.announcements || []).filter(function (a) { return a.pinned; });
      var bannerText = c.banner && c.banner.enabled ? c.banner.text : "";
      if (!bannerText && pinned.length) bannerText = pinned[0].title + (pinned[0].body ? " — " + pinned[0].body : "");
      if (bannerText) {
        var bar = el("div",
          "position:fixed;top:0;left:0;right:0;z-index:99997;background:linear-gradient(90deg,#065f46,#097752);color:#fff;padding:9px 42px 9px 14px;text-align:center;font:600 14px Inter,system-ui,sans-serif;box-shadow:0 2px 10px rgba(0,0,0,.25)");
        bar.appendChild(el("span", "", "📣 " + bannerText + " "));
        if (c.banner && c.banner.linkUrl) {
          var a = el("a", "color:#fde68a;font-weight:800;text-decoration:underline", c.banner.linkText || "Open");
          a.href = c.banner.linkUrl; a.target = "_blank"; a.rel = "noopener";
          bar.appendChild(a);
        }
        var close = el("button", "position:absolute;right:8px;top:50%;transform:translateY(-50%);background:transparent;border:0;color:#fff;font-size:18px;cursor:pointer", "×");
        close.setAttribute("aria-label", "Dismiss announcement");
        close.onclick = function () { bar.remove(); document.body.style.paddingTop = ""; };
        bar.appendChild(close);
        document.body.appendChild(bar);
        document.body.style.paddingTop = bar.offsetHeight + "px";
      }

      var staff = el("a",
        "position:fixed;right:12px;bottom:12px;z-index:99996;background:#06281d;color:#fbbf24;border:1px solid #b45309;padding:7px 12px;border-radius:999px;font:700 12px Inter,system-ui,sans-serif;text-decoration:none;box-shadow:0 4px 14px rgba(0,0,0,.3)",
        "Staff Control");
      staff.href = "/staff.html";
      staff.title = "Bayaan Academy employee/staff dashboard";
      document.body.appendChild(staff);
    })
    .catch(function () { /* portal works normally without staff content */ });
})();
