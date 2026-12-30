# Eelmoo Status

Planner writes task ordering and integration notes. Workers edit only their own block. Include exact commands, PASS/FAIL output summary, device serial, screenshots/log paths, and remaining risks.

## Worker 1

- [x] Task 1 — Toolchain, Gradle scaffold, app manifest, seed data
- [ ] Task 2 — Room schema, repositories, import/sync preservation rules
- [ ] Task 3 — Proto DataStore settings and Tink credential storage
- [ ] Task 4 — KRS parser/OCR, lecturer extractor, course matcher
- [ ] Task 5 — Notification channels, reminders, WorkManager, Glance widget
- [ ] Task 6 — Remote JSON contracts, sync, updates/announcements/roadmap, daily work

**Notes:** Task 1 complete on branch `worker/1-core` (no commit/push).

- Toolchain: JDK 21.0.13.1 at `/home/frank/.local/share/eelmoo-toolchain/jdk-21` (`/home/frank/.local/bin/java`); Android SDK `/home/frank/Android/Sdk` with platform 36, build-tools 36.0.0, platform-tools 37.0.3. `local.properties` is gitignored and points Gradle at the SDK.
- Build stack: Gradle 8.14.3, AGP 8.13.2, Kotlin 2.3.21, KSP 2.3.16, compile/target 36, min 26.
- Task 1 Ruling: the plan locks compileSdk/targetSdk 36, but current AndroidX (navigation 2.10.2, Compose BOM 2026.12.00, core 1.20.0, lifecycle 2.11.1) requires compileSdk 37 and AGP 9.1.0. Kept SDK 36 and pinned the newest SDK-36-compatible set: Compose BOM 2026.03.01, core 1.18.0, activity 1.13.0, lifecycle 2.10.0, navigation-compose 2.9.5, OkHttp/MockWebServer 4.12.0. Cost if wrong: later work cannot use APIs gated to compileSdk 37; changing SDK/AGP is a plan-level decision.
- RED: `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.AppInfoTest'` failed before the project existed (`does not contain a Gradle build`), log `/tmp/eelmoo-task1-red.log`.
- GREEN: `./gradlew :app:testDebugUnitTest :app:assembleDebug` → `BUILD SUCCESSFUL`; AppInfoTest `tests=2 failures=0 errors=0`; log `/tmp/eelmoo-task1-full.log`.
- Device: installed on `TOGQ9PRWPVGMDIL7` via Windows ADB, cold launch `Status: ok`, focused `id.eelmoo.app/.MainActivity`, UI dump text `Eelmoo`, crash buffer empty; screenshot `/tmp/eelmoo-task1.png`.
- JSON: `jq` validated `data/updates.json`, `data/announcements.json`, `data/academic_roadmap.json`; `apk_url` is plain HTTPS; `sistem-informasi` placeholder roadmap added.
- Risks for Task 2: Robolectric's 158 MB `nativeruntime-dist-compat` is cached under Gradle; first test run is slow. The `protobuf`/Room/KSP plugins are configured but currently no sources. `backup_rules.xml`/`data_extraction_rules.xml` keyset paths are provisional until Task 3 picks the Tink keyset filename.

## Worker 2

- [x] Task 0 — FigCraft UI prototype (design gate, no wiring)
- [ ] Task 7 — Design system, theme, navigation shell, Beranda, settings, offline banner
- [ ] Task 8 — Spike 0: Ilmu2 Google SSO on real WebView
- [ ] Task 9 — Jadwal, weekly schedule editing, KRS import confirmation, pairing UI
- [ ] Task 10 — Portal WebView, origin guard, bridge, injection, autofill, extraction
- [ ] Task 11 — Akademik: profile, semester wizard/archive, announcements, updates, roadmap

**Notes:** Task 0 complete; user rejected the first prototype and selected direction **B — Malam** with a complete light mode. Final reference: `design/eelmoo-ui-b/eelmoo-ui-b.figcraft` (pages `B — Malam` + `B — Terang`, 9 frames each, 390×844), `design/eelmoo-ui-b/screens/*.png` (18 exports), `design/eelmoo-ui-b/tokens.md`, `design/eelmoo-ui-b/README.md`. Screens: Beranda, Jadwal, Portal, Akademik, Profil, Impor KRS, Semester Wizard, Pengumuman popup, Pengaturan & Izin. Uses Android system font Roboto, dark true-black + amber accent, light system-gray + darker amber accent, grouped surfaces, sentence-case section labels, no UI wiring. Earlier `design/eelmoo-ui-prototype/` and `design/eelmoo-ui-options/` remain historical only. No Compose/code files changed. Remaining risk: visual reference only; motion/translucency notes in tokens are implementation guidance, not wired.

