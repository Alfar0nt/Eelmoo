# Eelmoo

Pendamping akademik offline-first untuk mahasiswa UPNVJT (Ilmu2 & SIAMIK).

**Status:** V1 + Phase 2 review fixes complete locally (Android native, Kotlin + Jetpack Compose + Material 3, `minSdk = 26`). GitHub remote: `https://github.com/Alfar0nt/Eelmoo`. Not pushed pending manual review.

## Build & install

Requires the project-local JDK/Android toolchain used during development.

```bash
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Run checks:

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug
```

## Features (V1)

- Offline-first Room-backed schedule, deadlines, announcements, profile, and semester archive.
- Beranda, Jadwal, Portal, and Akademik tabs with approved B design tokens (Gelap default + Terang/System), initials avatar top-right on all four tabs, and dynamic color.
- KRS import priority: SIAMIK sync primary (`Tarik KRS dari SIAMIK` → Portal SIAMIK → editable confirmation), PDF/image OCR secondary, manual edit last.
- Portal WebViews for Ilmu2 and SIAMIK with strict origin guard, consent dialog, NPM/password autofill (human-entered CAPTCHA), and read-only bridge extraction.
- SIAMIK opens `login2023.asp` by default when no SIAMIK cookie exists; existing session opens `main2.asp`; login form is visible/legible in both themes.
- Semester wizard/archive, announcement-triggered rollover action, update dialog, and roadmap view.
- Local notifications/WorkManager reminders and Glance home-screen widget.

## Static JSON data

The app polls static files from the `data/` directory on the repository `Alfar0nt/Eelmoo`:

- `data/updates.json` — app version, changelog, APK link
- `data/announcements.json` — announcements and optional `start_new_semester` action
- `data/academic_roadmap.json` — per-prodi semester roadmap

Remote config: `https://raw.githubusercontent.com/Alfar0nt/Eelmoo/main/data`.

## Phase 2 review fixes (completed locally, 2026-12-31)

See `docs/superpowers/specs/2026-12-30-eelmoo-design.md` §12 and `.ai/IMPLEMENTATION-PLAN.md` Phase 2:

1. Design tokens applied consistently across every screen (dark + Terang).
2. SIAMIK opens login page by default when no session exists; black login rendering fixed.
3. SIAMIK KRS sync is the primary import path; PDF/image secondary; manual edit last.
4. Profile entry is an initials avatar in the top-right of all four main tabs; large Akademik profile card removed.
5. Integrated build/test/lint and device smoke completed locally; no push pending manual review.

**Phase 4 additions (2026-12-31):** global snackbar feedback; one `Sinkronkan SIAMIK` action (profile, KRS, presensi, transkrip; KHS/IPS/IPK derived); read-only `Riwayat Akademik` with Akademik summary cards; Ilmu2 auth-required vs empty states without start-new-semester suggestion. KRS/profile still require confirmation; CAPTCHA automation remains not implemented.

**Remaining verification / deferred:** live authenticated Ilmu2/SIAMIK extraction and Moodle multi-tab prompt require a real logged-in session; remote GitHub JSON fixtures are still placeholders. In-app help/guide is deferred as Task 17 (planning only).

CAPTCHA automation remains intentionally **not implemented** (NPM/password autofill only; human types CAPTCHA; no auto-submit).

## Security

- No backend stores credentials, cookies, or academic data.
- SIAMIK credentials are encrypted locally with Tink/Android Keystore and excluded from backup.
- CSS/JS injection and bridge payloads are limited to the exact allowlisted Ilmu2/SIAMIK HTTPS origins and paths.
- CAPTCHA is never solved automatically; autofill only fills NPM/password and focuses CAPTCHA.

## Design reference

Visual references live in `design/eelmoo-ui-b/` (dark default + Terang). They are design-only; app code is Jetpack Compose/Material 3.

**Phase 5 additions (2026-12-31):** dual visual style (Neo-Brutalism default + Apple-like) × dark/light, bundled Space Grotesk/Space Mono fonts; Neo-Brutalism WebView skins for SIAMIK and Ilmu2 with variable-driven theme switching and native safe-origin notice; WebView loading skeleton overlay; global feedback already in place; developer mode with in-app debug log instrumentation for portal, SIAMIK sync, Ilmu2 sync, remote refresh, and settings changes.

**Phase 6 additions (2026-12-31):** all screens migrated to `LocalEelmooDesign` tokens with Neo-Brutalism headers/cards; accessible `accentText` role fixes light-mode schedule/portal readability and dark selected Portal tab; compact-left Portal SIAMIK/Ilmu2 selector; Jadwal now uses the Figma 5-day selector (Sen–Jum) and card layout; once-only 4-page onboarding credits **Dhiar Harianto** and links `https://github.com/Alfar0nt/Eelmoo`; profile draft comparison ignores case/extra whitespace and clears after save; bottom bar/nav transitions coordinated through `MotionTokens`.
