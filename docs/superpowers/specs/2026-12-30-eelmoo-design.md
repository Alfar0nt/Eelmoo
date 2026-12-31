# Eelmoo — Design Document

- **Date:** 2026-12-30
- **Status:** Approved (2026-12-30)
- **Product:** Eelmoo — pendamping akademik offline-first untuk mahasiswa UPNVJT (Ilmu2 & SIAMIK)
 - **Sources:** `HANDOFF.md`, `AGENTS.md`, `ORCHESTRATION.md`, live recon of Ilmu2 and SIAMIK (2026-12-30, logged-in session)
+- **GitHub repo:** `https://github.com/Alfar0nt/Eelmoo` (`origin` confirmed; static JSON base URL `https://raw.githubusercontent.com/Alfar0nt/Eelmoo/main/data`)

## 1. Intent and Why

Eelmoo is a zero-backend Android app for UPNVJT students. Students currently juggle Ilmu2 (Moodle) for course materials, assignments, and quizzes, and SIAMIK (legacy ASP) for KRS, attendance, and academic profile. Both are desktop-heavy web apps, and Ilmu2 course data disappears when the semester changes.

Eelmoo keeps the student's weekly schedule, deadlines, announcements, and academic roadmap **locally on-device**, renders instantly from Room with no network dependency, and opens Ilmu2/SIAMIK in tuned WebViews when the student wants the real portal. All UI copy is Bahasa Indonesia. The app is hardcoded for UPNVJT in V1; no multi-campus abstraction.

Why the chosen shape:
- No server ever stores student credentials, cookies, or academic data.
- KRS and profile are the student's own data; the app only needs it locally.
- Semester rollover is explicit and user-approved, never destructive, and archives old semesters.

## 2. Goals, Non-Goals, Anti-Goals

### V1 Goals

1. **Spike 0 (Ilmu2 Google SSO gate):** verify Google SSO in Android WebView; define and record the fallback before CSS polish.
2. **Offline-first shell:** instant Room-backed startup; Beranda, Jadwal, Portal, Akademik bottom navigation; offline banner `"Mode Offline — menampilkan data tersimpan"`.
3. **Weekly schedule:** import KRS offline (PDF/image via ML Kit) or pull from SIAMIK; mandatory editable confirmation; weekly recurring schedule; manual editing anywhere in Jadwal.
4. **Portal tabs:** Ilmu2 and SIAMIK WebViews with origin-guarded CSS/JS injection; SIAMIK NPM/password autofill with consent, human CAPTCHA, no auto-submit; read-only DOM extraction for Ilmu2 deadlines/courses and SIAMIK KRS/profile.
5. **Semester management:** active semester, archive per semester, profile (`nama`, `NPM`, `prodi`, `semester`), manual "Mulai Semester Baru" wizard, announcement-triggered rollover popup.
6. **Local notifications:** class reminder (configurable offset), deadline reminder + overdue alert, new announcement notification.
7. **Home-screen widget:** Glance compact + medium showing next class today and nearest deadline.
8. **Zero-backend updates/data:** daily + manual refresh of `updates.json`, `announcements.json` (including semester-action announcements), `academic_roadmap.json` from static GitHub raw JSON.

### Non-Goals (V2+)

AI chatbot, submission/attendance proof vault, post-login SIAMIK KHS/IPS snapshot viewer, "Silent Gap" KRS-vs-Ilmu2 detector, iOS/KMP/cross-platform, F-Droid listing (see 4.3).

### Anti-Goals

- No backend storing credentials/cookies/academic data.
- No multi-campus configuration or generic LMS.
- No CAPTCHA solving/OCR/automation; no auto-submit on SIAMIK login.
- No biometric prompt in V1.
- No silent automatic semester reset or data deletion.
- No arbitrary command/URL execution from remote JSON; no HTML injection into UI.
- No credential autofill without the consent dialog; no injection on redirected/non-login pages.
- No credential logging in logcat, crash messages, or analytics.

## 3. Constraints and Locked Decisions

| Area | Decision |
|---|---|
| Platform | Android native, Kotlin + Jetpack Compose + Material 3 |
| SDK | `minSdk = 26`; compile/target latest stable SDK available at implementation time |
| Local DB | Room (SQLite) — single source of truth |
| Secure storage | Google Tink AEAD + Jetpack DataStore (Proto); **not** `EncryptedSharedPreferences` |
| Background | WorkManager |
| Widget | Jetpack Glance (compact + medium) |
| Portal | Android `WebView` + origin-guarded CSS/JS; read-only JS bridge |
| KRS OCR | Offline; `PdfRenderer` for PDF pages + bundled Google ML Kit Text Recognition (Latin) for PDF bitmaps and images; mandatory edit screen |
| Distribution | GitHub Releases only; bundled ML Kit accepted (Option A chosen; Tesseract/F-Droid flavors dropped) |
| Language | 100% Bahasa Indonesia UI copy, dialogs, notifications, widgets, errors |
| Theme | Material 3; dark default; Light/System toggle; dynamic color on Android 12+ |
| App ID | `id.eelmoo.app` (proposal; trivial to change before first release) |

### Hardcoded origins

- Ilmu2: `https://ilmu2.upnjatim.ac.id`
- SIAMIK: `https://siamik.upnjatim.ac.id`
  - login form: `https://siamik.upnjatim.ac.id/html/siamik/login2023.asp` (POST `masuk2023.asp`)
  - KRS: `https://siamik.upnjatim.ac.id/html/siamik/cetakKRS.asp`
  - profile: `https://siamik.upnjatim.ac.id/html/siamik/main2.asp`
- Ilmu2 CAS SSO: `https://sso.upnjatim.ac.id/cas/login` (navigation allowlist only; no injection/autofill)
- Ilmu2 Google SSO: `accounts.google.com` (navigation allowlist only; no injection/autofill)
- SIAMIK 2026 (`https://server03.upnjatim.ac.id`) is **out of scope for V1**.

