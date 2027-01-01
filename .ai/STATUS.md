# Eelmoo Status

Planner writes task ordering and integration notes. Workers edit only their own block. Include exact commands, PASS/FAIL output summary, device serial, screenshots/log paths, and remaining risks.

## Worker 1

- [x] Task 1 — Toolchain, Gradle scaffold, app manifest, seed data
- [x] Task 2 — Room schema, repositories, import/sync preservation rules
- [x] Task 3 — Proto DataStore settings and Tink credential storage
- [x] Task 4 — KRS parser/OCR, lecturer extractor, course matcher
- [x] Task 5 — Notification channels, reminders, WorkManager, Glance widget
- [x] Task 6 — Remote JSON contracts, sync, updates/announcements/roadmap, daily work

**Notes:** Task 1 complete on branch `worker/1-core` (no commit/push).

- Toolchain: JDK 21.0.13.1 at `/home/frank/.local/share/eelmoo-toolchain/jdk-21` (`/home/frank/.local/bin/java`); Android SDK `/home/frank/Android/Sdk` with platform 36, build-tools 36.0.0, platform-tools 37.0.3. `local.properties` is gitignored and points Gradle at the SDK.
- Build stack: Gradle 8.14.3, AGP 8.13.2, Kotlin 2.3.21, KSP 2.3.16, compile/target 36, min 26.
- Task 1 Ruling: the plan locks compileSdk/targetSdk 36, but current AndroidX (navigation 2.10.2, Compose BOM 2026.12.00, core 1.20.0, lifecycle 2.11.1) requires compileSdk 37 and AGP 9.1.0. Kept SDK 36 and pinned the newest SDK-36-compatible set: Compose BOM 2026.03.01, core 1.18.0, activity 1.13.0, lifecycle 2.10.0, navigation-compose 2.9.5, OkHttp/MockWebServer 4.12.0. Cost if wrong: later work cannot use APIs gated to compileSdk 37; changing SDK/AGP is a plan-level decision.
- RED: `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.AppInfoTest'` failed before the project existed (`does not contain a Gradle build`), log `/tmp/eelmoo-task1-red.log`.
- GREEN: `./gradlew :app:testDebugUnitTest :app:assembleDebug` → `BUILD SUCCESSFUL`; AppInfoTest `tests=2 failures=0 errors=0`; log `/tmp/eelmoo-task1-full.log`.
- Device: installed on `TOGQ9PRWPVGMDIL7` via Windows ADB, cold launch `Status: ok`, focused `id.eelmoo.app/.MainActivity`, UI dump text `Eelmoo`, crash buffer empty; screenshot `/tmp/eelmoo-task1.png`.
- JSON: `jq` validated `data/updates.json`, `data/announcements.json`, `data/academic_roadmap.json`; `apk_url` is plain HTTPS; `sistem-informasi` placeholder roadmap added.
- Risks for Task 2: Robolectric's 158 MB `nativeruntime-dist-compat` is cached under Gradle; first test run is slow. The `protobuf`/Room/KSP plugins are configured but currently no sources. `backup_rules.xml`/`data_extraction_rules.xml` keyset paths are provisional until Task 3 picks the Tink keyset filename.

**Task 2 complete** (no commit/push).

- RED: `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.data.*'` failed with unresolved Task 2 types; log `/tmp/eelmoo-task2-red.log`.
- GREEN: `./gradlew :app:testDebugUnitTest :app:assembleDebug` → `BUILD SUCCESSFUL`; log `/tmp/eelmoo-task2-full.log`.
- Scoped tests: 13 total, 0 failures, 0 errors — `SemesterRepositoryTest` 3, `CourseRepositoryImportTest` 4, `DeadlineRepositoryTest` 1, `Ilmu2SyncRepositoryTest` 5. Tests run with Robolectric SDK 34 in-memory Room.
- Room schema exported to `app/schemas/id.eelmoo.app.data.AppDatabase/1.json`; all 10 entities and unique indexes present.
- Repositories enforce active-semester writes; import preserves slots/lecturer and backfills one slot only when a course has none; Ilmu2 sync preserves `isDone`, avoids placeholder courses, resolves matched `courseId`, and fills blank lecturer only.
- `AppContainer` now exposes `database`, semester/course/deadline/profile/ilmu2/announcement/roadmap repositories, draft stores, and connectivity observer. `AppContainer.settingsRepository`, credentials, OCR, scheduler, widget updater, and remote sync remain for Tasks 3–6.
- Risk: first Robolectric run took ~5.5 minutes (android-all download); subsequent runs are ~40 s. Announcement/roadmap repository logic is implemented but its dedicated coverage belongs to Task 6.

**Task 3 complete** (no commit/push).

- RED: `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.core.security.*' --tests 'id.eelmoo.app.data.SettingsRepositoryTest'` failed with unresolved Task 3 types; log `/tmp/eelmoo-task3-red.log`.
- GREEN: same scoped command passed; `TinkCredentialCipherTest` 5 tests, `SettingsRepositoryTest` 5 tests, 0 failures/errors; log `/tmp/eelmoo-task3-green1.log`.
- Full: `./gradlew :app:testDebugUnitTest :app:assembleDebug` → `BUILD SUCCESSFUL`; log `/tmp/eelmoo-task3-full2.log`.
- Proto DataStore files: `settings.preferences_pb`, `secure_credentials.preferences_pb`; corruption handlers reset to defaults/empty. Settings defaults are DARK, dynamicColor true, offset 15, notifications true, autofill/consent false; offset is coerced to 5..60.
- Credentials: both NPM/password encrypted before Proto write; `read()` returns null and clears the store when either decrypt fails; tests assert plaintext never appears in the serialized file and tampered ciphertext returns null.
- Backup rules verified by inspection: both exclude `datastore/secure_credentials.preferences_pb` and `filesDir/keyset/eelmoo_keyset` from cloud backup and device transfer.
- Task 3 Ruling: `AndroidKeysetManager` 1.24 only exposes SharedPreferences (`withSharedPref`), not the required `filesDir/keyset/eelmoo_keyset`. Used `AndroidKeystore` master AEAD + Tink `BinaryKeysetReader/Writer` at the exact path. Same Keystore-backed AEAD; cost is manual keyset regeneration/rotation. If keyset/master is invalidated, the keyset is regenerated and `SecureCredentialStore.read()` clears unreadable credentials.
- Risk: Tink 1.24 marks the legacy proto keyset APIs deprecated (compile warnings only); future Tink upgrades may require migration. `AppContainer` exposes `settingsRepository` and `credentialStore` lazily.

**Task 4 complete** (Planner implemented after Worker 1 hit repeated API `max_tokens` 400 errors; no commit/push by worker).

- Added `KrsTextParser`, `LecturerExtractor`, `CourseMatcher`, `KrsOcrExtractor`/`AndroidKrsOcrExtractor`; fixtures `krs/siamik_sample.txt` and `krs/ocr_noisy_sample.txt`.
- Scoped: `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.data.krs.*' --tests 'id.eelmoo.app.data.matching.*'` → `BUILD SUCCESSFUL`; 13 tests, 0 failures/errors (log `/tmp/eelmoo-task4.log`).
- Full: `./gradlew :app:testDebugUnitTest :app:assembleDebug` → `BUILD SUCCESSFUL` (log `/tmp/eelmoo-task4-full.log`).
- Parser ignores SIAMIK timestamp for schedule, tolerates wrapped names/noisy OCR, returns empty rows for garbage. Lecturer extractor handles term/MKU/Kelas segments; matcher uses normalized title-token Jaccard ≥ 0.5. PDF renderer caps 5 pages; ML Kit Latin recognizer is closed after each call.
- Risk: Android OCR path is compile-verified only; device PDF/image callback still needs a real device smoke test.

**Task 5 complete** (Planner implemented; no commit/push).

- Added notification channels (`kelas`, `tenggat`, `pengumuman`), `ReminderPlanner`, `WorkManagerReminderScheduler`, `ReminderWorker`, `NotificationPublisher`, Glance `EelmooWidget` + receiver + metadata, `WidgetDataProvider`/`WidgetUpdater`, and periodic `WidgetRefreshWorker`.
- `EelmooApp.onCreate` creates channels and schedules periodic safety refresh; WorkManager calls are guarded so Robolectric repository tests without WorkManager init do not crash.
- Scoped: `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.core.notifications.*' --tests 'id.eelmoo.app.widget.*'` → `BUILD SUCCESSFUL` (log `/tmp/eelmoo-task5.log`).
- Full: `./gradlew :app:testDebugUnitTest :app:assembleDebug` → `BUILD SUCCESSFUL` (log `/tmp/eelmoo-task5-full.log`).
- Device `TOGQ9PRWPVGMDIL7`: APK installed; launched `id.eelmoo.app/.MainActivity`; `dumpsys notification` shows channels `kelas` (Pengingat Kelas, importance 4), `tenggat` (Tenggat Tugas, importance 4), `pengumuman` (Pengumuman & Pembaruan, importance 3); crash buffer empty. `dumpsys appwidget` shows `EelmooWidgetReceiver` provider registered. Widget placement on launcher still needs manual check (no automated launcher placement).

**Task 6 complete** (Planner implemented directly; no push).

