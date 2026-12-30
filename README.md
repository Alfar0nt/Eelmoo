# Eelmoo

Pendamping akademik offline-first untuk mahasiswa UPNVJT (Ilmu2 & SIAMIK).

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

## Static JSON data

The app polls static files from the `data/` directory on the repository:

- `data/updates.json` — app version, changelog, APK link
- `data/announcements.json` — announcements and optional `start_new_semester` action
- `data/academic_roadmap.json` — per-prodi semester roadmap

Update `RemoteConfig.BASE_URL` when the repository owner/repo changes.

## Security

- No backend stores credentials, cookies, or academic data.
- SIAMIK credentials are encrypted locally with Tink/Android Keystore and excluded from backup.
- CSS/JS injection and bridge payloads are limited to the exact allowlisted Ilmu2/SIAMIK HTTPS origins and paths.
- CAPTCHA is never solved automatically; autofill only fills NPM/password and focuses CAPTCHA.

## Design reference

Visual references live in `design/eelmoo-ui-b/` (dark default + Terang). They are design-only; app code is Jetpack Compose/Material 3.
