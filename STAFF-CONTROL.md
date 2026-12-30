# Bayaan Academy — Staff Control Center

Live at **https://class-for-education.netlify.app/staff.html** (also `/staff`).
Layout matches the approved navy/gold Staff Control mockup: sidebar, greeting +
search + Quick Deploy, stat cards, Deploy Updates / Fix Errors / Content Control
panels, Recent Deployments, Site Health, Recent Activity.

## First-time setup (owner, do immediately)
1. Open `/staff.html`.
2. Create the owner account with `dawude627@gmail.com` or a `@bayaanacademy.com`
   email and your own password (10+ characters). No password is hardcoded.
3. Add other employees in **Staff & Roles** (editor or admin) with a temporary
   password they change in Settings.

## What staff can control
- **Dashboard** — visitors, pending updates, open errors, content, health score.
- **Deploy Updates** — one-click production deploy (after build-hook setup below),
  health check, release history, rollback instructions, fix-code workflow.
- **Error & Fixes** — real browser errors from the portal, severity, page, count,
  stack, suggested fix, copy-for-developer, resolve/clear.
- **Content Control** — homepage banner, maintenance mode, page-section toggles,
  advanced content JSON. Saves go live instantly (Netlify Blobs), no deploy.
- **Courses & Classes** — publish classes with teacher/schedule/join link.
- **Students** — staff-only directory (never public), search, grade counts.
- **Admissions** — applicant pipeline New → Review → Interview → Accepted…
- **Staff & Roles** — create/remove staff logins, owner/admin/editor roles.
- **Announcements** — publish + pin to the portal top banner.
- **Events & Calendar** — breaks, parent meetings, competitions, Ramadan schedule.
- **Media Library** — image/video/document links for the portal.
- **Analytics** — real portal visit counts (session-based, no student tracking),
  students/admissions/errors overview.
- **Staff Tasks** — shared office to-do list + shared staff notes.
- **Settings** — change password, backup export/import (JSON), audit log.

The portal (`index.html`) loads `staff-hook.js`: shows the staff banner/pinned
announcement, maintenance screen, a small “Staff Control” button, counts visits,
and reports browser errors to the staff log. If the API is down, the portal
works normally.

## One-time deploy-hook setup (Netlify owner)
Deploy Now needs a build hook:
1. Netlify → class-for-education → Site settings → Build & deploy → Build hooks
   → Add build hook (branch `main`).
2. Copy the hook URL into Environment variables as `NETLIFY_BUILD_HOOK_URL`.
3. Deploy once from Netlify so the function picks it up.
Each production deploy costs Netlify credits (~15 on Free) — bundle code changes.
Content edits never need a deploy.

## Security notes
- Passwords hashed with scrypt + per-user salt; sessions are HMAC-signed,
  HttpOnly cookies (12h). Optional env `STAFF_SESSION_SECRET`.
- Owner setup only works while zero staff accounts exist and only for
  `dawude627@gmail.com` / `@bayaanacademy.com` / `alislam-md@agentmail.to`.
- Students/admissions/tasks are behind staff login; the public content endpoint
  only returns banner/announcements/classes/events/media/sections.
- Data lives in Netlify Blobs store `bayaan-staff` (users, content, private,
  errors, audit, stats). Export backups from Settings regularly.

## School modules added (local, awaiting Dawud deploy confirmation)
Attendance, Grades & Report Cards, Tuition & Fees, Parent Portal messages +
guardian directory, Prayer & Jummah (live Aladhan times + school iqamah),
Lunch Menu (halal/allergy), Bus Routes, Library checkouts, Jobs & Careers
(public postings + staff-only applications). Calendar = Events & Calendar;
Admissions pipeline already included. All school records are staff-only
behind login; jobs postings + prayer settings are public content.

## Two employee places + invite links (local, awaiting Dawud deploy confirmation)
Sign-in screen has two places: **🕌 Al-Islam MD Employees** and
**🎓 Bayaan Academy Employees**. Every login belongs to one place
(`org: alislam | bayaan`); the owner belongs to both and can switch in the
sidebar. Server enforces separation: Bayaan logins never receive Al-Islam MD
tasks/projects/announcements/notes or AIMD employee directory, and Al-Islam MD
logins never receive students/admissions/attendance/grades/tuition/etc.
Al-Islam MD place: home, employees, projects & clients, team tasks, team
announcements/notes, deploy, errors, site content. Bayaan place: all school
modules. Staff & Roles shows each employee's place.

**Why sign-in did not work:** live `/api/staff/status` returned
`setupNeeded:true` — no owner account had been created yet, so no email +
password could sign in. Fix: Dawud opens `/staff.html`, picks a place, creates
the owner account with `dawude627@gmail.com` or `al-islam-md@agentmail.to`
(the two Al-Islam MD owner emails on record) and sets his own password
(10+ chars) on that screen. Passwords are never in code/chat; only scrypt
hashes are stored. The second owner email can then be added in Staff & Roles
(or by invite) with a password Dawud chooses.

**Secure invite links:** Staff & Roles → Secure Invite Link. Admin/owner picks
place + role, optionally locks to an email, gets a one-time link
(`/staff.html?invite=…`, 7-day expiry, token stored only as SHA-256 hash,
revocable). Employee opens it, enters name + email + desired password, account
is created in that place, and they sign in every time after with the same
email + password.

**Google Sign-In:** email + password is the primary working sign-in. Google
only works after the owner creates a Google OAuth Web Client ID (Google Cloud
Console → APIs & Services → Credentials; authorized JavaScript origin
`https://class-for-education.netlify.app`) and sets `GOOGLE_CLIENT_ID` in
Netlify env vars + redeploys. Then the login screen shows the real Google
button; server verifies the credential audience and only lets existing staff
emails in. Until then the Google button explains this instead of failing.