- Added `RemoteConfig`, DTO/models, `RemoteJsonParser` (HTTPS-only updates, action allowlist, ISO timestamps), `RemoteDataClient` (OkHttp timeouts, HTTPS-only, no redirects, 256 KiB cap), `RemoteSyncRepository`, `UpdateRepository`, `RemoteRefreshWorker`, `PeriodicReminderWorker`, and `AppContainer`/`EelmooApp` wiring (24h network-constrained refresh, 12h reminder rebuild).
- Updated `AnnouncementRepositoryImpl`: blank/expired ignored, new rows return once for notification, valid action sets `PENDING`, existing flags/state preserved. `RoadmapProdiMatcher` normalizes `Sistem Informasi` to `sistem-informasi`.
- Scoped: `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.data.remote.*'` → `BUILD SUCCESSFUL` (log `/tmp/eelmoo-task6.log`).
- Full: `./gradlew :app:testDebugUnitTest :app:assembleDebug` → `BUILD SUCCESSFUL` (log `/tmp/eelmoo-task6-full.log`).
- Device `TOGQ9PRWPVGMDIL7`: APK installed and launched without crash; WorkManager SystemJobService jobs present in `dumpsys jobscheduler`. Phone has no active network (`Wifi is not connected`), so live remote fetch remains unverified; parser/client rejection tests pass offline.
- Risk: `RemoteDataClient.remoteFetch` is tested for rejecting HTTP; HTTPS success path not tested against a real/TLS MockWebServer. `roadmapCount` counts prodi entries.

**Task 12 design-token audit (read-only; no product edits).** Base: `main` merged at `4086eb1`.

**Inventory / findings**
- **P1 — no spacing/radius token source.** All screens hard-code `20dp` edge, `8/28dp` vertical content padding, `14dp` card gap, `18–20dp` card padding, `20dp` card radius, `14dp` button radius, `28dp` modal radius. Files: `ui/home/BerandaScreen.kt`, `ui/academic/AcademicScreen.kt`, `ui/krs/KrsImportScreen.kt`, `ui/schedule/ScheduleScreen.kt`, `ui/schedule/ScheduleEditorScreen.kt`, `ui/settings/SettingsScreen.kt`, `ui/semester/ArchiveScreen.kt`, `ui/semester/SemesterWizardScreen.kt`, `ui/roadmap/RoadmapScreen.kt`, `ui/portal/PortalScreen.kt`, `ui/profile/ProfileScreen.kt`, `ui/components/EelmooComponents.kt`. Task 12 requires eliminating these where a token exists.
- **P1 — generic Material surfaces/typography remain.** `AlertDialog` defaults in `AnnouncementDialog.kt`, `KrsPairingDialog.kt`, `ConsentDialog.kt`, `PortalScreen.kt`, `ProfileScreen.kt`, `ScheduleEditorScreen.kt`, `SettingsScreen.kt`, `UpdateDialog.kt`; only Settings consent sets `shape=28dp`. `OutlinedTextField` defaults in `KrsImportScreen.kt`, `PortalScreen.kt`, `ProfileScreen.kt`, `ScheduleEditorScreen.kt`, `SemesterWizardScreen.kt`. `OutlinedButton`/`DropdownMenu` defaults in `ScheduleScreen.kt`, `ScheduleEditorScreen.kt`, `ArchiveScreen.kt`, `PortalScreen.kt`. These bypass B radii, fills, and type scale.
- **P2 — light-theme foreground mismatch.** `Theme.kt` maps `onPrimary/onSecondary/onTertiary = Color.White`, while `tokens.md` requires `onAccent #1C1C1E`. Any Material component using `primary` instead of `LocalEelmooColors` gets the wrong contrast. `errorContainer`, `inverse*`, and `surfaceContainer*` are hard-coded outside the token palette.
- **P2 — list rhythm uses 14dp, not `sectionGap 24–32`.** Every main `LazyColumn` (`Beranda`, `Academic`, `KRS`, `Schedule`, `ScheduleEditor`, `Settings`, `Archive`, `SemesterWizard`, `Roadmap`) uses `spacedBy(14.dp)`, compressing grouped sections versus the design skeleton.
- **P3 — inconsistent local variants.** Portal segment radius `9dp` vs `radiusSegment 12dp` (Settings uses 12). Settings notification-denied card uses 12dp radius/12dp padding instead of `radiusCard 20`/`cardPadding 18–20`. `StatusPill` uses `success/error` at 16% alpha; no token exists for those fills (intentional gap to document). `Color.Transparent` occurrences are semantic, not brand colors.
- **P3 — default typography remnants.** `ArchiveScreen` dropdown items and `ProfileScreen` dialog buttons omit `EelmooType`; `OutlinedTextField` labels in the five files above use Material label typography. No raw `sp`/`fontSize` outside `ui/theme/Type.kt`, and no raw brand colors outside `ui/theme/Color.kt`; those are clean.
- **Good:** primary/secondary buttons, cards, large titles, bottom nav, switch, status pills, empty state, and offline banner are token-driven; 48dp targets are used for nav/segments/buttons.

**Verification checklist (390dp, dark + Terang)**
1. `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` exit 0.
2. Device `TOGQ9PRWPVGMDIL7`: confirm ~390dp width (`wm size`/`wm density`), screenshot Beranda, Jadwal, Portal, Akademik, Settings in dark and Terang; also KRS, Profile, Wizard, Archive, Roadmap and each dialog.
3. Check 20dp content edges, 24–32dp section gaps, 20dp card radii, 14dp button radii, 28dp dialogs, no clipped large titles or wrapped tab labels.
4. Font scale 1.3 and 2.0: no clipping/overlap; dialogs/forms scroll; keyboard does not hide primary actions.
5. Touch targets ≥48dp; accessibility labels present; status never conveyed by color alone.
6. Theme switch dark↔Terang updates status/nav bar icons and all surfaces; dynamic-color fallback stays readable.
7. Record intentional token gaps (success/error pill fills, muted overlay) in Task 12 status.

**Task 12 Worker 1 subset implemented (no commit/push).** Base: `main` merged at `4086eb1`.

- Modified owned screens only: `ui/schedule/{ScheduleScreen,ScheduleEditorScreen}.kt`, `ui/krs/{KrsImportScreen,KrsPairingDialog}.kt`, `ui/portal/{PortalScreen,ConsentDialog}.kt`, `ui/profile/ProfileScreen.kt`, `ui/semester/{ArchiveScreen,SemesterWizardScreen}.kt`, `ui/updates/UpdateDialog.kt`, `ui/announcements/AnnouncementDialog.kt`. `ui/academic/AcademicScreen.kt` and `ui/roadmap/RoadmapScreen.kt` already used B tokens; left unchanged.
- Dialogs now use `MaterialTheme.shapes.extraLarge` (28), surface/ink/muted colors, and 12dp action shape. Outlined fields use 12dp shape, B colors, `EelmooType.body` values/labels. Outlined buttons and menus use B shapes, separator borders, elevated menu surface. Checkboxes use accentFill/onAccent/check. Portal segment uses 12dp track/thumb radius.
- Preserved product flows and string resources; no product logic changed. No edits to `ui/theme`, `ui/components`, `ui/app`, `ui/home`, or `ui/settings`.
- Local checks: `./gradlew :app:compileDebugKotlin` → `BUILD SUCCESSFUL` (log `/tmp/eelmoo-task12-compile2.log`); `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` → `BUILD SUCCESSFUL`, 105 tests / 0 failures / 0 errors, lint report `app/build/reports/lint-results-debug.html` (log `/tmp/eelmoo-task12-full.log`).
- Device smoke completed on `TOGQ9PRWPVGMDIL7` at 390dp (`wm size 1025x2216`, density 420) then physical. Captured dark and Terang: Beranda, settings, Jadwal, KRS, Portal, Akademik, Profile, Roadmap, Semester Baru, Arsip, and schedule editor (`/tmp/w1-dark-*.png`, `/tmp/w1-light-*.png`). Dark primary backgrounds `#000000`; light `#F2F2F7`/`#FFFFFF`. Captured dark delete-course confirmation (`/tmp/w1-dark-delete-dialog.png`).
- Font scale 1.3 (`/tmp/w1-font13-krs.png`) and 2.0 (`/tmp/w1-font20-editor.png`): no text outside screen bounds; at 2.0 the editor scrolls and both `Tambah jadwal` and `Simpan` remain reachable (`/tmp/w1-font20-scroll.xml`).
- Dialog coverage: delete-course confirmation verified; `AnnouncementDialog`, `UpdateDialog`, `KrsPairingDialog`, and `ConsentDialog` are not reachable without remote/import state and were verified by build/lint plus shared token code only.
- Device restored: `wm size reset` (1080x2400/420), `font_scale 1.0`, dark theme, no crash-buffer entries. Temporary `ZZUjiToken` course/slot used for dialog smoke was deleted and DB count is 0.
- Shared gaps for Planner/Worker 2: no spacing token object exists in `ui/theme` (`20/8/28/14/18` remain local literals); repeated OutlinedTextField color setup now duplicated privately in 4 owned files. Shared `EelmooCard`/buttons still hard-code token values and should expose spacing/shape tokens.

**Task 12 post-merge cleanup + Tasks 13/14 (no commit/push).** Base: `main` merged at `48d3ebf`.

