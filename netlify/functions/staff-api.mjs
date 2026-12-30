// Bayaan Academy Staff Control API — Netlify Function
// Storage: Netlify Blobs (store "bayaan-staff"). No hardcoded passwords:
// the first owner sets their own password on /staff.html (setup is only
// available while no staff account exists, and only for Bayaan/Al-Islam MD
// owner emails). Deploy trigger uses NETLIFY_BUILD_HOOK_URL env var if set.
import { createHmac, randomBytes, scryptSync, timingSafeEqual } from "node:crypto";

let blobsStore = null;
let memoryFallback = null;
async function store() {
  if (blobsStore) return blobsStore;
  try {
    const { getStore } = await import("@netlify/blobs");
    blobsStore = getStore("bayaan-staff");
    return blobsStore;
  } catch {
    if (!memoryFallback) {
      const map = new Map();
      memoryFallback = {
        async get(key, opts) {
          const v = map.get(key);
          if (v === undefined) return null;
          return opts?.type === "json" ? JSON.parse(v) : v;
        },
        async setJSON(key, value) { map.set(key, JSON.stringify(value)); },
        async set(key, value) { map.set(key, value); },
      };
    }
    return memoryFallback;
  }
}
const usingMemory = () => !!memoryFallback && !blobsStore;

async function readJSON(key, fallback) {
  const s = await store();
  try {
    const v = await s.get(key, { type: "json" });
    return v ?? fallback;
  } catch { return fallback; }
}
async function writeJSON(key, value) {
  const s = await store();
  await s.setJSON(key, value);
}

const DEFAULT_CONTENT = {
  banner: { enabled: false, text: "", linkText: "", linkUrl: "" },
  maintenance: { enabled: false, message: "Bayaan Academy portal is briefly down for maintenance. Please check back soon, inshaAllah." },
  announcements: [],
  classes: [],
  events: [],
  media: [],
  jobs: [],
  prayer: { city: "New York", country: "US", iqamah: "", jummah: "" },
  sections: { heroBanner: true, quranHifz: true, admissions: true, newsEvents: true, classes: true, announcements: true },
  updatedAt: null,
  updatedBy: null,
  version: 1,
};

function json(status, body, extraHeaders = {}) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json", "Cache-Control": "no-store", ...extraHeaders },
  });
}
const clean = (v, max = 500) => String(v ?? "").slice(0, max).trim();
const isEmail = (v) => /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(v);

function hashPassword(password, salt = randomBytes(16).toString("hex")) {
  return { salt, hash: scryptSync(password, salt, 64).toString("hex") };
}
function verifyPassword(password, user) {
  const { hash } = hashPassword(password, user.salt);
  const a = Buffer.from(hash, "hex"), b = Buffer.from(user.hash, "hex");
  return a.length === b.length && timingSafeEqual(a, b);
}

async function sessionSecret() {
  if (process.env.STAFF_SESSION_SECRET) return process.env.STAFF_SESSION_SECRET;
  let secret = await readJSON("session-secret", null);
  if (!secret) {
    secret = randomBytes(32).toString("hex");
    await writeJSON("session-secret", secret);
  }
  return secret;
}
async function makeToken(user) {
  const payload = Buffer.from(JSON.stringify({
    email: user.email, role: user.role, name: user.name,
    exp: Date.now() + 12 * 60 * 60 * 1000,
  })).toString("base64url");
  const sig = createHmac("sha256", await sessionSecret()).update(payload).digest("base64url");
  return `${payload}.${sig}`;
}
async function authUser(req) {
  let token = "";
  const auth = req.headers.get("authorization") || "";
  if (auth.startsWith("Bearer ")) token = auth.slice(7);
  if (!token) {
    const cookie = req.headers.get("cookie") || "";
    const m = cookie.match(/bayaan_staff=([^;]+)/);
    if (m) token = decodeURIComponent(m[1]);
  }
  if (!token || !token.includes(".")) return null;
  const [payload, sig] = token.split(".");
  const expected = createHmac("sha256", await sessionSecret()).update(payload).digest("base64url");
  const a = Buffer.from(sig), b = Buffer.from(expected);
  if (a.length !== b.length || !timingSafeEqual(a, b)) return null;
  try {
    const data = JSON.parse(Buffer.from(payload, "base64url").toString());
    if (!data.exp || data.exp < Date.now()) return null;
    const users = await readJSON("users", []);
    const user = users.find((u) => u.email === data.email);
    if (!user) return null;
    return { email: user.email, role: user.role, name: user.name };
  } catch { return null; }
}
function sessionCookie(token) {
  return `bayaan_staff=${encodeURIComponent(token)}; HttpOnly; Secure; SameSite=Lax; Path=/; Max-Age=${12 * 60 * 60}`;
}