### Live recon facts that drive the design

- Ilmu2 is Moodle ("Ilmu 2"). Login page has local username/password, **CAS**, and **Google OAuth2** (`/auth/oauth2/login.php?id=1`). We confirmed the OAuth redirect goes to `accounts.google.com`.
- Ilmu2 logged-in dashboard `/my/courses.php` lists course cards linking to `/course/view.php?id=<courseId>`. Course title patterns vary; lecturer names often appear in the title (`TA Gasal 26/27 - Bu X & Pak Y - IMK - Kelas A`, `... - MKU - Bu X & Bu Y - Pendidikan Bela Negara - Kelas G215`), but not always (`Metodologi Penelitian 2026 Gasal`). The Participants page only exposed `Student` role; teachers were not visible.
- Ilmu2 calendar month view (`/calendar/view.php?view=month`) renders event elements with `data-event-id`, component, event type, title, and activity URL. The AJAX endpoint `core_calendar_get_calendar_event_by_id` works from the page context and returns `id`, `name`, `component`, `eventtype`, `timestart`, `url`, and `course {id, fullname, shortname}`. This is the reliable deadline source.
- Ilmu2 mobile layout at 390px: Bernada/Jadwal/course/assignment pages do not overflow horizontally.
- SIAMIK `cetakKRS.asp` is a plain HTML table (inside `<pre>`), not a PDF: columns `No | Kode | Nama Kuliah | SKS | Kelas | Ruang | Tanggal`. `Tanggal` is the KRS entry timestamp, **not** class day/time. There is **no** day, start/end time, or lecturer in the SIAMIK KRS.
- SIAMIK `main2.asp` displays profile fields: Nama, NPM, Program Studi (also Fakultas, Dosen Wali, etc. — only the three requested fields are stored).
- SIAMIK login includes a human CAPTCHA rendered as text in the page (`<h2>...</h2>`); per policy it is never auto-filled/solved.
- SIAMIK KRS page overflows at 390px (table ~503px wide); custom CSS injection is required.
- Eelmoo repo is currently empty except docs/JSON/skills; no Android project, no commits, no worktrees yet. Two Herdr worker panes exist in the Eelmoo workspace and are idle.
- WSL has no JDK or Android SDK installed yet and `/dev/kvm` is not accessible to user `frank`; toolchain must be installed user-space. A real Android phone is available for Spike 0/UI verification: Xiaomi `fleur` (`TOGQ9PRWPVGMDIL7`, Android 16 / API 36, 1080×2400), connected to Windows ADB; WSL reaches it via `/mnt/d/Dhata/Down/scrcpy-win64-v5.2/adb.exe`. `scrcpy.exe` is in the same directory for the user's live monitor; `agent-device` is the planned ADB accessibility-snapshot/driver tool.

## 4. Approaches Considered

### 4.1 Portal integration

- **A (chosen): WebView + origin-guarded CSS/JS injection + narrow read-only bridge.** Keeps the real Moodle/SIAMIK UIs, lets us theme/compact them, and enables local sync without a backend.
- B: Native reimplementation of Moodle/SIAMIK screens. Rejected: huge scope, brittle against site changes.
- C: Chrome Custom Tabs only. Rejected: no DOM injection/bridge; Chrome cookies are isolated from WebView `CookieManager`, so authenticated DOM sync is impossible.

### 4.2 KRS/schedule data

- **A (chosen): SIAMIK HTML pull + offline PDF/image import, both landing in the same editable confirmation screen.** SIAMIK KRS is clean HTML and gives kode/nama/SKS/kelas/ruang; OCR covers offline/PDF/image input. Day/time/lecturer are edited manually when absent.
- B: Upload-only parser. Rejected as the only path: OCR adds errors and SIAMIK KRS lacks day/time/lecturer anyway.
- C: SIAMIK KRS pull only. Rejected: loses the required offline upload path and fails when not logged in.

Dosen: auto-extract from Ilmu2 course titles with a conservative heuristic; always editable; blank when not matched. Not scraping Participants (teachers hidden).

Weekly schedule: one course can have multiple schedule slots (day, start, end, room); recurring every week; editable in Jadwal at any time.

### 4.3 OCR/distribution

- **A (chosen by user): bundled ML Kit, GitHub Releases only.** Best offline OCR accuracy, fewer moving parts. Not F-Droid publishable because ML Kit is proprietary; "F-Droid compatible" is explicitly dropped for V1.
- B: Tesseract 4 + PdfBox (100% FOSS). Rejected by user.
- C: dual flavors `mlkit` + `foss`. Rejected by user.

### 4.4 Semester rollover trigger

- **A (chosen): manual wizard in Akademik + optional announcement CTA + soft detection banner.** No destructive automation.
- B: auto-detect and reset on missing/new Ilmu2 courses. Rejected: ambiguous and risks archiving while the user is still mid-semester.
- C: no semester model; flat data. Rejected: breaks archiving and notifications.

### 4.5 App structure/DI

- **A (chosen, my call): single `app` Gradle module with layered packages and manual `AppContainer` DI.** Smallest working structure; workers can own disjoint packages. No Hilt/Koin, no multi-module overhead for V1.
- B: multi-module Clean Architecture. Rejected as overkill for one small app; the installed `android-clean-architecture` skill may inform package boundaries, not module count.
- C: Hilt. Rejected for V1; adds KSP/build complexity without enough benefit.

## 5. System Overview

### 5.1 Package layout (proposal)