- Task 12 cleanup: replaced owned-file spacing literals with `EelmooSpacing`, `eelmooScreenPadding`, `EelmooSize.touch`; ScheduleScreen shapes now use `RoundedCornerShape(EelmooRadius.*)`. Files: `ui/schedule/{ScheduleScreen,ScheduleEditorScreen}.kt`, `ui/krs/{KrsImportScreen,KrsPairingDialog}.kt`, `ui/portal/{PortalScreen,ConsentDialog}.kt`, `ui/academic/AcademicScreen.kt`, `ui/profile/ProfileScreen.kt`, `ui/semester/{ArchiveScreen,SemesterWizardScreen}.kt`, `ui/roadmap/RoadmapScreen.kt`, `ui/announcements/AnnouncementDialog.kt`. Remaining literals are `1.dp` borders and `380.dp` dialog max-height (no matching spacing token).
- Task 13: added `portal/SiamikSession.kt` (`startUrl`: absent cookie -> `login2023.asp`; present cookie -> requested page). `PortalViewModel` now takes cookie provider backed by `CookieManager`; `PortalWebView` loads login first, keeps origin guard/autofill rules, and redirects KRS requests to `cetakKRS.asp` after login/main2. `siamik_theme.css` styles forms/inputs/buttons so login remains visible; no form hiding. Added `SiamikSessionTest` (4 tests).
- Task 14: Jadwal/KRS primary CTA is `Tarik KRS dari SIAMIK`; it routes to `portal/request/KRS`, then `onKrsReady` opens editable KRS confirmation. Upload PDF/image is secondary; manual add is last, including when empty. `KrsImportRoute`/nav wiring updated; Academic `Impor KRS` keeps direct upload path reachable without login. Added `KrsImportPriorityTest` (SIAMIK CTA above upload, image above manual, click opens SIAMIK).
- Scoped: `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.portal.*' --tests 'id.eelmoo.app.ui.krs.*'` -> `BUILD SUCCESSFUL` (log `/tmp/w1-task13-14-scoped.log`).
- Final full: `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` -> `BUILD SUCCESSFUL`, 110 tests / 0 failures / 0 errors / 0 skipped; lint report `app/build/reports/lint-results-debug.html` (log `/tmp/w1-task13-14-final.log`).
- Device `TOGQ9PRWPVGMDIL7`: cleared WebView cookies, installed APK, set 390dp (`1025x2216`). Jadwal primary opened Portal request KRS; consent accepted; login page rendered (after network wait) with SIAMIK header, captcha digits, and `Login` text — black page fixed. Screenshot `/tmp/w1-task13-login-visible.png`; UI dump `/tmp/w1-win.xml`. KRS import screen verified: `Tarik KRS dari SIAMIK` first, then `Atau unggah berkas KRS` + PDF/image, then `Tambah baris manual`; screenshot `/tmp/w1-task14-krs.png`. Tapping KRS CTA opened Portal. No Eelmoo app crash; crash buffer only contained `UiAutomation` bad-fd noise.
- Device restored: `wm size reset` (1080x2400/420), font scale `1.0`, WebView cookies cleared, app stopped.
- Known gaps: real SIAMIK login success + `cetakKRS.asp` payload -> confirmation was not completed (no credentials); `SiamikSession` treats any non-empty SIAMIK cookie as a session, including the pre-login `ASPSESSIONID` cookie set by the login page; server redirect still lands on login when unauthenticated.


**Task 35 complete — legal acceptance + data wipe (2027-01-01, worktree `../Eelmoo-wt-worker-1`, branch `worker/9-core`; no commit/push).**

- RED: scoped `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.ui.onboarding.OnboardingScreenTest' --tests 'id.eelmoo.app.data.WipeAllDataTest' --tests 'id.eelmoo.app.ui.legal.LegalAcceptanceTest' --tests 'id.eelmoo.app.ui.settings.SettingsViewModelTest'` failed with unresolved `LegalDocument`/`onOpenLegal`/`startAtLegal`; log `/tmp/w1-task35-red.log`.
- GREEN final: `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` → `BUILD SUCCESSFUL`; **188 tests, 0 failures, 0 errors, 0 skipped**; lint 0 errors (88 warnings, 1 hint); log `/tmp/w1-task35-final.log`.
- Scoped results: `OnboardingScreenTest` 4 (incl. `mulaiDisabledUntilBothChecked`, `skipJumpsToLegalPageInsteadOfFinishing`, `existingUserWithoutLegalAcceptanceSeesLegalPageDirectly`), `WipeAllDataTest` 1 (`wipeClearsRoomCredentialAndDrafts`), `LegalAcceptanceTest` 2, `SettingsViewModelTest` 12 (incl. `confirmWipeRequiresBothPhrases`), `SettingsRepositoryTest` 6.
- Implementation: `SettingsProto.legal_accepted = 12` + `SettingsRepository.legalAccepted`/`setLegalAccepted`; `ui/legal/LegalTexts.kt` (`LegalDocument` PRIVACY_POLICY/TERMS_OF_SERVICE, `legalTitleRes`, `legalBodyRes`, `legalDocumentFromRoute`) + `ui/legal/LegalScreen.kt`; `EelmooDestinations.LEGAL = "legal/{doc}"` + `EelmooRoutes.legal`/nav destination; onboarding page 5 (05/05) with two required checkboxes + in-app legal links, `Mulai` enabled only when both checked, `Lewati` jumps to legal page, `completeOnboarding()` persists `onboardingSeen=true` + `legalAccepted=true`; existing users (`onboardingSeen && !legalAccepted`) open directly on legal page; legal overlay preserves onboarding state and handles system back. `WipeAllData` (`data/WipeAllData.kt`) clears Room (`clearAllTables`), credentials, `DraftStore` list (`KrsDraftStore`, `ProfileDraftStore` now implement `DraftStore`), injected WebView cookie/cache cleanup; Settings `wipeStep` 0|1|2 + `wipeInput` + `confirmWipePhrase()` (phrases `yakin` then `yakin banget`), resets `onboardingSeen=false`/`legalAccepted=false`, feedback `Data aplikasi dihapus`. Settings: `Hapus data aplikasi` destructive item added in `Tentang` above `Tentang Eelmoo`; `Pengembang` moved to last section after `Tentang`.
- Device `TOGQ9PRWPVGMDIL7` (final APK, fresh install): welcome 01/05 → `Lewati` → legal 05/05; `Mulai` disabled with 0/1 checks and tap ignored; both checked → enabled; `Kebijakan Privasi` link opened in-app doc, system back returned to legal page with checks preserved; `Mulai` → Beranda. Settings bottom order verified `Tentang` (`Hapus data aplikasi` above `TENTANG EELMOO`) then `Pengembang` last. Wipe: dialog 1 typed `yakin` → `Lanjut` → dialog 2 typed `yakin banget` → `Hapus permanen` → returned to onboarding 01/05. Crash buffer: no `id.eelmoo` entries. Screenshots `/tmp/w1-legal-page.png`, `/tmp/w1-privacy-doc.png`, `/tmp/w1-beranda.png`, `/tmp/w1-settings-bottom.png`, `/tmp/w1-after-wipe.png`; UI dumps `/tmp/w1-*.xml`.
- Device `adb` logs: `settings.preferences_pb` 18 bytes after wipe (reset). No commit/push by worker.
- Risk: onboarding legal row uses separate checkbox + underlined link title (two lines) instead of a single RichText link; Compose `LinkAnnotation` inside a `toggleable` row consumed taps across the whole text on device and blocked checkbox toggles, so it was replaced. Dialog confirm buttons rely on exact trimmed phrase (`yakin`, `yakin banget`); case-sensitive.

## Worker 2

- [x] Task 0 — FigCraft UI prototype (design gate, no wiring)
- [x] Task 7 — Design system, theme, navigation shell, Beranda, settings, offline banner
- [x] Task 8 — Spike 0: Ilmu2 Google SSO on real WebView
- [x] Task 9 — Jadwal, weekly schedule editing, KRS import confirmation, pairing UI
- [x] Task 10 — Portal WebView, origin guard, bridge, injection, autofill, extraction
- [x] Task 11 — Akademik: profile, semester wizard/archive, announcements, updates, roadmap
- [x] Task 36 — Beranda compact (remove `Tandai selesai`) + README `## Statistik` snippet

**Notes:** Task 0 complete; user rejected the first prototype and selected direction **B — Malam** with a complete light mode. Final reference: `design/eelmoo-ui-b/eelmoo-ui-b.figcraft` (pages `B — Malam` + `B — Terang`, 9 frames each, 390×844), `design/eelmoo-ui-b/screens/*.png` (18 exports), `design/eelmoo-ui-b/tokens.md`, `design/eelmoo-ui-b/README.md`. Screens: Beranda, Jadwal, Portal, Akademik, Profil, Impor KRS, Semester Wizard, Pengumuman popup, Pengaturan & Izin. Uses Android system font Roboto, dark true-black + amber accent, light system-gray + darker amber accent, grouped surfaces, sentence-case section labels, no UI wiring. Earlier `design/eelmoo-ui-prototype/` and `design/eelmoo-ui-options/` remain historical only. No Compose/code files changed. Remaining risk: visual reference only; motion/translucency notes in tokens are implementation guidance, not wired.

**Task 36 complete (2027-01-01, `worker/9-ui`, no commit/push, no device access).**

