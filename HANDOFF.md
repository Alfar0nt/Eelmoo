# AGENTS.md — Eelmoo (UPNVJT Campus LMS & Academic Companion)

## 1. Project Identity & Mission
- **Project Name:** Eelmoo
- **Tagline:** Pendamping akademik offline-first untuk mahasiswa UPNVJT (Ilmu2 & SIAMIK).
- **Target Campus:** Universitas Pembangunan Nasional "Veteran" Jawa Timur (UPNVJT) — **hardcoded** in V1 (no multi-campus abstraction).
- **Language:** 100% **Bahasa Indonesia** across all UI copy, dialogs, notifications, widgets, and error states.
- **Operating Model:** **Zero-backend / Local-first.** No custom server stores student credentials, cookies, or academic data. All app updates, admin announcements, and *prodi* roadmaps are pulled from static JSON files hosted on GitHub (placeholder URLs until repo is created).
- **Platform:** Android Native first (future iOS/KMP deferred).

---

## 2. Locked Technical Stack
| Layer | Decision | Notes |
|---|---|---|
| Language & UI | **Kotlin + Jetpack Compose + Material 3** | Dark mode **default**, toggleable Light mode (`System` optional). Dynamic color supported. |
| Min / Target SDK | **`minSdk = 26` (Android 8.0+)** | Lightweight, avoids legacy pre-Oreo notification channel workarounds, supports modern Compose, Glance, Tink, and ML Kit. |
| Local Database | **Room (SQLite)** | Single source of truth for schedule, deadlines, announcements, and academic roadmap. |
| Secure Storage | **Google Tink + Jetpack DataStore (Proto)** | **DO NOT** use deprecated `EncryptedSharedPreferences`. Encrypt SIAMIK NPM/password with Tink backed by Android Keystore. |
| Background Work | **WorkManager** | Periodic deadline/overdue alerts, daily class reminders, and daily GitHub JSON checks. |
| Home Widget | **Jetpack Glance** | Shows today's next class (room, time, lecturer) and nearest upcoming/overdue deadline. |
| Web Integration | **Android `WebView` + Custom CSS/JS** | Includes **Chrome Custom Tabs fallback** if Google SSO blocks embedded WebView (`403: disallowed_useragent`). |
| KRS Parsing | **100% Offline** | `PdfRenderer` / PDF text extraction + **Google ML Kit Text Recognition** (on-device) for **both PDF and Image/Screenshot** inputs, plus regex/heuristic parser + manual edit screen. |
| Distribution | **GitHub Releases + F-Droid compatible** | No proprietary GMS-only lock-in where avoidable (use on-device bundled ML Kit model or clean fallback). |

---

## 3. Hardcoded Campus Origins & Security Rules
- **Ilmu2 (Moodle):** `https://ilmu2.upnjatim.ac.id` *(verify exact active path during Spike 0)*
- **SIAMIK:** `https://siamik.upnjatim.ac.id` *(verify exact login path during Spike 0)*
- **Strict Origin Guard (Non-Negotiable):**
  - Inject custom CSS/JS **only** when `Uri.parse(url)` uses `https` and matches the exact allowlisted host.
  - Inject SIAMIK NPM/password autofill **only** on the exact SIAMIK login URL—never on redirects or external SSO pages.
- **No Biometric Prompt in V1:** User explicitly opted out of `BiometricPrompt`.
- **No CAPTCHA Bypass:** Never implement OCR or automated solving for SIAMIK's random CAPTCHA. Autofill **only** NPM + password, keep auto-submit **OFF**, and focus the CAPTCHA input field.
- **Safe JS Injection:** Always JSON-escape credential strings before passing them to `evaluateJavascript(...)`, dispatch `input` and `change` events after setting `.value`, and guard with a per-page-load nonce so re-renders never overwrite user edits.
- **Pre-Login / Autofill Consent Dialog:**
  - Before the user opens Ilmu2/SIAMIK login or enables "Ingat NPM & Password", display a clear Indonesian pop-up notice explaining local-only encrypted storage (no data sent to developer servers) and risks of device access.
  - Include a **"Jangan tampilkan lagi"** checkbox persisted in DataStore.

