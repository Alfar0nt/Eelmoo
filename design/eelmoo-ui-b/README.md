# Eelmoo UI — Direction B (Malam + Terang)

Visual reference only. No Compose code, assets, ViewModels, or portal wiring.

Selected direction: **B — Malam**, expanded to **9 screens** in both **dark (default)** and **light (Terang)** themes. Each frame is `390 × 844` at 2x PNG export. The source is a single FigCraft document with two pages: `B — Malam` and `B — Terang`.

## Screens

| Screen | Dark | Light |
|---|---|---|
| Beranda | `screens/beranda.png` | `screens/beranda-terang.png` |
| Jadwal | `screens/jadwal.png` | `screens/jadwal-terang.png` |
| Portal | `screens/portal.png` | `screens/portal-terang.png` |
| Akademik | `screens/akademik.png` | `screens/akademik-terang.png` |
| Profil | `screens/profil.png` | `screens/profil-terang.png` |
| Impor KRS | `screens/krs-import.png` | `screens/krs-import-terang.png` |
| Semester Wizard | `screens/semester-wizard.png` | `screens/semester-wizard-terang.png` |
| Pengumuman (popup) | `screens/pengumuman.png` | `screens/pengumuman-terang.png` |
| Pengaturan & Izin | `screens/pengaturan-consent.png` | `screens/pengaturan-consent-terang.png` |

## Why this direction

- **Apple foundations, Android execution.** Grouped surfaces, large titles, one accent, clear hierarchy, and generous space follow `agents/skills/apple-design/SKILL.md`. The system font is Android's **Roboto**, per Apple's "default to the platform system font" rule; no decorative display face.
- **Dark-first, light-complete.** `HANDOFF.md` requires dark default. Dark uses true black ground (`#000000`) with `#1C1C1E` grouped surfaces and a single amber accent (`#FF9F0A`). Light uses system gray (`#F2F2F7`) with white grouped surfaces and a darker amber ink (`#AD5F00`) for contrast.
- **One accent, used sparingly.** Amber marks active navigation, primary actions, and time-critical status only. Destructive/error states will use the separate error token when implemented.
- **Fewer card edges.** Content is grouped into large rounded surfaces instead of small bordered tiles; separators are inset hairlines. Inner padding is `18–20`, outer margin `20`, section rhythm `24–30`.
- **Typography with size-specific tracking.** Large titles use negative tracking, body copy sits near zero, captions stay legible. No all-caps eyebrows; labels are sentence/title case.
- **Native-scroll references.** Beranda/Jadwal/Portal/Akademik keep a full-width bottom tab bar (`80dp` including safe area). Detail flows (Profil, Impor KRS, Semester Wizard, Pengaturan) use pushed headers without the tab bar.
- **No real credentials.** Sample data is illustrative: `Ahmad Rizky`, `21081010123`, `Informatika`, `Semester 5`.

## FigCraft source

- `eelmoo-ui-b.figcraft` — pages `B — Malam` and `B — Terang`, 9 frames each.
- `tokens.md` — color roles, type scale, spacing, radii, and motion notes for implementation.

The earlier rejected prototype (`design/eelmoo-ui-prototype/`) and direction options (`design/eelmoo-ui-options/`) remain for history only. Do not build from them.