- `BerandaScreen`: removed the `Tandai selesai` `TextButton` from the deadline card; card keeps deadline/time badge, title, course, `Terlambat` marker, arrow, and the `Lihat semua (n)` affordance. Dropped the `onMarkDone` parameter from both `BerandaRoute`/`BerandaScreen`.
- Deleted now-dead wiring: `BerandaViewModel.setDeadlineDone`, its unused `reminderScheduler` constructor dependency and factory arg (`DeadlineRepository.setDone` API untouched, still used by Jadwal), `R.string.beranda_mark_done`, and `BerandaViewModelTest.tandaiSelesaiCallsSetDoneAndCancelsDeadlineReminder` + `FakeReminderScheduler`. `grep -rn "beranda_mark_done|onMarkDone|setDeadlineDone" app/` → none.
- New `app/src/test/java/id/eelmoo/app/ui/home/BerandaScreenTest.kt` (`@Config(sdk = [34], qualifiers = "w390dp-h844dp")`): `deadlineCardHasNoMarkDoneButton` (no `TANDAI SELESAI` node; title/course still rendered) and `announcementsHeaderVisibleWithoutScrollWithTwoDeadlines` (`Pengumuman` header `assertIsDisplayed()` with `openDeadlineCount = 2`). `BerandaAvatarTest` updated to the reduced `BerandaScreen` signature.
- Verification: `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` → `BUILD SUCCESSFUL`; **183 tests, 0 failures/errors/skipped**; lint 0 errors, 88 warnings, 1 hint. No device run (Worker 1 owns device).
- README snippet for Planner (paste under the existing README sections; do not edit README from the worktree):

```markdown
## Statistik

[![Unduhan rilis](https://img.shields.io/github/downloads/Alfar0nt/Eelmoo/total)](https://github.com/Alfar0nt/Eelmoo/releases)
[![Bintang](https://img.shields.io/github/stars/Alfar0nt/Eelmoo)](https://github.com/Alfar0nt/Eelmoo/stargazers)

[![Star History Chart](https://api.star-history.com/svg?repos=Alfar0nt/Eelmoo&type=Date)](https://star-history.com/#Alfar0nt/Eelmoo&Date)

Eelmoo tidak mengumpulkan analytics pengguna: tidak ada server, tidak ada telemetri, dan tidak ada data yang dikirim ke pengembang. Angka di atas hanya berasal dari GitHub (unduhan rilis publik dan bintang repositori), bukan statistik pemakaian aplikasi.
```

**Historical Task 8 — Spike 0 (network-blocked run, 18:18):** Added debug-only `app/src/debug/java/id/eelmoo/app/Spike0Activity.kt` and `app/src/debug/AndroidManifest.xml`; `./gradlew :app:assembleDebug` succeeded; installed debug APK on `TOGQ9PRWPVGMDIL7` (`Success`); launched `id.eelmoo.app/.Spike0Activity`. Note: plan specified `exported=false`, but `adb shell am start` as uid 2000 fails with `SecurityException: ... not exported`; debug manifest uses `exported=true` (debug-only, no release impact) and launch succeeds. Device has no active network (`wlan0` DOWN / `Active default network: none`; ping `1.1.1.1`: `Network is unreachable`; Wi-Fi enabled but not connected). Logcat `EelmooSpike0` evidence captured:
```
12-30 18:18:07.660 30549 30549 I EelmooSpike0: spike-start url=https://ilmu2.upnjatim.ac.id/login/index.php
12-30 18:18:07.947 30549 30549 I EelmooSpike0: page-start url=https://ilmu2.upnjatim.ac.id/login/index.php
12-30 18:18:07.949 30549 30549 W EelmooSpike0: page-error error=-2 net::ERR_INTERNET_DISCONNECTED url=https://ilmu2.upnjatim.ac.id/login/index.php
12-30 18:18:07.956 30549 30549 I EelmooSpike0: page-finish url=https://ilmu2.upnjatim.ac.id/login/index.php title=Webpage not available
```
HTTP status: not observed (document load failed before HTTP; no `onReceivedHttpError`). No credentials/cookies logged. This early run was superseded by the successful 18:57–18:58 and 20:07–20:10 runs above.

**Task 8 — verified re-run (20:07–20:10):** Rebuilt debug APK (`./gradlew :app:assembleDebug` → `BUILD SUCCESSFUL`), reinstalled and relaunched `id.eelmoo.app/.Spike0Activity` on `TOGQ9PRWPVGMDIL7` with the phone online. User completed manual login via scrcpy. Captured logcat (`EelmooSpike0`):
```
12-30 20:07:40.133 18227 18227 I EelmooSpike0: spike-start url=https://ilmu2.upnjatim.ac.id/login/index.php
12-30 20:07:46.776 18227 18227 I EelmooSpike0: page-start url=https://ilmu2.upnjatim.ac.id/login/index.php
12-30 20:07:47.076 18227 18227 I EelmooSpike0: page-finish url=https://ilmu2.upnjatim.ac.id/login/index.php title=Log in to the site | Ilmu 2
12-30 20:07:47.118 18227 18227 I EelmooSpike0: console[LOG] Starting Moodle session timeout warning. (https://ilmu2.upnjatim.ac.id/lib/requirejs.php/1731466171/core/first.js:1016)
12-30 20:10:34.148 18227 18227 I EelmooSpike0: page-start url=https://ilmu2.upnjatim.ac.id/my/courses.php
12-30 20:10:34.399 18227 18227 I EelmooSpike0: page-finish url=https://ilmu2.upnjatim.ac.id/my/courses.php title=My courses | Ilmu 2
12-30 20:10:34.455 18227 18227 I EelmooSpike0: console[LOG] Starting Moodle session timeout warning. (https://ilmu2.upnjatim.ac.id/lib/requirejs.php/1731466171/core/first.js:1016)
```
Exact authenticated URL: `https://ilmu2.upnjatim.ac.id/my/courses.php`; page title: `My courses | Ilmu 2`; HTTP status: not exposed by WebView `onPageFinished` and no `onReceivedHttpError` was emitted; errors: none. Console message retained (Moodle session timeout warning). No credentials/cookies logged. Selected path: **WebView with default Android UA (Experiment 1)**, authenticated successfully; CAS fallback, Chrome-like UA override, and Custom Tabs fallback not needed, so Custom Tabs cookie isolation limitation does not apply. Task 8 DoD met; awaiting Planner confirmation before portal CSS polish.

**Historical Task 8 — first manual login (18:57–18:58):** Relaunched `id.eelmoo.app/.Spike0Activity` on `TOGQ9PRWPVGMDIL7` with active network (`Active default network: 104`). Ilmu2 login page loaded: `page-finish url=https://ilmu2.upnjatim.ac.id/login/index.php title=Log in to the site | Ilmu 2`; console: `Starting Moodle session timeout warning.` User performed manual login via scrcpy in the default Android WebView UA. Authenticated landing evidence:
```
12-30 18:58:36.906 3030 3030 I EelmooSpike0: page-start url=https://ilmu2.upnjatim.ac.id/my/courses.php
12-30 18:58:37.818 3030 3030 I EelmooSpike0: page-finish url=https://ilmu2.upnjatim.ac.id/my/courses.php title=My courses | Ilmu 2
12-30 18:58:37.912 3030 3030 I EelmooSpike0: console[LOG] Starting Moodle session timeout warning. (https://ilmu2.upnjatim.ac.id/lib/requirejs.php/1731466171/core/first.js:1016)
```
No page-error/HTTP-error events occurred during login; no credentials or cookies logged. Final authenticated URL/title confirm WebView session viability; selected path: **WebView with default Android UA (Experiment 1 path)**, so CAS fallback, Chrome-like UA override, and Custom Tabs fallback were not needed. Intermediate SSO redirect URLs were not retained in the small logcat buffer; evidence above is the retained authenticated landing. Confirmed by Planner and merged; Task 8 complete.

**Task 15 complete** (no commit/push; merged main `a49ca33` into `worker/2-ui`; ownership: `ui/components`, `ui/home`, `ui/schedule/ScheduleScreen.kt` + `ScheduleViewModel.kt`, `ui/portal/PortalScreen.kt` + `PortalUiState.kt` + `PortalViewModel.kt`, `ui/academic/AcademicScreen.kt`, `ui/app/EelmooNav.kt`, `ui/theme/Tokens.kt`, strings, tests).

