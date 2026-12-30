# Spike 0 — Ilmu2 Google SSO in Android WebView

Date: 2026-12-30
Device: Xiaomi `fleur` (`TOGQ9PRWPVGMDIL7`), Android 16 / API 36.

## Result

**Selected path: Experiment 1 — Android `WebView` with the default Android WebView UA.**
Google SSO completed inside the app WebView without `403: disallowed_useragent`. CAS, Chrome-like UA override, and Chrome Custom Tabs fallback were not needed.

## Evidence

- URL: `https://ilmu2.upnjatim.ac.id/login/index.php` → authenticated landing `https://ilmu2.upnjatim.ac.id/my/courses.php`
- Page title: `My courses | Ilmu 2`
- Last error: none; no `onReceivedHttpError`.
- Console: Moodle session-timeout warning only (`Starting Moodle session timeout warning.`).
- No credentials or cookies logged.

```text
12-30 20:07:40.133 EelmooSpike0: spike-start url=https://ilmu2.upnjatim.ac.id/login/index.php
12-30 20:07:47.076 EelmooSpike0: page-finish url=https://ilmu2.upnjatim.ac.id/login/index.php title=Log in to the site | Ilmu 2
12-30 20:10:34.148 EelmooSpike0: page-start url=https://ilmu2.upnjatim.ac.id/my/courses.php
12-30 20:10:34.399 EelmooSpike0: page-finish url=https://ilmu2.upnjatim.ac.id/my/courses.php title=My courses | Ilmu 2
```

## Follow-up note

User reports that opening Ilmu2 in a second tab/session on the same device triggers Moodle's "already logged in" prompt, where pressing **Logout** ends the session and **Cancel** keeps it. Portal task must auto-dismiss this prompt by choosing Cancel/keep-session whenever the prompt is detected, never Logout. Implement conservatively in Task 10 and verify on device.

## Consequences for the app

- Portal tab can host Ilmu2 directly in `WebView`; Custom Tabs fallback remains available only as a runtime fallback, not the primary path.
- Strict origin guard still applies to CSS/JS injection and the read-only bridge.
- Debug `Spike0Activity` stays debug-only; release manifest does not include it.