async function audit(email, action, detail = "") {
  const log = await readJSON("audit", []);
  log.unshift({ at: new Date().toISOString(), email, action, detail: clean(detail, 300) });
  await writeJSON("audit", log.slice(0, 200));
}

function sanitizeContent(input, user) {
  const c = structuredClone(DEFAULT_CONTENT);
  if (input?.banner) c.banner = {
    enabled: !!input.banner.enabled,
    text: clean(input.banner.text, 300),
    linkText: clean(input.banner.linkText, 60),
    linkUrl: /^https?:\/\//.test(clean(input.banner.linkUrl, 500)) ? clean(input.banner.linkUrl, 500) : "",
  };
  if (input?.maintenance) c.maintenance = {
    enabled: !!input.maintenance.enabled,
    message: clean(input.maintenance.message, 500) || DEFAULT_CONTENT.maintenance.message,
  };
  c.announcements = (Array.isArray(input?.announcements) ? input.announcements : []).slice(0, 50).map((a) => ({
    id: clean(a.id, 60) || randomBytes(6).toString("hex"),
    title: clean(a.title, 160),
    body: clean(a.body, 2000),
    pinned: !!a.pinned,
    date: clean(a.date, 40) || new Date().toISOString().slice(0, 10),
  })).filter((a) => a.title || a.body);
  c.classes = (Array.isArray(input?.classes) ? input.classes : []).slice(0, 100).map((k) => ({
    id: clean(k.id, 60) || randomBytes(6).toString("hex"),
    name: clean(k.name, 160),
    teacher: clean(k.teacher, 120),
    schedule: clean(k.schedule, 200),
    link: /^https?:\/\//.test(clean(k.link, 500)) ? clean(k.link, 500) : "",
    notes: clean(k.notes, 1000),
  })).filter((k) => k.name);
  c.events = (Array.isArray(input?.events) ? input.events : []).slice(0, 60).map((e) => ({
    id: clean(e.id, 60) || randomBytes(6).toString("hex"),
    title: clean(e.title, 160), date: clean(e.date, 40), time: clean(e.time, 60),
    location: clean(e.location, 160), notes: clean(e.notes, 1000),
  })).filter((e) => e.title);
  c.media = (Array.isArray(input?.media) ? input.media : []).slice(0, 60).map((m) => ({
    id: clean(m.id, 60) || randomBytes(6).toString("hex"),
    title: clean(m.title, 160),
    url: /^https?:\/\//.test(clean(m.url, 800)) || clean(m.url, 800).startsWith("/") ? clean(m.url, 800) : "",
    kind: ["image", "video", "document", "link"].includes(m.kind) ? m.kind : "link",
    visible: m.visible !== false,
  })).filter((m) => m.title && m.url);
  if (input?.sections) for (const k of Object.keys(c.sections)) c.sections[k] = input.sections[k] !== false;
  c.jobs = (Array.isArray(input?.jobs) ? input.jobs : []).slice(0, 60).map((j) => ({
    id: clean(j.id, 60) || randomBytes(6).toString("hex"),
    title: clean(j.title, 160), department: clean(j.department, 120), type: clean(j.type, 60),
    location: clean(j.location, 160), description: clean(j.description, 2000),
    applyEmail: clean(j.applyEmail, 200), open: j.open !== false,
  })).filter((j) => j.title);
  if (input?.prayer) c.prayer = { city: clean(input.prayer.city, 80) || "New York", country: clean(input.prayer.country, 80) || "US", iqamah: clean(input.prayer.iqamah, 500), jummah: clean(input.prayer.jummah, 300) };
  c.updatedAt = new Date().toISOString();
  c.updatedBy = user.email;
  c.version = (Number(input?.version) || 1) + 1;
  return c;
}