- `ProfileAvatarButton`: initials-only (up to two word initials, `?` fallback), circular `EelmooSize.avatar` 36dp within 48dp touch target, `colors.elevated` fill + `colors.accent` initials, Indonesian description `"Buka profil <nama>"` / `"Buka profil"`; strings `profile_avatar_desc` / `profile_avatar_desc_named`.
- Avatar shown top-right on Beranda (beside Settings), Jadwal, Portal (beside refresh/menu), and Akademik (beside title). `BerandaUiState`, `ScheduleUiState`, and `PortalUiState` expose `profileName`; Schedule/Portal ViewModels observe `ProfileRepository`; Academic derives from `profile?.nama`. Removed the large profile card/entry from Akademik; profile editing remains available via avatar.
- `EelmooNav` wires `onOpenProfile = navigate(PROFILE)` for Beranda, Jadwal, Portal (both route entries), and Akademik while preserving existing Task 13/14 KRS/Portal/Settings routes.
- TDD: `ProfileAvatarButtonTest` 3 (initials/fallback/desc/click), `BerandaAvatarTest` 1, `ScheduleAvatarTest` 1, `PortalAvatarTest` 1, `AcademicAvatarTest` 1 (avatar + removed profile card), `BerandaViewModelTest` 5; scoped 11 tests passed (`/tmp/eelmoo-task15-full-green.log`; RED log `/tmp/eelmoo-task15-full-red.log`).
- Full `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` → `BUILD SUCCESSFUL`; **118 unit tests**, 0 failures/errors; lint 72 warnings, 0 errors (`/tmp/eelmoo-task15-full-final.log`).
- Device smoke `TOGQ9PRWPVGMDIL7` (APK installed; no credentials used; no app crash entries in crash buffer): Beranda/Jadwal/Portal/Akademik all show `Buka profil Sari Uji` / `SU`; tapping avatar from each tab opened Profil (`Sari Uji`, NPM, prodi, semester, `Simpan Profil`, `Ambil dari SIAMIK`) in both Gelap and Terang. Akademik no longer shows profile card/entry. Theme switched via Settings Gelap ↔ Terang; screenshot pixel checks confirm Gelap `rgb(0,0,0)` and Terang `rgb(242,242,247)` for tab chrome (Portal WebView content remains site white). Restored original Terang setting and Beranda; `wm size`/`wm density` unchanged (`1080x2400` / `420`). Screenshots: `design/eelmoo-ui-b/screens-task15/{beranda,jadwal,portal,akademik}-{gelap,terang}.png`.
- Note: crash buffer contained an unrelated `UiAutomation` uiautomator crash (`0` `id.eelmoo` entries); no app crash. Profile screen itself unchanged.

**Task 12 (Worker 2 subset) complete** (no commit/push; merged main `dfebb90` into `worker/2-ui`; ownership-limited to `ui/theme`, `ui/components`, `ui/app`, `ui/home`, `ui/settings`).

- Scope: added `EelmooSpacing`/`EelmooRadius`/`EelmooSize`/`eelmooScreenPadding` tokens and `EelmooUIKit` (`EelmooPushedHeader`, `EelmooTextButton`, `EelmooSelectButton`, `EelmooTextField`, `EelmooDialog`, `EelmooSegmentedControl`). Tokenized cards, titles, buttons, switches, icon buttons, empty states, status pills, offline banner, section headers, Beranda spacing, Settings spacing/surfaces/segmented theme control/slider colors, and root bottom nav (custom 64dp content + nav inset, accessible tab labels, 48dp+ targets). Removed duplicate Settings consent dialog by reusing existing `portal.ConsentDialog`; replaced `Theme.kt` surface/scheme copy colors with B color tokens where roles exist. No product flows changed.
- Verification: `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` → `BUILD SUCCESSFUL`; 105 unit tests, 0 failures/errors; lint 67 warnings, 0 errors (`/tmp/eelmoo-task12-full2.log`). Scoped compile/test ran green throughout.
- Device smoke on `TOGQ9PRWPVGMDIL7` (final APK installed; crash buffer has 0 `id.eelmoo` entries): Beranda and Settings captured in both themes; pixel checks confirm Gelap `background #000000` / `surface #1C1C1E`, Terang `background #F2F2F7` / `surface #FFFFFF`; theme switch via Settings segmented control worked; bottom nav exposes Beranda/Jadwal/Portal/Akademik labels with selected state, and shell navigation Beranda ↔ Jadwal returned expected screens. Screenshots: `design/eelmoo-ui-b/screens-task12/{beranda,settings}-{gelap,terang}.png`; UI dump `/tmp/eelmoo-t12-final-beranda.xml`.
- Intentional token gaps: approved `tokens.md` lacks `successSurface`/`errorSurface` (StatusPill keeps token-color alpha 16% fills), Material scheme `errorContainer`/`onErrorContainer`/`scrim` (kept existing values), and no dedicated pressed-motion/translucency implementation (out of scope). `EelmooUIKit` uses Material3 primitives styled with B tokens for text-field/dialog insets/elevation defaults.
- Ownership note: initial edits to Worker 1-owned `ui/schedule/ScheduleScreen.kt`, `ui/portal/PortalScreen.kt`, `ui/portal/ConsentDialog.kt`, and `ui/academic/AcademicScreen.kt` were reverted (`git checkout --`) before final verification; no Worker 1-owned files remain modified in this worktree.

**Task 11 complete** (no commit/push).

- RED: `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.ui.academic.*' --tests 'id.eelmoo.app.ui.semester.*' --tests 'id.eelmoo.app.ui.updates.*'` failed on unresolved Task 11 ViewModels; log `/tmp/eelmoo-task11-red.log`.
- GREEN: scoped `AcademicViewModelTest` 3 + `SemesterViewModelTest` 8 + `UpdateViewModelTest` 5 = 16 tests, 0 failures/errors; full `:app:testDebugUnitTest :app:assembleDebug` = 105 tests, 0 failures/errors, `BUILD SUCCESSFUL`; logs `/tmp/eelmoo-task11-green2.log`, `/tmp/eelmoo-task11-full.log`.
- Implemented `AcademicViewModel`/`AcademicScreen` (profile summary, derived active semester, roadmap/archive/import/settings actions), `ProfileViewModel`/`ProfileScreen` (edit/save, active-semester number update, SIAMIK draft preview requiring explicit accept), `SemesterViewModel`/`SemesterWizardScreen` (defaults, pending-target restore, archive-not-delete confirmation, single rollover call, checklist `Impor/Tarik KRS` + `Sinkronkan Ilmu2`), `ArchiveViewModel`/`ArchiveScreen` (read-only courses/schedule/deadlines), `AnnouncementViewModel`/`AnnouncementDialog`/`AnnouncementBanner` (PENDING popup, `Nanti` → DISMISSED + Beranda banner, ACTED on matching wizard success, silent ACTED when target active, plain-text detail), `UpdateViewModel`/`UpdateDialog` (blocking/optional/none, no auto-open, HTTPS check), `RoadmapViewModel`/`RoadmapScreen` (prodi normalization via existing matcher, unavailable copy, refresh), and root `AppViewModel`/`EelmooApp`/`EelmooNav` overlay/nav wiring. Added `PortalRequest.SYNC` for the post-wizard Ilmu2 checklist button and Beranda announcement detail callback. Strings added.
- Device smoke on `TOGQ9PRWPVGMDIL7` (APK installed, crash buffer empty):
  - Akademik rendered profile empty state, active `Semester ke-1`; profile edit/save showed `Sari Uji` / `Sistem Informasi` and active semester updated to 2; Akademik then showed `Semester ke-2`.
  - Wizard from Akademik defaulted `2026/2027` / `Genap` / `3`; confirm showed `Semester baru aktif`, `3 · 2026/2027 Genap`, and exact checklist buttons; back showed active semester 3.
  - Arsip Semester showed `Baca-saja`, archived `Semester 2 · 2026/2027 Ganjil`, old course/schedule/deadlines.
  - Roadmap for `Sistem Informasi` showed exact `"Roadmap untuk prodi ini belum tersedia"`; refresh left it unavailable (remote GitHub fixture returns 404).
  - Injected local `PENDING` announcement target `2027/2028 Genap 4` and local `last_updates_json` optional update. App showed optional `"Pembaruan tersedia"` / `"Versi 1.1.0 tersedia..."`; dismissing revealed announcement popup with `"Mulai Semester Baru"`/`"Nanti"`; `Nanti` left Beranda banner `"Semester Baru 2027"` with `"Mulai Semester Baru"`; banner opened prefilled wizard `2027/2028` / `Genap` / `4`; confirm succeeded and DB showed announcement `ACTED`. Update dialog was not auto-opened; no external URL was launched. Local fixture injection was used because `data/updates.json` and `data/announcements.json` return 404 from the configured remote; device DB was restored to the pre-injection backup afterward.
  - Evidence: `/tmp/eelmoo-task11-akademik.xml`, `/tmp/eelmoo-task11-profile-saved.xml`, `/tmp/eelmoo-task11-wizard.xml`, `/tmp/eelmoo-task11-wizard2.xml`, `/tmp/eelmoo-task11-archive.xml`, `/tmp/eelmoo-task11-roadmap2.xml`, `/tmp/eelmoo-task11-popup.xml`, `/tmp/eelmoo-task11-nanti.xml`, `/tmp/eelmoo-task11-banner-wizard.xml`.
- Remaining risk: real remote roadmap/update/announcement payloads unavailable (404); notification/widget smoke from Task 5 was not re-run because the active semester is empty after rollover. Device test data was local-only; no secrets or credentials logged.

**Task 10 complete** (no commit/push).

