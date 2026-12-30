# Eelmoo Status

Planner writes task ordering and integration notes. Workers edit only their own block. Include exact commands, PASS/FAIL output summary, device serial, screenshots/log paths, and remaining risks.

## Worker 1

- [ ] Task 1 — Toolchain, Gradle scaffold, app manifest, seed data
- [ ] Task 2 — Room schema, repositories, import/sync preservation rules
- [ ] Task 3 — Proto DataStore settings and Tink credential storage
- [ ] Task 4 — KRS parser/OCR, lecturer extractor, course matcher
- [ ] Task 5 — Notification channels, reminders, WorkManager, Glance widget
- [ ] Task 6 — Remote JSON contracts, sync, updates/announcements/roadmap, daily work

**Notes:** (commands + results)

## Worker 2

- [x] Task 0 — FigCraft UI prototype (design gate, no wiring)
- [ ] Task 7 — Design system, theme, navigation shell, Beranda, settings, offline banner
- [ ] Task 8 — Spike 0: Ilmu2 Google SSO on real WebView
- [ ] Task 9 — Jadwal, weekly schedule editing, KRS import confirmation, pairing UI
- [ ] Task 10 — Portal WebView, origin guard, bridge, injection, autofill, extraction
- [ ] Task 11 — Akademik: profile, semester wizard/archive, announcements, updates, roadmap

**Notes:** Task 0 complete. FigCraft document: `design/eelmoo-ui-prototype/eelmoo-ui-prototype.figcraft` (7 pages, 390×844). Exports: `design/eelmoo-ui-prototype/screens/{beranda,jadwal,portal,akademik,krs-import,semester-wizard,consent}.png`. Tokens: `design/eelmoo-ui-prototype/tokens.md`. Direction: "Pesisir Malam" dark-first Material 3 — sea-ink surfaces, sea-glass primary, sand tertiary; tonal cards, 4-tab nav, timeline schedule, Portal WebView preview, 48dp fields, consent bottom sheet, Wizard announcement sheet. No Compose/wiring/credentials; no code files changed. Remaining risk: prototype uses illustrative data only; Portal consent dialog state is represented on the combined Settings/Consent screen, not as a second Portal frame.

## Planner

- [ ] Create worktrees and confirm worker blocks
- [ ] Review/merge Worker 1 tasks
- [ ] Review/merge Worker 2 tasks after gates
- [ ] Write `docs/spike-0-ilmu2-sso.md`
- [ ] Run live Playwright MCP checks against fresh isolated Brave session
- [ ] Final build/lint/device verification and README updates
- [ ] Do not push without explicit user instruction

**Notes:** Initial local commit `de57c985be`; GitHub remote `Alfar0nt/Eelmoo`; device `TOGQ9PRWPVGMDIL7` connected via Windows ADB.