export default async (req) => {
  const url = new URL(req.url);
  const path = url.pathname.replace(/^.*\/staff-api/, "").replace(/^\/api\/staff/, "") || "/";
  const method = req.method;
  let body = {};
  if (method === "POST" || method === "PUT") {
    try { body = await req.json(); } catch { body = {}; }
  }

  try {
    // ---- Public: site content (banner, announcements, classes, maintenance)
    if (path === "/content" && method === "GET") {
      const content = await readJSON("content", DEFAULT_CONTENT);
      return json(200, { ok: true, content });
    }

    // ---- Public: browser error reporting from the portal hook
    if (path === "/errors" && method === "POST") {
      const message = clean(body.message, 500);
      if (!message) return json(400, { ok: false, error: "message required" });
      const errors = await readJSON("errors", []);
      const key = `${message}|${clean(body.source, 200)}`;
      const existing = errors.find((e) => e.key === key && !e.resolved);
      if (existing) {
        existing.count += 1;
        existing.lastSeen = new Date().toISOString();
      } else {
        errors.unshift({
          id: randomBytes(6).toString("hex"), key, message,
          source: clean(body.source, 300), stack: clean(body.stack, 2000),
          page: clean(body.page, 300), userAgent: clean(body.userAgent, 300),
          count: 1, resolved: false,
          firstSeen: new Date().toISOString(), lastSeen: new Date().toISOString(),
        });
      }
      await writeJSON("errors", errors.slice(0, 200));
      return json(200, { ok: true });
    }

    if (path === "/visit" && method === "POST") {
      const stats = await readJSON("stats", { total: 0, days: {} });
      const day = new Date().toISOString().slice(0, 10);
      stats.total = (stats.total || 0) + 1;
      stats.days[day] = (stats.days[day] || 0) + 1;
      const keys = Object.keys(stats.days).sort();
      while (keys.length > 60) delete stats.days[keys.shift()];
      await writeJSON("stats", stats);
      return json(200, { ok: true });
    }

    // ---- Setup / login status
    if (path === "/status" && method === "GET") {
      const users = await readJSON("users", []);
      const user = await authUser(req);
      return json(200, {
        ok: true,
        setupNeeded: users.length === 0,
        user,
        deployHookConfigured: !!process.env.NETLIFY_BUILD_HOOK_URL,
        storage: usingMemory() ? "memory-fallback" : "netlify-blobs",
        commit: process.env.COMMIT_REF || null,
        branch: process.env.BRANCH || null,
      });
    }

    if (path === "/setup" && method === "POST") {
      const users = await readJSON("users", []);
      if (users.length > 0) return json(409, { ok: false, error: "Staff setup is already done. Please log in." });
      const email = clean(body.email, 200).toLowerCase();
      const name = clean(body.name, 120);
      const password = String(body.password || "");
      const allowed = email === "dawude627@gmail.com" || email.endsWith("@bayaanacademy.com") || email === "alislam-md@agentmail.to";
      if (!isEmail(email) || !allowed) return json(400, { ok: false, error: "Owner setup is only for dawude627@gmail.com or a @bayaanacademy.com email." });
      if (password.length < 10) return json(400, { ok: false, error: "Password must be at least 10 characters." });
      const user = { email, name: name || "Owner", role: "owner", ...hashPassword(password), createdAt: new Date().toISOString() };
      await writeJSON("users", [user]);
      await audit(email, "owner-setup");
      const token = await makeToken(user);
      return json(200, { ok: true, user: { email, name: user.name, role: "owner" } }, { "Set-Cookie": sessionCookie(token) });
    }

    if (path === "/login" && method === "POST") {
      const email = clean(body.email, 200).toLowerCase();
      const password = String(body.password || "");
      const users = await readJSON("users", []);
      const user = users.find((u) => u.email === email);
      if (!user || !verifyPassword(password, user)) return json(401, { ok: false, error: "Email or password not recognized." });
      await audit(email, "login");
      const token = await makeToken(user);
      return json(200, { ok: true, user: { email: user.email, name: user.name, role: user.role } }, { "Set-Cookie": sessionCookie(token) });
    }

    if (path === "/logout" && method === "POST") {
      return json(200, { ok: true }, { "Set-Cookie": "bayaan_staff=; HttpOnly; Secure; SameSite=Lax; Path=/; Max-Age=0" });
    }

    // ---- Everything below needs staff login
    const user = await authUser(req);
    if (!user) return json(401, { ok: false, error: "Please log in as staff." });

    if (path === "/content" && method === "POST") {
      const content = sanitizeContent(body.content, user);
      await writeJSON("content", content);
      await audit(user.email, "content-save", `v${content.version}: ${content.announcements.length} announcements, ${content.classes.length} classes, banner ${content.banner.enabled ? "on" : "off"}, maintenance ${content.maintenance.enabled ? "on" : "off"}`);
      return json(200, { ok: true, content });
    }

    if (path === "/errors" && method === "GET") {
      return json(200, { ok: true, errors: await readJSON("errors", []) });
    }
    if (path === "/errors/resolve" && method === "POST") {
      const errors = await readJSON("errors", []);
      for (const e of errors) if (body.all || e.id === body.id) e.resolved = true;
      await writeJSON("errors", errors);
      await audit(user.email, "errors-resolve", body.all ? "all" : clean(body.id, 60));
      return json(200, { ok: true, errors });
    }
    if (path === "/errors/clear" && method === "POST") {
      if (user.role !== "owner" && user.role !== "admin") return json(403, { ok: false, error: "Admin/owner only." });
      await writeJSON("errors", []);
      await audit(user.email, "errors-clear");
      return json(200, { ok: true, errors: [] });
    }

    if (path === "/deploy" && method === "POST") {
      if (user.role !== "owner" && user.role !== "admin") return json(403, { ok: false, error: "Admin/owner only." });
      const hook = process.env.NETLIFY_BUILD_HOOK_URL;
      if (!hook) return json(400, {
        ok: false,
        error: "Deploy hook not set up yet. In Netlify: Site settings → Build & deploy → Build hooks → Add build hook (branch: main), then add it as env var NETLIFY_BUILD_HOOK_URL and redeploy once. After that this button deploys updates.",
      });
      const res = await fetch(hook, { method: "POST", body: JSON.stringify({ trigger_title: `Staff deploy by ${user.email}` }) });
      await audit(user.email, "deploy-trigger", `hook status ${res.status}`);
      return json(res.ok ? 200 : 502, { ok: res.ok, status: res.status, message: res.ok ? "Deploy started on Netlify. Give it about a minute, then refresh the site." : "Netlify build hook returned an error." });
    }

    if (path === "/users" && method === "GET") {
      const users = await readJSON("users", []);
      return json(200, { ok: true, users: users.map(({ email, name, role, createdAt }) => ({ email, name, role, createdAt })) });
    }
    if (path === "/users" && method === "POST") {
      if (user.role !== "owner" && user.role !== "admin") return json(403, { ok: false, error: "Admin/owner only." });
      const email = clean(body.email, 200).toLowerCase();
      const name = clean(body.name, 120);
      const role = ["admin", "editor"].includes(body.role) ? body.role : "editor";
      const password = String(body.password || "");
      if (!isEmail(email)) return json(400, { ok: false, error: "Valid email required." });
      if (password.length < 10) return json(400, { ok: false, error: "Temporary password must be at least 10 characters." });
      const users = await readJSON("users", []);
      if (users.some((u) => u.email === email)) return json(409, { ok: false, error: "That staff email already exists." });
      users.push({ email, name: name || email, role, ...hashPassword(password), createdAt: new Date().toISOString(), createdBy: user.email });
      await writeJSON("users", users);
      await audit(user.email, "staff-add", `${email} (${role})`);
      return json(200, { ok: true });
    }
    if (path === "/users/delete" && method === "POST") {
      if (user.role !== "owner") return json(403, { ok: false, error: "Owner only." });
      const email = clean(body.email, 200).toLowerCase();
      if (email === user.email) return json(400, { ok: false, error: "You cannot delete your own account." });
      const users = (await readJSON("users", [])).filter((u) => u.email !== email);
      await writeJSON("users", users);
      await audit(user.email, "staff-delete", email);
      return json(200, { ok: true });
    }
    if (path === "/password" && method === "POST") {
      const current = String(body.current || ""), next = String(body.next || "");
      if (next.length < 10) return json(400, { ok: false, error: "New password must be at least 10 characters." });
      const users = await readJSON("users", []);
      const me = users.find((u) => u.email === user.email);
      if (!me || !verifyPassword(current, me)) return json(401, { ok: false, error: "Current password is wrong." });
      Object.assign(me, hashPassword(next));
      await writeJSON("users", users);
      await audit(user.email, "password-change");
      return json(200, { ok: true });
    }

    if (path === "/stats" && method === "GET") {
      return json(200, { ok: true, stats: await readJSON("stats", { total: 0, days: {} }) });
    }
    if (path === "/private" && method === "GET") {
      return json(200, { ok: true, data: await readJSON("private", { students: [], admissions: [], tasks: [], notes: "", attendance: [], grades: [], tuition: [], lunch: [], bus: [], library: [], parentMessages: [], jobApplications: [] }) });
    }
    if (path === "/private" && method === "POST") {
      const d = body.data || {};
      const data = {
        students: (Array.isArray(d.students) ? d.students : []).slice(0, 500).map((x) => ({
          id: clean(x.id, 60) || randomBytes(6).toString("hex"),
          name: clean(x.name, 120), grade: clean(x.grade, 60), className: clean(x.className, 120),
          guardian: clean(x.guardian, 120), guardianEmail: clean(x.guardianEmail, 200),
          status: ["Active", "Applicant", "Waitlist", "Graduated", "Inactive"].includes(x.status) ? x.status : "Active",
          notes: clean(x.notes, 1000),
        })).filter((x) => x.name),
        admissions: (Array.isArray(d.admissions) ? d.admissions : []).slice(0, 300).map((x) => ({
          id: clean(x.id, 60) || randomBytes(6).toString("hex"),
          name: clean(x.name, 120), grade: clean(x.grade, 60), guardianEmail: clean(x.guardianEmail, 200),
          stage: ["New", "Review", "Interview", "Accepted", "Waitlist", "Declined"].includes(x.stage) ? x.stage : "New",
          date: clean(x.date, 40), notes: clean(x.notes, 1000),
        })).filter((x) => x.name),
        tasks: (Array.isArray(d.tasks) ? d.tasks : []).slice(0, 200).map((x) => ({
          id: clean(x.id, 60) || randomBytes(6).toString("hex"),
          title: clean(x.title, 200), owner: clean(x.owner, 120), due: clean(x.due, 40),
          done: !!x.done, priority: ["High", "Medium", "Low"].includes(x.priority) ? x.priority : "Medium",
        })).filter((x) => x.title),
        attendance: (Array.isArray(d.attendance) ? d.attendance : []).slice(0, 2000).map((x) => ({
          id: clean(x.id, 60) || randomBytes(6).toString("hex"), student: clean(x.student, 120),
          date: clean(x.date, 40), status: ["Present","Absent","Late","Excused"].includes(x.status) ? x.status : "Present",
          notes: clean(x.notes, 500),
        })).filter((x) => x.student),
        grades: (Array.isArray(d.grades) ? d.grades : []).slice(0, 2000).map((x) => ({
          id: clean(x.id, 60) || randomBytes(6).toString("hex"), student: clean(x.student, 120),
          subject: clean(x.subject, 120), assignment: clean(x.assignment, 200),
          score: clean(x.score, 40), maxScore: clean(x.maxScore, 40), term: clean(x.term, 60), notes: clean(x.notes, 500),
        })).filter((x) => x.student && x.subject),
        tuition: (Array.isArray(d.tuition) ? d.tuition : []).slice(0, 1000).map((x) => ({
          id: clean(x.id, 60) || randomBytes(6).toString("hex"), student: clean(x.student, 120),
          guardianEmail: clean(x.guardianEmail, 200), amount: clean(x.amount, 40), paid: clean(x.paid, 40),
          due: clean(x.due, 40), status: ["Due","Paid","Partial","Overdue","Waived"].includes(x.status) ? x.status : "Due",
          notes: clean(x.notes, 500),
        })).filter((x) => x.student),
        lunch: (Array.isArray(d.lunch) ? d.lunch : []).slice(0, 500).map((x) => ({
          id: clean(x.id, 60) || randomBytes(6).toString("hex"), date: clean(x.date, 40),
          menu: clean(x.menu, 500), halalNotes: clean(x.halalNotes, 500), allergies: clean(x.allergies, 500),
        })).filter((x) => x.menu),
        bus: (Array.isArray(d.bus) ? d.bus : []).slice(0, 200).map((x) => ({
          id: clean(x.id, 60) || randomBytes(6).toString("hex"), route: clean(x.route, 120),
          driver: clean(x.driver, 120), stops: clean(x.stops, 1000), time: clean(x.time, 120), notes: clean(x.notes, 500),
        })).filter((x) => x.route),
        library: (Array.isArray(d.library) ? d.library : []).slice(0, 1000).map((x) => ({
          id: clean(x.id, 60) || randomBytes(6).toString("hex"), title: clean(x.title, 200),
          author: clean(x.author, 120), category: clean(x.category, 120), copies: clean(x.copies, 20),
          checkedOutTo: clean(x.checkedOutTo, 120), due: clean(x.due, 40),
        })).filter((x) => x.title),
        parentMessages: (Array.isArray(d.parentMessages) ? d.parentMessages : []).slice(0, 500).map((x) => ({
          id: clean(x.id, 60) || randomBytes(6).toString("hex"), guardian: clean(x.guardian, 120),
          guardianEmail: clean(x.guardianEmail, 200), student: clean(x.student, 120),
          subject: clean(x.subject, 200), message: clean(x.message, 2000),
          status: ["Draft","Sent","Replied"].includes(x.status) ? x.status : "Draft", date: clean(x.date, 40),
        })).filter((x) => x.subject || x.message),
        jobApplications: (Array.isArray(d.jobApplications) ? d.jobApplications : []).slice(0, 500).map((x) => ({
          id: clean(x.id, 60) || randomBytes(6).toString("hex"), name: clean(x.name, 120),
          email: clean(x.email, 200), position: clean(x.position, 160),
          stage: ["New","Review","Interview","Hired","Declined"].includes(x.stage) ? x.stage : "New",
          notes: clean(x.notes, 1000),
        })).filter((x) => x.name),
        notes: clean(d.notes, 5000),
        updatedAt: new Date().toISOString(), updatedBy: user.email,
      };
      await writeJSON("private", data);
      await audit(user.email, "private-save", `${data.students.length} students, ${data.admissions.length} admissions, ${data.tasks.length} tasks`);
      return json(200, { ok: true, data });
    }

    if (path === "/audit" && method === "GET") {
      return json(200, { ok: true, audit: await readJSON("audit", []) });
    }

    return json(404, { ok: false, error: "Unknown staff API route." });
  } catch (err) {
    return json(500, { ok: false, error: `Staff API error: ${clean(err?.message, 300)}` });
  }
};

export const config = { path: "/api/staff/*" };