- RED: `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.portal.*'` failed on unresolved portal classes; log `/tmp/eelmoo-task10-red.log`.
- GREEN: scoped tests `PortalOriginGuardTest` 5 + `PortalPayloadValidatorTest` 4 + `SiamikAutofillScriptTest` 3 = 12, 0 failures; full suite = 89 tests, 0 failures/errors; logs `/tmp/eelmoo-task10-green2.log`, `/tmp/eelmoo-task10-full2.log`. `:app:assembleDebug` → `BUILD SUCCESSFUL`; log `/tmp/eelmoo-task10-build2.log`. `node --check` on both portal JS assets → exit 0.
- Implemented exact-host origin guard/navigation allowlist, 64 KiB JSON payload validator, read-only `PortalBridge` with main-thread URL/generation re-check, `PortalInjection` theme script, `PortalWebView` (JS/DOM/cookies, mixed content blocked, safe browsing, no file/content access, external links to browser, file chooser launcher, injection only on committed `onPageFinished` for current generation/URL), `PortalViewModel`/`PortalUiState`, Portal segmented UI with toolbar/refresh/actions, consent + credential dialog, `Ingat NPM & Password`, zero-course hint, `PortalRequest.PROFILE/KRS` route contract, and `Moodle multi-tab` auto-Cancel: native `onJsConfirm` cancels matching prompts and `ilmu2_extract.js` prompt guard clicks Cancel/never Logout.
- Live selector verification for Planner: fetched public `https://siamik.upnjatim.ac.id/html/siamik/login2023.asp`; form inputs have `id/name` `npm`, `pass`, `cap`. Single constant map `SiamikAutofillSelectors.ALL = {"npm":"#npm","pass":"#pass","cap":"#cap"}` is used by `SiamikAutofillScript` and asserted in tests. `siamik_login.html` fixture matches the live shape.
- Added assets `portal/{siamik_theme.css,ilmu2_theme.css,ilmu2_extract.js,siamik_extract.js}`, payload models, and test fixtures `app/src/test/resources/portal/*.html`.
- Device smoke on `TOGQ9PRWPVGMDIL7`: installed APK; launched Portal; Ilmu2 page loaded and sync label updated (`Sinkron terakhir 21.40`), showing exact zero-course hint `"Course Ilmu2 tidak ditemukan — mulai semester baru?"`; SIAMIK tab loaded page and showed consent dialog first; accepted; overflow shows `Ingat NPM & Password`; unauthenticated `Tarik KRS dari SIAMIK` redirected and displayed `"Silakan login ke SIAMIK terlebih dahulu."`; crash buffer empty, no credentials logged (`/tmp/eelmoo-task10-siamik-error.png`, `/tmp/eelmoo-task10-krs3.xml`). Authenticated Ilmu2 sync, SIAMIK KRS/profile row extraction, and live Moodle multi-tab prompt were not device-exercised because no real credentials/session were used; unit tests cover guard/validator/script, and the Moodle prompt handler is implemented defensively. External-link origin guard is unit-tested; no live link click verified.

**Task 9 complete** (no commit/push).

- RED: `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.ui.schedule.*' --tests 'id.eelmoo.app.ui.krs.*'` failed on unresolved KRS ViewModel/pairing/link interfaces; log `/tmp/eelmoo-task9-red.log`.
- GREEN: scoped tests `ScheduleValidationTest` 5 + `KrsImportViewModelTest` 6 = 11, 0 failures; `:app:assembleDebug` `BUILD SUCCESSFUL`; log `/tmp/eelmoo-task9-build1.log`. Full suite `:app:testDebugUnitTest` = 77 tests, 0 failures/errors; log `/tmp/eelmoo-task9-full.log`.
- Implemented `ScheduleValidation`, `ScheduleViewModel` (active/archive selector, today highlight, unscheduled courses), `ScheduleScreen`, `ScheduleEditorScreen`/`ScheduleEditorViewModel` (manual add/edit/delete course + multi-slot add/edit/delete, time picker), `KrsImportUiState`/`KrsImportViewModel` (OCR parse to draft, no auto-save, validation, save counts, pairing suggestions + confirm link, lecturer fill-only-when-blank), `KrsImportScreen`, `KrsPairingDialog`. Added `CourseRepository.linkIlmuCourse` and `Ilmu2SyncRepository.observeCachedCourses`/DAO observe-all; Portal entry stub routes to KRS import; Akademik remains placeholder for Task 11. UI routes registered in `EelmooNav`; no Portal WebView/CSS.
- Device smoke on `TOGQ9PRWPVGMDIL7`: installed APK; launched `MainActivity --es eelmoo_destination jadwal`; empty state `"Jadwal belum diatur"` verified (`/tmp/eelmoo-task9-jadwal.png`, `/tmp/eelmoo-task9.xml`). Added course/slot, saved and rendered under `Rabu` with `"Hari ini"` and `"08.00–10.00"`; opened edit, changed start time via time picker to `09.00`, saved and observed `"09.00–10.00"` (`/tmp/eelmoo-task9-final.png`, `/tmp/eelmoo-task9-final.xml`). Verified delete confirmation dialog and deletion of the earlier seeded course. Opened `Impor KRS` from Jadwal: empty state and PDF picker launch verified; no KRS fixture was available, so populated-row OCR confirmation/pairing was not device-exercised (covered by unit tests). Crash buffer empty.
- Note: adb `input text` dropped some characters in device smoke (`"Uji Jaal"`); unrelated to app behavior. No credentials or secrets logged.

**Task 7 complete** (no commit/push).

- RED: `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.ui.home.*' --tests 'id.eelmoo.app.ui.settings.*'` failed with unresolved `BerandaViewModel` / `SettingsViewModel`; log `/tmp/eelmoo-task7-red.log`.
- GREEN: `./gradlew :app:testDebugUnitTest --tests 'id.eelmoo.app.ui.*' :app:assembleDebug` → `BUILD SUCCESSFUL`; log `/tmp/eelmoo-task7-final-build.log`. Scoped UI tests: `BerandaViewModelTest` 4, `SettingsViewModelTest` 6, `OfflineBannerTest` 2 — 12 total, 0 failures/errors. Full suite: `./gradlew :app:testDebugUnitTest` → 70 tests, 0 failures/errors; log `/tmp/eelmoo-task7-full-tests.log`.
- Implemented B tokens (`Theme.kt`, `Color.kt`, `Type.kt`, `Shape.kt`), dynamic color with stable B surfaces, root `AppViewModel`/`EelmooApp`/NavHost, 4-tab bottom nav, Beranda (next class/deadline/announcements/profile prompt/pull-to-refresh), Settings (theme segmented control, dynamic color, reminder slider + Simpan, notification permission flow, consent + remember toggle), offline banner, and 48dp/accessible components. `MainActivity` reads `EXTRA_DESTINATION` and handles `onNewIntent`; bottom tabs use save/restore state.
- Device smoke on `TOGQ9PRWPVGMDIL7` (final APK): cold launch `id.eelmoo.app/.MainActivity`; screenshot `/tmp/eelmoo-shell.png`; dark default confirmed by pixels `background (0,0,0)`, `surface (28,28,30)`. UI dumps `/tmp/eelmoo-shell.xml` (Beranda, 4 tab labels) and `/tmp/eelmoo-settings.xml` (Settings + theme/notifications/credentials). Navigated Beranda → Jadwal → Portal → Akademik → Beranda → Settings; expected Indonesian copy, no crash buffer entries. Cold launch with `--es eelmoo_destination portal` opened Portal; single-top re-delivery with `eelmoo_destination akademik` switched to Akademik via `onNewIntent`; crash buffer empty.
- Offline banner caveat: device was online during smoke (`Active default network: 104`), so the live banner did not appear and no network settings were changed. `OfflineBannerTest` verifies the exact copy `"Mode Offline — menampilkan data tersimpan"` when visible and absence when hidden; `BerandaViewModelTest` verifies `offline == true` from connectivity.
- Remaining risk: Jadwal/Portal/Akademik are placeholders until Tasks 9–11; profile prompt routes to Akademik placeholder. Task 8 evidence recorded and marked complete pending Planner confirmation.

**Task 23A — dual-style foundation complete** (no commit/push; branch `worker/5-ui`; no Worker 1 screen edits).

- Added `VisualStyle { NEO_BRUTALISM, APPLE_LIKE }`; `SettingsProto.visual_style = 9`; `SettingsRepository.visualStyle` default/unknown -> `NEO_BRUTALISM`, `setVisualStyle`; `AppUiState`/root pass persisted style; `SettingsViewModel` exposes style and `setVisualStyle`.
- Added `EelmooDesignTokens(style, colors, type, spacing, radius, border, shadow)`, `LocalEelmooDesign`, `EelmooBorder`, `EelmooShadow`, `LocalEelmooColors` active-design compatibility alias, `EelmooDesigns`, Neo light/dark role tables incl. `onStatus`/`errorInk`, 2.dp borders, hard `drawBehind` shadows, 0–2.dp Neo radii, bundled static `SpaceGrotesk-{Regular,Medium,Bold}` + `SpaceMono-{Regular,Bold}` and OFL licenses (`assets/licenses/`). `EelmooTheme(style = APPLE_LIKE, mode, dynamicColor)` now builds style-aware Material color scheme/shapes/typography; dynamic color applies only to `APPLE_LIKE`.
- Exported pure `PortalThemeTokens.toCssVariables(design)` (and `toCssVariables(style, dark)`) for Worker 1 portal injection; includes style/theme, colors, border width, radii, shadow, font vars. No WebView/JS edits.
- Settings adds `Gaya tampilan` (`Neo-Brutalism` / `Apple-like`) before `Tema`; in Neo the dynamic-color switch is disabled with `Hanya untuk gaya Apple-like` while preserving the stored boolean. Updated owned components/Beranda/Settings/nav to `LocalEelmooDesign`; existing Worker 1 screens keep compiling via `LocalEelmooColors` alias until 23B.
- Tests: `SettingsRepositoryTest` default/persistence/unknown style; `SettingsViewModelTest` style persistence + stored dynamic-color preservation; `EelmooThemeTokensTest` four style×mode tokens + Portal CSS vars; updated fakes in `SettingsViewModelTest`, `PortalSyncViewModelTest`, `RemoteSyncRepositoryTest`. Full `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` -> `BUILD SUCCESSFUL`; **149 tests**, 0 failures/errors/skipped; lint **0 errors, 76 warnings** (`/tmp/eelmoo-task23a-final.log`).
- Device `TOGQ9PRWPVGMDIL7` (final APK installed, crash buffer empty): verified Neo dark/light and Apple dark/light on Beranda + Settings; Settings UI dump shows Neo style with `Warna dinamis` unchecked/disabled and `Hanya untuk gaya Apple-like`, Apple light has it checked/enabled. Screenshots: `design/eelmoo-ui-b/screens-task23a/{beranda,settings}-{neo-dark,neo-light,apple-dark,apple-light}.png`; center pixel samples: Neo dark `#1A1C20` / settings `#16171A`; Neo light `#FFFFFF` / settings `#F4F4F0`; Apple dark `#2C2C2E` / settings `#000000`; Apple light `#FFFFFF` / settings `#F2F2F7`. Display unchanged `1080x2400` / `420`; app left in Neo dark.
- Contract deviations/notes: `EelmooTheme` default style intentionally remains `APPLE_LIKE` for old callsites; app root explicitly passes persisted style (default Neo). Neo `radius.pill` is 2.dp (`card/button/modal 0.dp`, `segment 2.dp`); hard shadow is 4dp/4dp design-wide. `EelmooType`/`EelmooRadius`/`EelmooSpacing` remain Apple compatibility until 23B.

