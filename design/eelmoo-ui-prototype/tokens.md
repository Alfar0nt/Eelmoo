# Eelmoo UI Prototype — Tokens

Direction: **Pesisir Malam** — a calm, dark-first academic companion built from deep sea-ink surfaces, sea-glass primary, and sand tertiary. Tonal Material 3 hierarchy; one strong time-and-deadline focus on Beranda; no decorative gradients, no glass, no hard shadows.

## Color roles

### Dark scheme (default)

| Role | Value |
|---|---|
| `surface` / background | `#0B1519` |
| `surface-container-low` | `#101D22` |
| `surface-container` | `#142329` |
| `surface-container-high` | `#1A2E35` |
| `surface-container-highest` | `#223A42` |
| `primary` | `#8AD8C7` |
| `on-primary` | `#06201B` |
| `primary-container` | `#103B34` |
| `on-primary-container` | `#C0F5EA` |
| `secondary` | `#B7CED2` |
| `secondary-container` | `#20383F` |
| `on-secondary-container` | `#D7EAEE` |
| `tertiary` | `#F2BE8E` |
| `on-tertiary` | `#2A1707` |
| `tertiary-container` | `#3A2A18` |
| `error` | `#FFB4AB` |
| `error-container` | `#4B1F1F` |
| `success` | `#9BD8A8` |
| `on-surface` | `#E6F1F0` |
| `on-surface-variant` | `#A5B8BA` |
| `outline` | `#40575D` |
| `outline-variant` | `#223940` |
| offline/warning surface | `#312618` |
| offline/warning outline | `#5A4326` |
| scrim | `#000000` at 55–58% |

### Light fallback (for Task 7 implementation, not exported)

| Role | Value |
|---|---|
| `surface` | `#F3F8F7` |
| `surface-container` | `#E7EFED` |
| `surface-container-high` | `#DCE7E4` |
| `primary` | `#006B5E` |
| `on-primary` | `#FFFFFF` |
| `primary-container` | `#B8F2E6` |
| `on-primary-container` | `#00201B` |
| `tertiary` | `#8A4F00` |
| `error` | `#BA1A1A` |
| `on-surface` | `#10201F` |
| `outline` | `#6F7977` |
| `outline-variant` | `#C0C9C7` |

Dynamic color: Material You on Android 12+; these roles are the static fallback. Primary and tertiary are never used as large page backgrounds.

## Typography

Family: **Roboto** (Material 3 default; falls back to platform sans in FigCraft).

| Role | Size / line | Weight |
|---|---|---|
| Screen title | 27 / 32 | Bold |
| Hero time | 34 / 40 | Bold |
| Card title / semester numeral | 24–34 / 28–40 | Bold |
| Section heading | 15 / 20 | Bold |
| Body | 12.5–13 / 18 | Regular |
| Body small | 11–11.5 / 16 | Regular |
| Label | 10–10.5 / 14 | Medium |
| Micro / field label | 8.5–9.5 / 13 | Medium |
| Button | 10.5–12.5 / 16 | Medium |

No text below 8.5sp in production; supporting copy uses `on-surface-variant`, never pure grey.

## Spacing

Base unit 4. Screen horizontal margin 24. Card internal padding 16–20. Section separation 24–32. Tighter group gap 8–12. Bottom navigation 80 total (64 nav + 16 system inset). Touch targets 48dp minimum, including invisible hit padding around compact controls.

## Shape

| Element | Radius |
|---|---|
| Input / field | 10 |
| Button, chip, pill | 12–14 (pill = height/2) |
| Card | 18–20 |
| Hero card | 24–26 |
| Bottom sheet / dialog | 26 |
| Toggle track | full pill |

## Elevation and depth

Flat tonal surfaces with 1px `outline-variant` borders. No drop shadows on dark surfaces. Modal sheets use `surface-container-high`, a `scrim` layer, and a restrained top outline. Focus is expressed with tonal fill and label/weight, never color alone.

## Component inventory

- **Shell:** edge-to-edge status bar, 4-tab bottom navigation (Beranda, Jadwal, Portal, Akademik), gesture inset, offline banner `"Mode Offline — menampilkan data tersimpan"`.
- **Cards:** next-class hero with time rail and countdown chip; nearest-deadline card with `"Tandai selesai"`; announcement card with `"Baru"` badge; active-semester card with numeral ring; profile summary.
- **Schedule:** week strip with selected day, day timeline with status pills (`Selesai` / `Berlangsung` / `Berikutnya`), `"Jadwal belum diatur"` row, entry buttons `"Impor KRS"` and `"Tarik KRS dari SIAMIK"`.
- **Portal:** `Ilmu2 | SIAMIK` segmented control, slim URL toolbar, labelled WebView preview placeholder, primary `"Sinkronkan Ilmu2"`, SIAMIK KRS/profile actions, `"Ingat NPM & Password"` menu row.
- **Forms:** 48dp fields with micro labels, segmented theme/term controls, slider 5–60, switches, checkbox `"Jangan tampilkan lagi"`, bottom-sheet consent.
- **Semester:** 3-step progress indicator, target form, archive-only notice, post-wizard checklist, announcement bottom sheet with `"Nanti"` and `"Mulai Semester Baru"`.
- **Feedback:** inline summary banner, error field/row text, offline warning, status pills, scrim, modal sheet.

## Copy rules

All user-visible copy is Bahasa Indonesia. Keep exact contract strings: `"Mode Offline — menampilkan data tersimpan"`, `"Tandai selesai"`, `"Jadwal belum diatur"`, `"Mulai Semester Baru"`, `"Arsip Semester"`, `"Impor KRS"`, `"Tarik KRS dari SIAMIK"`, `"Sinkronkan Ilmu2"`, `"Ingat NPM & Password"`, `"Jangan tampilkan lagi"`, `"Nanti"`. No credentials or student data are shown beyond illustrative prototype data.
