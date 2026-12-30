# Eelmoo

Pendamping akademik offline-first untuk mahasiswa UPNVJT (Ilmu2 & SIAMIK).

**Status:** V1 implementation complete locally (Android native, Kotlin + Jetpack Compose + Material 3, `minSdk = 26`). GitHub remote: `https://github.com/Alfar0nt/Eelmoo`.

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
- Beranda, Jadwal, Portal, and Akademik tabs; dark default with Terang/System option and dynamic color.
- KRS import: PDF/image OCR confirmation, manual editing, SIAMIK extraction path, and Ilmu2 course pairing.
- Portal WebViews for Ilmu2 and SIAMIK with strict origin guard, consent dialog, NPM/password autofill (human-entered CAPTCHA), and read-only bridge extraction.
- Semester wizard/archive, announcement-triggered rollover action, update dialog, and roadmap view.
- Local notifications/WorkManager reminders and Glance home-screen widget.

## Static JSON data

The app polls static files from the `data/` directory on the repository `Alfar0nt/Eelmoo`:

- `data/updates.json` — app version, changelog, APK link
- `data/announcements.json` — announcements and optional `start_new_semester` action
- `data/academic_roadmap.json` — per-prodi semester roadmap

Remote config: `https://raw.githubusercontent.com/Alfar0nt/Eelmoo/main/data`.

## Next pass (post-V1 review)

See `docs/superpowers/specs/2026-12-30-eelmoo-design.md` §12 and `.ai/IMPLEMENTATION-PLAN.md` Phase 2:

1. Apply approved design tokens consistently across every screen (dark + Terang).
2. SIAMIK opens login page by default when no session exists; fix black login rendering.
3. Make SIAMIK KRS sync the primary import path; PDF/image secondary; manual edit last.
4. Move Profile entry to a round top-right avatar on all four main tabs.
5. Live authenticated verification, cleanup, and release prep.

CAPTCHA automation remains intentionally **not implemented** (NPM/password autofill only; human types CAPTCHA; no auto-submit).

## Security

- No backend stores credentials, cookies, or academic data.
- SIAMIK credentials are encrypted locally with Tink/Android Keystore and excluded from backup.
- CSS/JS injection and bridge payloads are limited to the exact allowlisted Ilmu2/SIAMIK HTTPS origins and paths.
- CAPTCHA is never solved automatically; autofill only fills NPM/password and focuses CAPTCHA.

## Design reference

Visual references live in `design/eelmoo-ui-b/` (dark default + Terang). They are design-only; app code is Jetpack Compose/Material 3.