**Tasks 25A + 26A — shared foundations complete** (no commit/push; branch `worker/5-ui`; merged main `6e6386e`; no Worker 1 screen edits; no device use per instruction).

- **25A skeleton contract:** `LoadingState(isInitialLoading, isRefreshing, hasCachedContent)` with `shouldShowSkeleton = isInitialLoading && !isRefreshing && !hasCachedContent`, `loaded(hasContent)`, and `rememberSkeletonVisible(loading, delayMillis = 150L)` gate. `EelmooSkeleton` (token shape/color, reduced-motion via `ValueAnimator.areAnimatorsEnabled()`), `EelmooSkeletonList(modifier, label?, itemCount, itemSpacing?, itemContent(index))` with per-item slots and one `clearAndSetSemantics` accessibility label, `EelmooWebViewSkeleton(visible, modifier, label?)` non-interactive overlay. Added `loadingskeleton` strings (`Memuat data`, `Memuat halaman`). Wired initial-load skeleton to Beranda (`BerandaUiState.loading`, ViewModel loaded gate) and Settings (`SettingsUiState.loading`, ViewModel loaded gate); fast local Room/DataStore emissions are suppressed by the 150ms gate; cached/refresh states never show skeleton. `EelmooWebViewSkeleton` ready for Worker 1 Task 25B wiring.
- **26A debug log:** `core/debug/DebugLog.kt`: singleton thread-safe synchronized ring max 200, immutable `StateFlow<List<DebugLogEntry>>`, `record(category, message)`, `clear()`; always records while process alive; `DebugLogRedactor` strips URL userinfo/query/fragment, credentials/tokens/captcha/Bearer, HTML payloads, truncates messages to 500 chars. `SettingsProto.developer_mode = 10` (default false); `SettingsRepository.developerMode`/`setDeveloperMode`; updated all SettingsRepository fakes. Settings adds `Pengembang` section: `Mode pengembang` switch; when on shows version/SDK/device/style+theme and `Lihat log debug` + `Bersihkan log`; `SettingsViewModel.clearDebugLog()` uses feedback; `DeveloperLogScreen` route `EelmooRoutes.DEVELOPER_LOG = "pengaturan/log-debug"` with timestamp/category/message list, copy via Android clipboard, clear, empty state, back navigation. No persistence, logcat, or network.
- Tests: `DebugLogTest` 6 (ring/order/clear/URL/credentials/captcha/Bearer/HTML/truncate), `LoadingStateTest` 2, `EelmooSkeletonTest` 2 (single list label, hidden WebView skeleton), `DeveloperLogScreenTest` 1 (redacted entry + clear), SettingsRepository default/persistence/unknown + developerMode, SettingsViewModel style/developer/clear tests, Beranda loading test; all fakes updated. Full `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` (ANDROID_HOME=/home/frank/Android/Sdk) -> `BUILD SUCCESSFUL`; **163 tests**, 0 failures/errors/skipped; lint **0 errors, 76 warnings** (`/tmp/eelmoo-task2526a-full.log`).
- Remaining: Worker 1 Task 25B/26B instrumentation and portal/screen wiring; no device smoke run for this foundation pass.

**Phase 6 Tasks 29 + 31 — token semantics, Figma parity, onboarding, nav motion complete** (branch `worker/6-ui`; no commit/push; no device use per instruction; no Worker 1 screen/assets edits).

- **Task 29:** Added explicit `EelmooColors.accentText` (Apple = existing accent; Neo light `#0D0D0D`; Neo dark `#D9E88A`) to all constructors and dynamic Apple mapping. `PortalThemeTokens` now emits `--eelmoo-accent` = `accentText` plus `--eelmoo-accent-text` (fills remain `--eelmoo-accent-fill`; Worker 1 CSS keeps its own fallback). Migrated shared components and owned screens to `accentText` for text/icons and `accentFill`/`onAccent` for fills; replaced Neo-light unreadable green/orange text with `ink`/`errorInk`; no hard-coded UI colors in owned components.
- **Shared contracts:** `EelmooLargeTitle(title, eyebrow = null, subtitle = null, modifier, trailing)` (Neo uppercases eyebrow/title; optional `eyebrow` preserves existing callers) and `EelmooPushedHeader(..., eyebrow = null, trailing)`; Neo button labels uppercase, segmented control/select/field/dialog use borders/hard shadows, `EelmooSegmentedControl` gets hard shadow. Exported `MotionTokens` (`FAST_MS=140`, `STANDARD_MS=220`, `SLOW_MS=300`, `StandardEasing`, `ExitEasing`) and `isReducedMotion()`/`rememberReducedMotion()`.
- **Task 31 onboarding:** `SettingsProto.onboarding_seen = 11` (default false), `SettingsRepository.onboardingSeen`/`setOnboardingSeen`, updated all fakes; `AppUiState` exposes `onboardingSeen` + `onboardingResolved`; `EelmooApp` gates shell behind resolved onboarding; `AppViewModel.completeOnboarding()` persists true. New `ui/onboarding/OnboardingScreen.kt`: 4 pages with Dhiar Harianto creator, repo link `https://github.com/Alfar0nt/Eelmoo` via URI handler, disclaimer, `Lewati`/`Lanjut`/`Mulai`. Settings data unchanged otherwise.
- **Nav motion:** `EelmooNav` uses `MotionTokens` + `rememberReducedMotion()` for `NavHost` enter/exit/pop transitions and `AnimatedVisibility` bottom bar (fade+slide/shrink; `EnterTransition.None`/`ExitTransition.None` when reduced motion).
- **Owned screen migration:** Academic/AcademicHistory/Roadmap/Archive/Wizard/Announcements/Updates/Beranda/Settings migrated from direct `EelmooType`/`EelmooSpacing`/`EelmooRadius` to `LocalEelmooDesign`; owned headers add Neo eyebrows (`Beranda`, `Settings`, `Academic`, `AcademicHistory`, `Roadmap`, `Archive`, `Wizard`); dialogs/surfaces retain tokens and hard shadows.
- **Tests:** Added `EelmooLargeTitleTest` 2 (Neo uppercase / Apple case), `MotionTokensTest` 1, `OnboardingScreenTest` 2 (skip + pager/creator/repo/Mulai), `EelmooThemeTokensTest` accentText/CSS assertions, `SettingsRepositoryTest` onboarding default/persist. Updated `DeveloperLogScreenTest` for Neo uppercase clear label. Full `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` (`ANDROID_HOME=/home/frank/Android/Sdk`) -> `BUILD SUCCESSFUL`; **173 tests**, 0 failures/errors/skipped; lint **0 errors, 76 warnings** (`/tmp/eelmoo-task2931-final2.log`).
- **Remaining:** Worker 1 portal CSS fallback/accent roles and Worker 1-owned screen token migration (if any) remain with Worker 1; no device smoke on `TOGQ9PRWPVGMDIL7` for this pass.

## Planner

- [x] Create worktrees and confirm worker blocks
- [x] Review/merge Worker 1 tasks
- [x] Review/merge Worker 2 tasks after gates
- [x] Write `docs/spike-0-ilmu2-sso.md`
- [ ] Run live Playwright MCP checks against fresh isolated Brave session
- [x] Final build/lint/device verification and README updates
- [x] Do not push without explicit user instruction (user requested no push pending manual review)

**Phase 2 final status (2026-12-31):** Tasks 12–16 complete and merged locally. Integrated `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` → `BUILD SUCCESSFUL`; 118 tests, 0 failures/errors; lint 0 errors. Final APK installed on `TOGQ9PRWPVGMDIL7`; device smoke verified avatar `Buka profil Sari Uji` and tabs Beranda/Jadwal/Portal/Akademik; crash buffer has 0 `id.eelmoo` entries; display 1080x2400/density 420. Remaining verification gaps: live authenticated Ilmu2/SIAMIK extraction, Moodle multi-tab prompt, and remote GitHub JSON fixtures. Task 17 help/guide remains deferred. No push.