```
app/src/main/java/id/eelmoo/app/
  EelmooApp.kt, MainActivity.kt, AppContainer.kt
  core/        database, datastore, network, security, notifications, work, widget, util
  data/        entities, dao, repositories, remote, krs/ (parser), matching/
  domain/      models, use cases where useful
  portal/      WebView screens, JS bridge, injection scripts (assets), origin guard
  ui/          theme, navigation, components, home/, schedule/, portal/, academic/,
               profile/, krs/, semester/, announcements/, settings/
```

- Single `app` module, package-by-feature for UI, package-by-layer for core/data.
- Dependencies: Compose BOM, Material 3, Activity Compose, Navigation Compose (or Navigation 3 if stable at build time), Room + KSP, DataStore Proto, Tink Android, WorkManager, Glance, ML Kit text-recognition Latin bundled, OkHttp, kotlinx.serialization. No image loading lib unless needed.
- Manual DI: `AppContainer` created in `EelmooApp`, exposes repositories, database, settings, remote clients, schedulers.
- Coroutines/Flow end-to-end; ViewModels expose `StateFlow<UiState>`.

### 5.2 Room data model

All user academic data is scoped to a semester so archiving is a state flag, not a copy.

| Entity | Key fields |
|---|---|
| `ProfileEntity` (single row) | `nama`, `npm`, `prodi`, `updatedAt` — `semester` in profile UI is derived from active `SemesterEntity.number`, not duplicated |
| `SemesterEntity` | `id`, `academicYear` (`"2026/2027"`), `term` (`GANJIL`/`GENAP`), `number: Int`, `isActive: Boolean`, `createdAt`, `archivedAt: Long?`; unique `(academicYear, term)`; at most one active |
| `CourseEntity` | `id`, `semesterId`, `identityKey`, `kode`, `nama`, `sks: Int?`, `kelas`, `ruang`, `dosen`, `ilmuCourseId: Long?`, `ilmuCourseName: String?`, `createdAt`, `updatedAt`; unique `(semesterId, identityKey)` |
| `ScheduleSlotEntity` | `id`, `courseId`, `dayOfWeek` (1=Senin..7=Minggu), `startMinutes`, `endMinutes`, `room`, `note`; multiple slots per course |
| `DeadlineEntity` | `id`, `semesterId`, `courseId: Long?`, `ilmuCourseName: String?`, `source` (`ilmu2`), `externalId` (Moodle event id), `title`, `dueAt: Long`, `component` (`mod_assign`/`mod_quiz`), `eventType` (`due`/`close`), `url`, `isDone: Boolean`, `syncedAt`; unique `(semesterId, source, externalId)` |
| `AnnouncementEntity` | `id` (PK), `type`, `title`, `body`, `publishedAt`, `expiresAt: Long?`, `actionUrl: String?`, `actionType`, `actionAcademicYear`, `actionTerm`, `actionSemester`, `promptState` (`NONE`/`PENDING`/`DISMISSED`/`ACTED`), `notified: Boolean` |
| `RoadmapProdiEntity` | `prodiId` (PK), `prodiName`, `fetchedAt` |
| `RoadmapMilestoneEntity` | `id`, `prodiId`, `type` (`PKL`/`KKN`/`Magang`), `semesterRange`, `summary`, `sortOrder` |
| `AppMetaEntity` | `key` (PK), `value` — e.g. `last_seen_announcement_id`, `last_update_check_at`, `last_ilmu2_sync_at` |

Rules:
- Active semester queries are filtered by `SemesterEntity.isActive = true`; archives are read-only views filtered by `semesterId`.
- `identityKey` = normalized `kode|kelas` when `kode` exists, else normalized `nama`; re-import upserts by this key (see 6.3).
- Deleting courses/slots/deadlines is allowed manually; archiving never deletes.
- Unmatched Moodle deadlines store `ilmuCourseName` directly; do **not** create placeholder `CourseEntity` rows.
- Timestamps are epoch milliseconds; schedule times are minutes-of-day (`0..1439`) and displayed `HH:mm` in local time; day names Indonesian.
- `DeadlineEntity.isDone` is a local toggle (user marks done) so overdue alerts don't nag for completed work; sync preserves it.

### 5.3 Settings and secure storage (DataStore Proto)

Proto settings stored via Jetpack DataStore:

- `themeMode`: `DARK` (default) / `LIGHT` / `SYSTEM`
- `dynamicColor`: Boolean (default true on API 31+)
- `classReminderOffsetMinutes`: Int (default 15; range 5–60)
- `deadlineReminderEnabled`, `notificationsEnabled` flags
- `consentNeverShowAgain`: Boolean
- `siamikAutofillEnabled`: Boolean
- `lastAnnouncementCheckAt`, `lastUpdateCheckAt` (if not in AppMeta)
- Encrypted credential blobs: `siamikNpmCipher: String?`, `siamikPasswordCipher: String?` (Base64 of Tink AEAD ciphertext; keyset in Android Keystore via Tink `AndroidKeysetManager`)

Credentials are only written when the user explicitly enables "Ingat NPM & Password" and confirms the consent dialog. Exclude the secure DataStore file from Android auto-backup (`dataExtractionRules`/`fullBackupContent`), since Keystore keys are not restorable on another device.

## 6. Feature Flows

### 6.1 App shell, theme, offline behavior

- `MainActivity` hosts Compose; bottom navigation with 4 tabs: **Beranda**, **Jadwal**, **Portal**, **Akademik**.
- All content reads Room/DataStore synchronously as flows; no blocking startup network call. Remote refresh runs asynchronously (WorkManager or pull-to-refresh).
- Connectivity callback drives a subtle top banner `"Mode Offline — menampilkan data tersimpan"` only while offline; local features stay usable.
- Theme: Material 3, dark default. Settings -> Tema: Gelap (default), Terang, Sistem; toggle "Warna dinamis" (Android 12+). Use edge-to-edge with proper insets.
- Copy: 100% Indonesian, including empty states, errors, dialogs, notifications, widget, content descriptions.
- Design skills installed locally (`agents/skills/`): use `impeccable`, `apple-design`, `frontend-design`, `android-design-guidelines`, `material-3`, `mobile-app-ui-design` while implementing UI; avoid generic template slop.