**Task 8 — Spike 0 (in progress, blocked on device network):** Added debug-only `app/src/debug/java/id/eelmoo/app/Spike0Activity.kt` and `app/src/debug/AndroidManifest.xml`; `./gradlew :app:assembleDebug` succeeded; installed debug APK on `TOGQ9PRWPVGMDIL7` (`Success`); launched `id.eelmoo.app/.Spike0Activity`. Note: plan specified `exported=false`, but `adb shell am start` as uid 2000 fails with `SecurityException: ... not exported`; debug manifest uses `exported=true` (debug-only, no release impact) and launch succeeds. Device has no active network (`wlan0` DOWN / `Active default network: none`; ping `1.1.1.1`: `Network is unreachable`; Wi-Fi enabled but not connected). Logcat `EelmooSpike0` evidence captured:
```
12-30 18:18:07.660 30549 30549 I EelmooSpike0: spike-start url=https://ilmu2.upnjatim.ac.id/login/index.php
12-30 18:18:07.947 30549 30549 I EelmooSpike0: page-start url=https://ilmu2.upnjatim.ac.id/login/index.php
12-30 18:18:07.949 30549 30549 W EelmooSpike0: page-error error=-2 net::ERR_INTERNET_DISCONNECTED url=https://ilmu2.upnjatim.ac.id/login/index.php
12-30 18:18:07.956 30549 30549 I EelmooSpike0: page-finish url=https://ilmu2.upnjatim.ac.id/login/index.php title=Webpage not available
```
HTTP status: not observed (document load failed before HTTP; no `onReceivedHttpError`). No credentials/cookies logged. Google SSO / CAS / UA / Custom Tabs experiments not started; path selection pending network + manual login via scrcpy. Status remains `[ ]`; do not polish portal CSS.

**Task 8 — after Wi-Fi + manual login (18:57–18:58):** Relaunched `id.eelmoo.app/.Spike0Activity` on `TOGQ9PRWPVGMDIL7` with active network (`Active default network: 104`). Ilmu2 login page loaded: `page-finish url=https://ilmu2.upnjatim.ac.id/login/index.php title=Log in to the site | Ilmu 2`; console: `Starting Moodle session timeout warning.` User performed manual login via scrcpy in the default Android WebView UA. Authenticated landing evidence:
```
12-30 18:58:36.906 3030 3030 I EelmooSpike0: page-start url=https://ilmu2.upnjatim.ac.id/my/courses.php
12-30 18:58:37.818 3030 3030 I EelmooSpike0: page-finish url=https://ilmu2.upnjatim.ac.id/my/courses.php title=My courses | Ilmu 2
12-30 18:58:37.912 3030 3030 I EelmooSpike0: console[LOG] Starting Moodle session timeout warning. (https://ilmu2.upnjatim.ac.id/lib/requirejs.php/1731466171/core/first.js:1016)
```
No page-error/HTTP-error events occurred during login; no credentials or cookies logged. Final authenticated URL/title confirm WebView session viability; selected path: **WebView with default Android UA (Experiment 1 path)**, so CAS fallback, Chrome-like UA override, and Custom Tabs fallback were not needed. Intermediate SSO redirect URLs were not retained in the small logcat buffer; evidence above is the retained authenticated landing. Status remains `[ ]` pending Planner confirmation; do not polish portal CSS.

## Planner

- [ ] Create worktrees and confirm worker blocks
- [ ] Review/merge Worker 1 tasks
- [ ] Review/merge Worker 2 tasks after gates
- [ ] Write `docs/spike-0-ilmu2-sso.md`
- [ ] Run live Playwright MCP checks against fresh isolated Brave session
- [ ] Final build/lint/device verification and README updates
- [ ] Do not push without explicit user instruction

**Notes:** Initial local commit `de57c985be`; GitHub remote `Alfar0nt/Eelmoo`; device `TOGQ9PRWPVGMDIL7` connected via Windows ADB.