---

## 4. V1 Scope (Must-Have) vs. V2 Backlog

### V1 — Build Now
1. **Spike 0 — Ilmu2 Google SSO Test:**
   - Minimal WebView test targeting Ilmu2 login.
   - If Google returns `403: disallowed_useragent`, route initial SSO via **Chrome Custom Tabs** and document exact fallback behavior before polishing CSS.
2. **Offline-First App Shell & Theme:**
   - Instant startup from Room (zero spinner blocking on network).
   - Connectivity check on launch: if offline, show subtle banner (*"Mode Offline — menampilkan data tersimpan"*) and keep all local features usable.
   - Bottom navigation (4 tabs): **Beranda** (next class, deadlines, announcements), **Jadwal** (KRS calendar), **Portal** (Ilmu2 & SIAMIK WebViews), **Akademik** (Magang/PKL/KKN roadmap & settings).
3. **Portal WebView Tabs (Ilmu2 & SIAMIK):**
   - Custom CSS/JS injection to hide desktop clutter, enlarge tap targets, and apply clean dark/light theme matching Material 3.
   - Opt-in SIAMIK NPM + password autofill (Tink + DataStore), human-entered CAPTCHA.
   - Consent pop-up with "Jangan tampilkan lagi".
   - Minimal `@JavascriptInterface` bridge (read-only DOM extraction on Ilmu2 dashboard/assignment pages to sync deadlines locally into Room).
4. **Offline KRS Upload & Parser (PDF + Image):**
   - Accept PDF files and gallery screenshots/images.
   - Extract `{ course_name, day, start_time, end_time, room, lecturer, sks }` offline.
   - **Mandatory editable confirmation screen** before saving to Room so users can fix any OCR typos once.
5. **Local Notifications (`WorkManager`):**
   - Daily class reminder (configurable offset, e.g., 15–30 minutes before class).
   - Assignment deadline reminder & overdue alert (from Room).
   - Notification channel setup (Android 8.0+ / API 26+).
6. **Home-Screen Widget (`Glance`):**
   - Compact + medium layouts showing next class today and nearest deadline/overdue item.
7. **Zero-Backend Updates & Admin Announcements:**
   - Poll static GitHub JSON placeholders once daily (and on manual pull-to-refresh):
     - `updates.json` (version check + changelog + APK link)
     - `announcements.json` (developer/admin broadcast: maintenance, news, campus alerts; compare `id` against `last_seen_announcement_id` in Room and push a local notification for new items)
     - `academic_roadmap.json` (versioned per-*prodi* & semester info for Magang, PKL, KKN)

### V2 — Out of Scope for V1 (Do Not Build Yet)
- AI chatbot integration (local/BYO API).
- Submission & attendance screenshot proof vault.
- Post-login SIAMIK KHS/IPS DOM snapshot viewer.
- "Silent Gap" detector (KRS vs. Ilmu2 course diff).
- Cross-platform / iOS / KMP port.

---

## 5. Static GitHub JSON Contracts (Placeholders)
Replace `PLACEHOLDER_OWNER/PLACEHOLDER_REPO` with the real GitHub repository before release.

```kotlin
object RemoteConfig {
    const val BASE_URL = "[https://raw.githubusercontent.com/PLACEHOLDER_OWNER/PLACEHOLDER_REPO/main/data](https://raw.githubusercontent.com/PLACEHOLDER_OWNER/PLACEHOLDER_REPO/main/data)"
    const val UPDATES_URL = "$BASE_URL/updates.json"
    const val ANNOUNCEMENTS_URL = "$BASE_URL/announcements.json"
    const val ROADMAP_URL = "$BASE_URL/academic_roadmap.json"
}