### 6.2 Profile

- Fields: `nama`, `NPM`, `prodi`, `semester` (editable in Akademik -> Profil).
- First launch does not block: show empty-state prompts to complete profile and import KRS.
- Auto-fill: when SIAMIK is logged in, button **"Ambil dari SIAMIK"** reads `main2.asp` via bridge (`Nama`, `NPM`, `Program Studi`) and fills the form; user confirms. Do not store address/phone/parent data.
- Semester: the active `SemesterEntity.number` is the single source of truth; the profile screen displays it and editing the field edits the active semester's `number` (1..14). No duplicate field on the profile.
- KRS header (`Nama`, `NPM`, `Semester=...`) may fill empty profile/semester fields only after the user confirms in the import screen; never overwrite silently.

### 6.3 KRS import, weekly schedule, manual editing

**Entry points:** Jadwal empty state / Akademik "Impor KRS" / Portal SIAMIK "Tarik KRS dari SIAMIK".

**Offline upload:**
1. Pick PDF or image (Android Photo Picker / document picker). Accept gallery screenshots/images and PDF files.
2. PDF: render pages via `PdfRenderer` to bitmaps (support multi-page, cap ~5 pages; show Indonesian error if more); images: decode + downscale as needed.
3. Run bundled ML Kit Text Recognition (Latin) on each bitmap; concatenate text.
4. Heuristic parser targets the SIAMIK "Cetak KRS" layout: header `NPM = ...`, `Semester=...`, `Nama = ...`; table rows with `No`, course code (e.g. `SI231110`), uppercase course name, SKS, class, room, timestamp. It must tolerate OCR noise and line wraps; unparsed lines are ignored.
5. Output is always sent to the **mandatory editable confirmation screen**; nothing is saved before the user confirms.

**SIAMIK pull:**
- On `cetakKRS.asp` (or by fetching that URL same-origin from the SIAMIK WebView when logged in), parse the KRS table with `DOMParser`: rows -> `{no, kode, nama, sks, kelas, ruang, tanggal}`; ignore header/footer; return JSON to native via bridge. Same confirmation screen follows.
- If not logged in/redirected to login, show `"Silakan login ke SIAMIK terlebih dahulu."`

**Confirmation/edit screen (mandatory):**
- Editable list of courses: `kode`, `nama`, `sks`, `kelas`, `ruang`, `dosen`, `hari`, `jam mulai`, `jam selesai`; add/remove row; inline validation.
- Day/time/lecturer may be empty after parsing because SIAMIK KRS lacks them; show hints and let the user fill or edit later.
- On save: upsert courses into active semester by `identityKey`; create schedule slots for rows with day + start + end; rows without schedule remain courses with "Jadwal belum diatur".
- **Re-import reconciliation:** existing courses keep their schedule slots; `dosen` is preserved when already non-blank; KRS-owned fields (`nama`, `sks`, `kelas`, `ruang`) update from the confirmed row; courses absent from the import are left untouched (manual delete); deadlines are untouched. Show `"X baru, Y diperbarui"` in the confirmation screen before saving.
- After save, offer Ilmu2 pairing (if Ilmu2 courses were synced): suggest matches, user confirms; pull lecturer from matched Ilmu2 course title into `dosen` only when `dosen` is blank (editable afterward).

**Jadwal (weekly schedule):**
- Weekly view/list by day (Senin–Minggu), showing time, course name, room, lecturer; today highlighted.
- Manual add/edit/delete of courses and schedule slots at any time: day selector, `HH:mm` start/end (Material 3 time picker), room, note; validate `start < end`.
- `"Tandai selesai"` belongs to deadlines, not schedule.
- Archive selector/entry to view archived semester schedule read-only.

**Lecturer heuristic from Ilmu2 title:**
- Split title on ` - `; strip leading term prefix (`TA ...`/`Semester ...`) and trailing `Kelas ...`; prefer a segment containing honorifics (`Bu`, `Pak`, `Ibu`, `Bapak`, `Dr`, `Prof`) or `&`; handle `MKU` segment by taking the following lecturer segment. If no confident match, leave blank. User can always edit.

### 6.4 Portal WebView, Ilmu2 sync, and Spike 0

**Portal screen:** segmented tabs `Ilmu2` | `SIAMIK`; WebView with a slim toolbar (refresh, sync, credentials/settings overflow). External links open in Custom Tabs/browser. WebView settings: JS + DOM storage + cookies enabled; mixed content never; no file access unless needed for file chooser; safe browsing. `WebViewClient` + `WebChromeClient` (file chooser for assignments, no unsafe JS dialogs).

**Origin guard (non-negotiable):**
- Inject CSS/JS only when URL is `https` and host exactly `ilmu2.upnjatim.ac.id` (Ilmu2 scripts) or `siamik.upnjatim.ac.id` (SIAMIK scripts).
- SIAMIK credential autofill only on exact path `/html/siamik/login2023.asp`; never on redirects, SSO pages, or other hosts.
- Credentials serialized with JSON escaping before `evaluateJavascript`; JS sets `.value`, dispatches `input` and `change` events, uses a per-page-load nonce so re-renders never overwrite user edits; no auto-submit; focus `#cap`.
- Native bridge accepts only allowlisted read-only payload types and verifies current WebView host is allowlisted before processing. No file/system APIs exposed.

**Consent dialog:**
- Before first opening a portal login or enabling remember credentials, show an Indonesian notice: local-only encrypted storage, nothing sent to developer servers, device-access risk.
- Checkbox `"Jangan tampilkan lagi"` persisted in DataStore; dialog appears again only if not suppressed.
- Remember toggle in Portal overflow: `"Ingat NPM & Password"`.