**Notes:** Initial local commit `de57c985be`; GitHub remote `Alfar0nt/Eelmoo`; device `TOGQ9PRWPVGMDIL7` connected via Windows ADB.

**2026-12-31 manual review / Phase 2 planning:** User reviewed V1 on device and requested (documented in `docs/superpowers/specs/2026-12-30-eelmoo-design.md` §12 and `.ai/IMPLEMENTATION-PLAN.md` Phase 2):
1. Apply approved B design tokens consistently across every screen (currently too generic).
2. SIAMIK tab should default to `login2023.asp` when no session exists and fix the black login page rendering.
3. Make SIAMIK KRS sync the primary KRS import path; PDF/image upload secondary; manual edit last.
4. Move profile entry to a round top-right avatar on all four main tabs.
5. Confirm GitHub remote `https://github.com/Alfar0nt/Eelmoo.git`.

**CAPTCHA note:** User asked about reading/autofilling the HTML CAPTCHA text automatically. Recorded as a note only; **not implemented** because it conflicts with the locked no-CAPTCHA-automation rule. Current autofill remains NPM/password only, human CAPTCHA, no auto-submit. No code changed during this documentation pass.

**Deferred help/guide:** User requested an in-app help/guide (e.g. `?`/Bantuan) later, after all Phase 2 work is complete. Planned as Task 17 in `.ai/IMPLEMENTATION-PLAN.md`; no code changes now. Placement and one-help-center vs contextual help remain open.

**Phase 4 planning (2026-12-31):** User confirmed: global snackbar feedback; SIAMIK core sync first (profile, KRS, presensi, transkrip/KHS derived); KRS and profile still require confirmation; synced presensi/transkrip stored + displayed; Portal SIAMIK primary sync with Profile/KRS Import shortcuts; Ilmu2 empty state must distinguish auth-required vs empty and must not offer start-new-semester. Planned Tasks 18–22 in `.ai/IMPLEMENTATION-PLAN.md` and design §13. No code changed yet.

**Phase 4 implementation complete (2026-12-31, local only, no push):**
- Task 18: `FeedbackBus` + root `FeedbackHost` snackbar (dark/Terang, success/error, retry/dismiss) wired to shared screens and Worker 1-owned profile/KRS/schedule/portal/semester actions.
- Task 19: single `Sinkronkan SIAMIK` flow fetches profile + KRS + presensi + transkrip from authenticated `main2.asp`; Room v2 (`siamik_transcript`, `siamik_presensi`) with migration; KRS and profile still require confirmation; sync result dialog routes to confirmation/shortcuts.
- Task 20: Ilmu2 distinguishes `AUTH_REQUIRED`, `EMPTY`, `SYNCED`; Portal no longer offers `Mulai semester baru` on empty courses; login/reload actions shown.
- Task 21: `Riwayat Akademik` read-only screen (KHS/Transkrip/Presensi) + Akademik summary cards (IPK, total SKS, average attendance).
- Verification: `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` → `BUILD SUCCESSFUL`; 141 unit tests, 0 failures/errors; lint 0 errors. Device `TOGQ9PRWPVGMDIL7`: Ilmu2 empty state without rollover CTA; SIAMIK auth-required path; seeded Room history showed IPK 3,59 / 8 SKS / 96,2% and KHS/Transkrip/Presensi; seeded rows removed after smoke; crash buffer 0 `id.eelmoo` entries. Live authenticated SIAMIK extraction was not re-run after WebView cookies were cleared; parser/page shapes verified via Playwright and unit fixtures. No push.

**Phase 5 implementation complete (2026-12-31, local only, no push):**
- Task 23A/23B: dual-style design system and all screens migrated; 4 style×mode combinations; fonts bundled.
- Task 24: SIAMIK/Ilmu2 Neo-Brutalism CSS assets driven by `PortalThemeTokens`, root style/mode/login classes, live re-injection on theme change without reload/logout; safe-origin notice above WebView; origin guard/autofill/CAPTCHA/multi-tab guard preserved.
- Task 25: skeleton foundation + Beranda/Settings/KRS loading + Portal WebView loading overlay; skeleton hidden on cached/offline content where applicable.
- Task 26: developer mode + in-app DebugLog; instrumentation for portal page/injection/autofill/sync/Ilmu2/remote fetch/settings changes; secret redaction in place.
- Verification: `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` → `BUILD SUCCESSFUL`; **165 tests, 0 failures/errors**; lint 0 errors; `node --check` both portal extract JS assets OK; APK installed and launched on `TOGQ9PRWPVGMDIL7` (MainActivity resumed, no fatal crash). Live authenticated WebView styling after cookie clear was not re-smoked; requires manual login.
- Commit: `76f2dd6` (portal/theme/skeleton/debug integration). No push.

**Phase 6 planning (2026-12-31):** User confirmed all-screens Figma Neo-Brutalism parity, Jadwal 5-day selector exactly as Figma (Sen–Jum), onboarding creator **Dhiar Harianto** + repo link, Portal compact-left selector, and autopilot execution. Planned Tasks 29–32. No code changed in this planning step; no push.

**Phase 6 implementation complete (2026-12-31, local only, no push):** Tasks 29–31 merged. Planner completed Task 30 after Worker 1 worktree migration failure (reset to stable commit, reimplemented profile comparator, portal compact/readability, schedule 5-day Figma layout, owned token migration). Integrated build/test/lint: BUILD SUCCESSFUL; 174 tests, 0 failures/errors; lint 0 errors. Device smoke: onboarding 4 pages/creator/disclaimer + once-only relaunch; schedule selector/cards/SKS; Portal compact selector/eyebrow; no crash. Worktrees `Eelmoo-wt-worker-1/2` and branches `worker/6-core`, `worker/6-ui` cleaned after merge. No push.

**Phase 7 implementation complete (2026-12-31, local only, no push):** Workers were dispatched but stalled on provider retries/previous context; Planner implemented Phase 7 directly after stopping them and cleaned `worker/7-core`/`worker/7-ui` worktrees/branches.
- Portal/Ilmu2: async course extraction (DOM poll + Moodle AJAX fallback), visible sync state/feedback, dismissible empty card, WebView background follows theme, removed safe-origin notice + origin eyebrow, selected tab readable in Apple light.
- Theme/Figma: Neo dark shadow `#0A0B0D`, light shadow `#0D0D0D`, dark onAccent `#12140A`; Beranda deadline card orange fill; Schedule ongoing accent + next-class secondary highlight; selected day text fixed.
- Onboarding/About: exact **Mahasigma** welcome copy, no em dash, creator `Dhiar Harianto · SIFO 25`, support copy, GitHub/Instagram/Saweria links, Settings “Tentang Eelmoo” screen, MIT `LICENSE`.
- Settings: notifications card before class reminder; slider disabled/muted when notifications off.
- Verification: `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug` → BUILD SUCCESSFUL; 174 tests, 0 failures/errors; lint 0 errors; `node --check app/src/main/assets/portal/ilmu2_extract.js` OK; APK installed and MainActivity resumed on `TOGQ9PRWPVGMDIL7`; crash buffer empty. Live authenticated Ilmu2 re-sync not repeated because WebView session was already active; extraction logic unit/syntax checked.

**Phase 8 implementation complete (2027-01-01, local):**
- Jadwal: toast error di atas layar; validasi bentrok jadwal (dialog Tetap tambah / Ubah jadwal); hari editor Sen–Jum; teks ruang 2 baris + ellipsis; `ScheduleValidationTest`.
- Portal: landing dua kartu (SIAMIK & Ilmu 2) dengan `Buka`/`Sinkronkan`/`Sinkronkan keduanya`; sync di latar tanpa membuka WebView; progress bar global + aksi `Buka` via toast bila pindah tab; dialog `Perlu login` lalu lanjut sync otomatis; `PortalViewModel` dipindah ke root.
- WebView: halaman login SIAMIK custom; skeleton native saat loading (WebView `INVISIBLE` selagi skeleton tampil); background mengikuti tema; sinyal selesai tugas Ilmu2 dari `Edit/Remove submission` vs `Add submission`.
- Home/copy/nav: `Jadwal Hari Ini` maks. 2 kelas + `Lihat semua`; `Lihat semua (n)` tugas di bawah list; label `Tugas`/`Login SIAMIK` (tanpa underscore); `< >` hanya pada item Jadwal di bottom nav saat aktif; `Arsip Semester` / `Hanya baca`; onboarding/about final (Mahasigma, MIT, creator Dhiar Harianto).
- Verification: `./gradlew :app:testDebugUnitTest :app:assembleDebug` → BUILD SUCCESSFUL, 182 tests, 0 failures; `lintDebug` 0 errors; device `TOGQ9PRWPVGMDIL7` smoke (Beranda Jadwal Hari Ini, bottom nav arrows, Portal landing + Perlu login dialog, WebView skeleton, sync progress bar, crash buffer kosong).
- Commits: `5446c36`, `8aaa973`, `1ee5535` (plus earlier Phase 6–7 commits). Pushed to `origin/main` after README/STATUS update; no release APK yet.
