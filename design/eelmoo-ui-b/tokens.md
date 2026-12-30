# Eelmoo UI — Direction B Tokens

Reference for Compose implementation. Values are dp unless noted; 1x design frame is `390 × 844`.

## Color roles

| Role | Dark (Malam) | Light (Terang) | Use |
|---|---|---|---|
| `background` | `#000000` | `#F2F2F7` | App/page ground |
| `surface` | `#1C1C1E` | `#FFFFFF` | Grouped cards, panels, tab bar |
| `elevated` | `#2C2C2E` | `#FFFFFF` | Secondary buttons, avatar fill, segmented active |
| `separator` | `#38383A` | `#D1D1D6` | Inset hairlines |
| `ink` | `#F5F5F7` | `#1C1C1E` | Primary text/icons |
| `muted` | `#A1A1A6` | `#6C6C70` | Secondary text/icons |
| `accent` | `#FF9F0A` | `#AD5F00` | Text/icon accent; active tab; links |
| `accentFill` | `#FF9F0A` | `#FF9F0A` | Primary button fill; selected day circle |
| `onAccent` | `#1C1C1E` | `#1C1C1E` | Text/icon on `accentFill` |
| `accentSurface` | `#3A2A12` | `#FFF1DB` | Offline banner, pills, consent panel |
| `accentInk` | `#FFB340` | `#8A4B00` | Text on `accentSurface` |
| `success` | `#30D158` | `#248A3D` | Active session/status |
| `error` | `#FF453A` | `#D70015` | Reserved for errors/overdue destructive text |
| `check` | `#636366` | `#C7C7CC` | Unchecked circle/control stroke |
| `toggleOff` | `#3A3A3C` | `#D1D1D6` | Toggle track off |
| `knob` | `#FFFFFF` | `#FFFFFF` | Toggle knob |
| `navLine` | `#38383A` | `#D1D1D6` | Tab bar hairline |
| `homeIndicator` | `#636366` | `#C7C7CC` | Gesture indicator |
| `segmentBg` | `#1C1C1E` | `#E5E5EA` | Segmented control track |
| `segmentActive` | `#2C2C2E` | `#FFFFFF` | Segmented control thumb |

Dynamic color on Android 12+ may replace `accent`, `accentFill`, and `accentSurface`; keep `background`, `surface`, `ink`, `muted`, separators, and error/success roles stable.

## Typography

Family: **Roboto** — Android's system font, per `apple-design` §15 ("default to the platform's system font"). No bundled display face. Use Dynamic Type / `sp`, not fixed px; allow layout to grow with font scale.

| Token | Size / line-height / tracking | Weight | Use |
|---|---|---|---|
| `largeTitle` | `34 / 105% / -0.7` | Bold | Screen titles |
| `bigTime` | `40 / 100% / -1.0` | Bold | Next-class start time |
| `title` | `20 / 120% / -0.3` | Bold | Section/row titles, modals |
| `headline` | `17 / 120% / -0.2` | Bold/Medium | Card headlines, list titles |
| `body` | `15 / 130% / 0` | Regular/Medium | Body copy, values |
| `callout` | `14 / 125% / 0` | Regular/Medium | Dense secondary copy |
| `subhead` | `13 / 125% / 0` | Regular/Medium | Metadata, captions |
| `micro` | `11–11.5 / 120% / 0` | Medium | Badges, tab labels |

Rules: tighten large headings; keep body tracking at `0`; build hierarchy from size + weight + leading together. No all-caps eyebrow labels; use sentence/title case.

## Spacing and shape

| Token | Value | Use |
|---|---|---|
| `screenMargin` | `20` | Left/right content edge |
| `sectionGap` | `24–32` | Between content groups |
| `cardPadding` | `18–20` | Inside grouped surfaces |
| `rowGap` | `12–16` | Between stacked lines |
| `touchTarget` | `44–48` min | Buttons, rows, tabs |
| `radiusCard` | `20–22` | Standard grouped surfaces |
| `radiusModal` | `28` | Alert/sheet surfaces |
| `radiusButton` | `14` | Primary/secondary buttons |
| `radiusPill` | `height / 2` | Status pills, badges |
| `radiusSegment` | `12` | Segmented control track |
| `iconStroke` | `1.8–2.0` | Outline icons |

Layout skeleton: status bar `~44` → large title block `~88` → content. Bottom tab bar occupies `764–844`; detail screens use a `56` pushed header with back chevron and optional trailing action.

## Motion and interaction notes (Apple design)

Visual reference only; implement with Compose/Android motion when UI work starts:

- Press feedback on touch-down (`scale 0.97`, `100ms ease-out`), not on release.
- Default UI springs critically damped (`damping 1.0`, response `0.3–0.4`); reserve bounce for momentum-driven gestures.
- Bottom sheets/segmented thumb: spring from current value; support interrupt/re-target.
- Keep spatial paths symmetric (slide in from right → dismiss right; sheets rise/drop from bottom).
- Respect system "Reduce motion" → opacity cross-fade, no overshoot; "Remove animations" → static.
- Translucency is optional for bottom bars only if content scrolls under them; otherwise use solid `surface` + `navLine`.
- One accent per state; do not add a second brand hue. Error/success only where meaningful.

## Component inventory

- Bottom tab bar (4 tabs, active accent + medium label)
- Large-title header (title + subtitle + optional avatar/action)
- Pushed header (back chevron + title + optional trailing action)
- Grouped card / list panel with inset separators
- Status pill (`Baru`, `Aktif`, `Berlangsung`, `3 SKS`)
- Primary button (`accentFill` + `onAccent`), secondary button (`elevated` + accent/muted text)
- Segmented control (`Ilmu2 | SIAMIK`, theme `Gelap | Terang | Sistem`)
- Toggle (50×30 track, 26 knob)
- Checkbox/circle check (22dp target row, 44dp touch target)
- Offline banner (accentSurface, 6dp dot, 13sp medium)
- Announcement modal (centered card, scrim `#000000` at 68%, `Nanti` + primary)
- Empty state (`Jadwal belum diatur`, `Belum diisi`, `Belum diatur`) with a clear action
- Inline form row (label 12.5 muted, value 17 medium, chevron)