**Ilmu2 portal injection:**
- CSS: compact header/clutter, larger tap targets, clean dark/light theme aligned to app theme; id-scoped style so it can be updated; do not break Moodle JS.
- Read-only JS extraction:
  - **Courses:** fetch `/my/courses.php` same-origin (or read current page if already there), parse links to `/course/view.php?id=<id>` and course names; dedupe by id. Map to local `CourseEntity` via pairing or `ilmuCourseId`; update `ilmuCourseName` and lecturer heuristic.
  - **Deadlines:** fetch `/calendar/view.php?view=month&time=<epochSec>` for current month and next month (optionally +2 months); collect unique `[data-event-id]`; for each call `POST /lib/ajax/service.php?sesskey=<M.cfg.sesskey>&info=core_calendar_get_calendar_event_by_id` with body `[{"index":0,"methodname":"core_calendar_get_calendar_event_by_id","args":{"eventid":"<id>"}}]`; filter `component == "mod_assign" && eventtype == "due"` and `component == "mod_quiz" && eventtype == "close"`; return `{eventId, title, timestart, url, courseId, courseName}`. Verified live on 2026-12-30.
  - The sync button (Beranda or Portal Ilmu2 toolbar) triggers extraction and upserts into active semester; show last sync time; errors in Indonesian (not logged in/timeout).
  - Course upsert matches by `ilmuCourseId`; updates `ilmuCourseName`; fills `dosen` only when blank (never overwrites a user-edited lecturer).
  - Deadline upsert matches by `(semesterId, source, externalId)`; updates `title`, `dueAt`, `url`, `component`, `eventType`, `ilmuCourseName`, and `courseId` when matched; preserves `isDone`. Deadlines are mapped to local courses by `ilmuCourseId` when available; otherwise shown with `ilmuCourseName` and nullable `courseId`. No placeholder courses are created.
- CSRF/sesskey stays inside page context; native code never stores Moodle cookies. WebView cookie jar persists session per app; logout on site works normally.

**Spike 0 decision tree (must run before polishing portal CSS):**
1. Minimal WebView test against Ilmu2 login on real Android device/emulator: tap Google SSO; record URL/status/console.
2. If Google blocks (`403: disallowed_useragent` or "browser may not be secure"):
   - Test **CAS SSO** in WebView: allow navigation to `sso.upnjatim.ac.id`; user types credentials; no autofill/injection there. If CAS lands authenticated in Ilmu2 WebView, use CAS as fallback.
   - Else test a Chrome-like WebView UA override (no `; wv`). Document risk; only keep if Google login succeeds.
   - Else fall back to **Chrome Custom Tabs** for Ilmu2 login/browsing. Document that Custom Tabs cookies are isolated from WebView `CookieManager`, so authenticated WebView + DOM deadline sync is impossible in this branch; the app must show this limitation honestly and disable Ilmu2 DOM sync rather than fake it.
3. Record exact behavior + selected path in `docs/` before proceeding with portal CSS polish.

**SIAMIK portal:**
- Login page autofill as above; CSS injection for mobile (KRS table 503px at 390px viewport) and theme; hide legacy clutter.
- Bridge extraction scripts: KRS table (`cetakKRS.asp`), profile (`main2.asp`), optionally no other pages in V1.
- SIAMIK session cookie stays in WebView cookie jar; no native credential/cookie storage beyond user-opted encrypted NPM/password.

### 6.5 Semesters, archive, rollover

- On first run / first import, create default active semester (default derived from current date: Aug–Jan = Ganjil, Feb–Jul = Genap; user can edit academic year/term/number). Unique `(academicYear, term)`.
- **Akademik -> Semester:**
  - Active semester card with `Tahun Akademik`, `Ganjil/Genap`, `Semester ke-N`, archive button.
  - **"Mulai Semester Baru"** manual button opens wizard.
  - **"Arsip Semester"** lists archived semesters; opening one shows read-only courses, schedule, deadlines (no notifications/widget).
- **Wizard flow:**
  1. Confirm target semester (`academic_year`, `term`, `semester` number); defaults: Ganjil -> Genap same TA, Genap -> next TA Ganjil, number+1; editable. Prefill from announcement action when present.
  2. Confirm archive of current active semester; mark `isActive=false`, `archivedAt=now`.
  3. Create/activate target semester; preserve profile and settings; update `Profile.semesterNumber`; active schedule/deadlines start empty (no data copied).
  4. Post-wizard checklist: `"Impor/Tarik KRS"` and `"Sinkronkan Ilmu2"`; unmatched courses manual.
  - If target semester already exists active: no-op. If exists archived: reactivate it as active (only one active).
- **Announcement-triggered rollover:** see 6.6. On app open, if a cached, non-expired announcement has `action.type == "start_new_semester"`, target differs from active semester, and `promptState == PENDING`, show popup: title/body + buttons **"Mulai Semester Baru"** (opens prefilled wizard) and **"Nanti"** (set `DISMISSED`, keep a banner in Beranda linking to wizard). After wizard completes for that target, set `ACTED`. If target already equals active, set `ACTED` silently. Never auto-reset.
- **Soft detection hint:** if Ilmu2 sync returns zero enrolled courses while active semester still has courses, show a dismissible banner `"Course Ilmu2 tidak ditemukan — mulai semester baru?"` linking to the wizard; does not mutate data.
- Notifications/widget/reminders only read active semester. Archives are read-only.

### 6.6 Remote JSON: updates, announcements, roadmap

