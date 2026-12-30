# Eelmoo UI — Design Direction Options

Prototype round 2. Three Apple-influenced directions, each shown on **Beranda** and **Jadwal** at `390 × 844`. No Compose wiring.

The first prototype (`design/eelmoo-ui-prototype/`) used a dark sea-ink palette with teal and sand accents, small type, and card-heavy layouts; it read as generic. These directions follow Apple's foundations (grouped surfaces, large titles, restrained color, generous space, system typography, translucent/nav chrome where purposeful) while keeping Material 3 navigation/component behavior for Android.

## A — Kertas (light, iOS grouped)

| Role | Value |
|---|---|
| Background | `#F2F2F7` |
| Surface | `#FFFFFF` |
| Ink | `#1C1C1E` |
| Muted | `#6C6C70` |
| Accent | `#0A84FF` |
| Warning surface | `#FFF4E0` |

Light grouping on system-gray background; large title; white grouped cards without borders; full-width tab bar; blue accent used only for active tab, primary action, and key time/action text. Most conservative and closest to iOS Settings/Health.

Trade-off: light-first; dark counterpart is needed if selected.

## B — Malam (dark, Apple dark)

| Role | Value |
|---|---|
| Background | `#000000` |
| Surface | `#1C1C1E` |
| Elevated | `#2C2C2E` |
| Ink | `#F5F5F7` |
| Muted | `#A1A1A6` |
| Accent | `#FF9F0A` |
| Accent surface | `#3A2A12` |

True black ground, grouped surface panels, amber as the single warm accent. One grouped schedule panel instead of individual cards; tab bar sits on a surface layer with a hairline. Matches `HANDOFF.md` dark-default while avoiding the previous teal/sand combination.

Trade-off: amber is warm; need to verify deadline/error states stay distinct in implementation.

## C — Kaca (light, liquid-glass direction)

| Role | Value |
|---|---|
| Background | `#EDF1F8` |
| Surface | `#FFFFFF` |
| Ink | `#161A26` |
| Muted | `#667085` |
| Accent | `#5856D6` |
| Accent surface | `#E8E7FF` |

Cool mist background, one tinted indigo hero panel, floating capsule navigation, and a lighter editorial schedule. More expressive Apple-like material direction; uses translucency only for the floating nav in the eventual implementation.

Trade-off: least conventional; floating nav needs safe-area and scroll-under treatment in Compose.

## Recommendation

**B — Malam** as the primary direction because the app is dark-first by product requirement and the amber accent gives a clearer hierarchy than the old sea-glass palette. Pair with **A — Kertas** as the light-mode counterpart if B is selected.

## Files

- `eelmoo-ui-options.figcraft` — FigCraft source (3 pages, 6 frames)
- `screens/a-beranda.png`, `a-jadwal.png`
- `screens/b-beranda.png`, `b-jadwal.png`
- `screens/c-beranda.png`, `c-jadwal.png`

After a direction is chosen, expand it to all seven V1 screens (Beranda, Jadwal, Portal, Akademik, KRS Import, Semester Wizard, Settings/Consent) before any UI implementation.