- `RemoteConfig` base URL `https://raw.githubusercontent.com/Alfar0nt/Eelmoo/main/data`; static JSON files live under repo `data/` (`data/updates.json`, `data/announcements.json`, `data/academic_roadmap.json`). Fix existing sample files to plain URLs (no Markdown links) and move them to `data/`.
- Poll daily via WorkManager and on manual pull-to-refresh (Beranda) / Portal. HTTPS only; parse with `ignoreUnknownKeys = true`; invalid payloads ignored with last-good cache retained.
- **updates.json** (existing contract): `latest_version_code`, `latest_version_name`, `min_supported_version_code`, `apk_url`, `changelog_id`. Compare with `BuildConfig.VERSION_CODE`: if `min_supported_version_code > current`, show blocking Indonesian update dialog; else if `latest_version_code > current`, show dismissible update dialog; open `apk_url` externally.
- **announcements.json** (extended contract; keeps the existing top-level wrapper):
```json
{
  "announcements": [
    {
      "id": "ann-2027-02-01-rollover",
      "type": "info",
      "title": "Semester Genap TA 2026/2027 Telah Dimulai",
      "body": "Silakan mulai semester baru dan sinkronkan kembali KRS serta Ilmu2.",
      "published_at": "2027-02-01T08:00:00+07:00",
      "expires_at": null,
      "action_url": null,
      "action": {
        "type": "start_new_semester",
        "academic_year": "2026/2027",
        "term": "Genap",
        "semester": 4
      }
    }
  ]
}
```
  - `action` is optional. Allowlist only `type == "start_new_semester"`; unknown actions ignored. Validate `academic_year`/`term`/`semester` shape; never execute `action_url` automatically (only open on user tap, external browser).
  - Store announcements in Room; if `id` not previously seen and not expired, send a local notification (channel `pengumuman`). `last_seen_announcement_id` tracking stays in `AppMetaEntity`/entity `notified` flags.
  - Prompt state as in 6.5. Display active announcements on Beranda (`Pengumuman` section) and detail sheet; expired hidden.
- **academic_roadmap.json** (existing contract): `prodi_list[].prodi_id`, `prodi_name`, `milestones[] {type, semester_range, summary}`. Store in Room; match profile `prodi` normalized (case-insensitive, trim, slug/alias `Sistem Informasi` -> `sistem-informasi`); current sample only has `informatika`, so add a `sistem-informasi` entry for the user's prodi. If no match, show `"Roadmap untuk prodi ini belum tersedia"` + manual refresh.
- No backend; no auth for JSON.

### 6.7 Notifications and WorkManager

- Channels (API 26+): `kelas` ("Pengingat Kelas"), `tenggat` ("Tenggat Tugas"), `pengumuman` ("Pengumuman & Pembaruan").
- Class reminder: default 15 minutes before each schedule slot, configurable 5–60; content Indonesian: course name, time, room (if any), lecturer (if any). Only active semester, not archived.
- Deadline reminder: for active, not-done deadlines: reminder at `max(now + 1 min, dueAt - 24h)` when scheduled; overdue alert at/after `dueAt` if not done. User can toggle `"Tandai selesai"` to cancel pending reminders (unique work names per deadline).
- Scheduling strategy (WorkManager only):
  - Unique one-time works for class occurrences (next occurrence / rolling window of next 7 days) and deadlines; when a worker runs, reschedule the next occurrence. Re-enqueue on app start, boot (WorkManager persists), schedule/data changes, and semester activation.
  - Periodic work: daily remote JSON poll (`24h`, flex) and periodic reminder rebuild/sync safety check (e.g. every 12–24h) to re-enqueue rolling reminders.
  - No exact alarms/AlarmManager in V1.
- Permission: request `POST_NOTIFICATIONS` on API 33+ when user enables reminders or first schedules; if denied, show settings banner + link to app notification settings, never crash.
- All notification intents open `MainActivity` with destination extra (Beranda/Jadwal/Portal).
- WorkManager constraints: none needed for local reminders (offline works); remote poll requires network.

### 6.8 Home-screen widget

- Jetpack Glance, compact + medium layouts:
  - Next class today: course name, time, room; empty state `"Tidak ada kelas lagi hari ini"`.
  - Nearest deadline (active, not done): title, relative/due date; overdue state `"Terlambat"`; empty state `"Tidak ada tenggat terdekat"`.
- Data from Room active semester only; update on repository mutations (`WidgetUpdater.updateAll`) and periodic work; tapping opens app (Beranda/Jadwal).
- Follows dark/light system (GlanceTheme/M3 colors); 100% Indonesian; no network required.

## 7. UI/UX Direction

- **Mood:** calm, trustworthy academic companion; information-dense but readable; dark-first. Not a generic template dashboard.
- **Material 3 + Material You:** dynamic color where available, tonal surfaces, rounded shapes, spring motion; edge-to-edge; accessible contrast.
- **Hierarchy:** Beranda leads with next class and nearest deadline; Jadwal leads with today/week; Portal leads with the chosen web app; Akademik leads with profile + roadmap + semester.
- **Indonesian copy:** exact strings such as `"Mode Offline — menampilkan data tersimpan"`, `"Mulai Semester Baru"`, `"Tandai selesai"`, `"Jangan tampilkan lagi"`, `"Tarik KRS dari SIAMIK"`, `"Impor KRS"`, `"Sinkronkan Ilmu2"`.
- **Accessibility:** ≥48dp touch targets, content descriptions, no color-only status, dynamic font scale.
- **Design skills to apply:** `agents/skills/impeccable/SKILL.md`, `apple-design`, `frontend-design`, `android-design-guidelines`, `material-3`, `mobile-app-ui-design` (read before UI implementation). No custom brand assets required; use Material icons/typography.
- **Edge states specified:** offline banner, empty states (no schedule/no deadline/no announcements/no roadmap), sync errors, parse failure (stay on edit screen), permission denied, expired announcements, archived read-only.

## 8. Security and Privacy

- Strict origin guard for CSS/JS injection and SIAMIK autofill (exact host + exact login path).
- Tink AEAD with Android Keystore for SIAMIK NPM/password; encrypted blobs only in Proto DataStore; exclude from backup.
- Consent dialog before portal login/remember; `"Jangan tampilkan lagi"` persisted; no biometric prompt.
- No CAPTCHA automation; no auto-submit; human types CAPTCHA.
- WebView: HTTPS only for campus content; mixed content blocked; no file access unless file chooser; no `addJavascriptInterface` for credentials; bridge validates host + payload allowlist.
- Remote JSON: HTTPS only; validate fields; action allowlist; never execute arbitrary URLs/commands; `action_url`/`apk_url` only opened via external browser on explicit tap.
- No credentials/cookies in logs, crash reports, analytics, or exported backups.
- SIAMIK credentials stored only if user opts in; otherwise autofill uses session only/manual typing.

## 9. Testing and Verification (DoD baseline)

Per `ORCHESTRATION.md`, each task must state its own DoD; baseline checks:

- **Build/static:** `./gradlew assembleDebug testDebugUnitTest lint` passes; no new warnings that break build.
- **Unit tests (JVM):** KRS text parser heuristics (SIAMIK layout, OCR noise, wrapped rows), lecturer extraction from Ilmu2 titles, course matching suggestions, uniqueness/mapping, semester rollover transitions/archive filtering, deadline reminder time calculations, JSON contract parsing (`updates`, `announcements` action validation, roadmap), profile field mapping, Tink encryption round-trip (Robolectric if needed).
- **Room/DataStore tests:** DAO queries, active vs archived filtering, unique indexes, upsert preserving `Deadline.isDone`.
- **Web injection verification (Planner, Playwright MCP):** run CSS/JS extraction/autofill scripts in an isolated browser against live Ilmu2/SIAMIK pages. The authenticated session is established fresh by the user logging in to an isolated Brave window when requested (as done during recon); tests then attach via CDP and use dummy credentials for autofill checks. Assert DOM extraction JSON shape, no console errors, autofill sets values + dispatches events, nonce prevents overwrite, focus moves to `#cap`, no auto-submit. Use `brave-devtools` MCP for console/network audits where useful. Never commit real credentials/session data. If no live session is available, fall back to saved HTML fixtures and mark live checks pending.
- **Android UI:** Compose/Robolectric tests where practical; install APK on the connected Xiaomi `fleur` and use `android layout`/`screen capture` (android-cli skill) to verify flows and screens; Spike 0 must run on this real device.
- **Android device:** use the connected Xiaomi `fleur` via Windows `adb.exe` (see §3); `scrcpy.exe` mirrors the phone for the user (e.g. typing SIAMIK CAPTCHA); use `agent-device` (callstack/agent-device) for accessibility snapshots, taps, and flow replay. Never rely on `/dev/kvm`.
- **Spike 0 evidence:** documented URL/status/console outcome and chosen login path in repo docs.
- **Manual/DO smoke:** generate signed/debug APK; check widget, notifications, import flow, semester wizard, announcement action with local sample JSON.
- **No F-Droid checks** (distribution is GitHub Releases only).

## 10. What Is Left to the Builder

- Create the Android Gradle project (single `app` module), Compose/Material 3 theme, navigation, and `AppContainer` DI.
- Install user-space JDK + Android SDK in WSL (no sudo; `/dev/kvm` unavailable); use the already-connected Xiaomi `fleur` for Spike 0/UI tests.
- Implement all Room entities/DAOs, DataStore Proto + Tink credentials, repositories, remote clients/serialization, WorkManager workers/schedulers, Glance widget.
- Implement KRS parser + confirmation/edit + weekly schedule editing + pairing/lecturer extraction.
- Implement portal WebView screens, origin guard, injection assets, bridge, consent dialog, SIAMIK autofill, Ilmu2 sync, SIAMIK KRS/profile extraction, fallback behaviour from Spike 0.
- Implement semester rollover wizard, archive screens, announcement action popup, profile auto-fill, roadmap UI, update dialog.
- Build Indonesian strings resources (`strings.xml`/compose resources) for every user-visible string; no hardcoded English.
- Write tests and verification artifacts; use design skills for UI craft.
- Decide minor implementation details (exact dependency versions, colors/typography tokens, animation durations) without changing this design.

## 11. Open Data Needed from User/Admin

1. **Roadmap content for Sistem Informasi** (PKL/KKN/Magang requirements/semester ranges) for `academic_roadmap.json`; placeholder structure can be used until provided. (Use existing `informatika` sample for now; add `sistem-informasi` with honest placeholder text.)
2. **Sample KRS PDF/image** (if available) for parser fixtures; parser targets the SIAMIK `cetakKRS.asp` layout regardless, with manual-edit fallback.
3. **User login** to a fresh isolated Brave window when a live Playwright verification session is needed (never store credentials in repo).

Resolved on 2026-12-30: GitHub repo (`Alfar0nt/Eelmoo`), Android test device (Xiaomi `fleur` via Windows ADB + scrcpy), initial local commit permission (granted; no push).

## 12. Post-V1 Manual Review Feedback (2026-12-31)

User reviewed the installed V1 build manually. These items are **planned for the next implementation pass**; no code changes were made during the review-only pass.

1. **Design tokens were not applied consistently.** The direction B tokens exist in `ui/theme/`, but several screens still use generic Material defaults, ad-hoc spacing, and inconsistent card/elevation treatment. Next pass: audit every screen against `design/eelmoo-ui-b/tokens.md` and the exported B references (dark default + Terang), then refactor theme usage, typography, surfaces, spacing, radius, buttons, and top bars. No new visual direction; enforce the approved B system.
2. **SIAMIK portal should open at the login page by default.** When no SIAMIK session exists, opening the SIAMIK tab must load `https://siamik.upnjatim.ac.id/html/siamik/login2023.asp` directly (no sidebar hamburger → Login detour). After login, continue to `main2.asp`. Also fix the observed black page on the login page (verify theme CSS/WebView rendering live with Playwright/Brave). Keep explicit navigation to `main2.asp` when a valid session already exists. Do not auto-submit CAPTCHA.
3. **KRS import flow priority should be SIAMIK sync first.** Make `"Ambil dari SIAMIK"` / `"Tarik KRS dari SIAMIK"` the primary CTA in the KRS import/Jadwal flow: open SIAMIK (login if needed), extract `cetakKRS.asp`, show the mandatory editable confirmation. PDF/image upload becomes secondary; manual edit remains the last-resort fallback. All paths still require confirmation before saving to Room.
4. **Profile entry point: round avatar in the top-right of all four main tabs.** Replace the large profile card on Akademik with a circular avatar (photo if available, otherwise initials) in the top-right of Beranda, Jadwal, Portal, and Akademik. Tapping opens the Profile screen. Profile fields remain `nama`, `NPM`, `prodi`, `semester` and are editable manually.
5. **GitHub remote confirmed:** `https://github.com/Alfar0nt/Eelmoo.git`; static JSON base URL is `https://raw.githubusercontent.com/Alfar0nt/Eelmoo/main/data`.
6. **In-app help/guide (deferred):** after Phase 2 is complete, add a `?`/Bantuan entry point with a concise Indonesian guide to the app's features and flows. Planning placeholder only; placement and single-help-center vs contextual-help choice to be confirmed later. No code changes now.

**Phase 2 confirmed details (2026-12-31):** profile avatar uses initials only (no photo picker); SIAMIK session detection uses the SIAMIK cookie (no cookie → login page, existing session → `main2.asp`); the KRS SIAMIK CTA switches to the Portal SIAMIK tab first, then returns to editable confirmation. Worker 1 and Worker 2 may work in parallel on file-disjoint Task 12 screen sets, with Planner reviewing and merging.

**Phase 2 implementation status (2026-12-31):** Tasks 12–16 implemented and merged locally. Integrated `:app:testDebugUnitTest :app:assembleDebug :app:lintDebug` passed (118 tests, 0 failures/errors, lint 0 errors); device smoke verified design tokens dark/Terang, SIAMIK login-first page rendering, KRS priority order, and avatar navigation on all four tabs. Remaining verification: live authenticated Ilmu2/SIAMIK extraction and Moodle multi-tab prompt, and remote GitHub JSON fixtures. Task 17 help/guide remains deferred. No push pending manual review.

### CAPTCHA note (recorded, not changed)

The SIAMIK CAPTCHA is currently ordinary text in the HTML response and refreshes with the page. User asked whether it could be read and autofilled automatically. **Decision: do not implement.** This would be CAPTCHA automation/bypass and conflicts with the existing locked rule: autofill only NPM + password, keep auto-submit OFF, and focus the CAPTCHA field for manual input. No code or rule change was made; the existing security rule remains in force unless explicitly overridden as a separate decision.

## 13. Post-Phase-2 Feedback and SIAMIK Sync (2026-12-31)

User confirmed the following Phase 4 decisions; no code was changed during this planning pass.

- **Global feedback:** use one root snackbar host for routine success/info/error feedback (success/info auto-dismiss ~3s; critical errors remain longer/inline). Cover profile save, KRS save/import, schedule save/delete, semester rollover, credentials, consent, announcements/updates, portal sync, and settings. Avoid toast spam for trivial toggles.
- **SIAMIK core sync:** one primary `Sinkronkan SIAMIK` action in the Portal SIAMIK tab, with shortcuts from Profile and KRS Import. It fetches profile, KRS, presensi, and transkrip from authenticated SIAMIK pages; KHS/IPS/IPK are derived from transkrip because SIAMIK has no separate KHS menu page. Defer PKL, skripsi, lesan, UKT, registrasi, and MBKM to a later task.
- **Confirmation preserved:** synced KRS still opens the mandatory editable confirmation screen; synced profile still opens the draft confirmation dialog. Neither is silently saved.
- **Storage/display:** presensi and transkrip rows are stored in Room and displayed in a read-only `Riwayat Akademik` UI with KHS/transkrip/presensi sections and Akademik summary cards.
- **Ilmu2 empty state:** distinguish unauthenticated (`ILMU2_AUTH_REQUIRED`) from authenticated-but-empty (`ILMU2_EMPTY`) and synced. Portal must not offer `Mulai semester baru` when courses are empty; show login/reload actions instead. Manual rollover remains in Akademik only.
- **CAPTCHA rule unchanged:** no reading/autofilling/solving SIAMIK CAPTCHA; autofill NPM + password only, focus CAPTCHA, no auto-submit.

## 14. Phase 6 — Bugfixes, Onboarding, Figma Parity (2026-12-31)

User approved all-screen Neo-Brutalism parity against Figma file `7zyxvFMDCLMb0tXoaRz45O`; Jadwal uses exactly the 5 weekday chips `SEN SEL RAB KAM JUM` and Figma card layout; onboarding creator is **Dhiar Harianto** with repository link `https://github.com/Alfar0nt/Eelmoo`; Portal SIAMIK/Ilmu2 selector is compact-left. Implementation adds `accentText` semantic role (Neo light `#0D0D0D`, dark `#D9E88A`), migrates all screens off legacy direct `EelmooType`/`EelmooSpacing`/`EelmooRadius`, adds profile comparator normalization + draft clear on save, once-only onboarding (`onboarding_seen`), coordinated nav/bottom-bar motion via `MotionTokens`, and schedule day filtering/cards with SKS. Remaining deferred: live authenticated WebView visual re-smoke and help/guide (Task 17). CAPTCHA automation remains not implemented.
