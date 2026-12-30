# AGENTS.md

## 1. Runtime & Environment (Windows 11 + WSL Debian)
- Operating system: **Windows 11 running WSL Debian**.
- Before running any Node.js, `npm`, or `npx` command, always check using `command -v node` and `command -v npm` and make sure they resolve to the **WSL Linux environment** (e.g., via `nvm` in WSL), **not** a Windows `fnm` / `/mnt/c/` shim that lacks a Linux `node` binary.
- **Brave Browser** is installed on the Windows host at `/mnt/c/Program Files/BraveSoftware/Brave-Browser/Application/brave.exe` and serves as the local browser engine for testing and debugging.
  - Always use **headless mode** and an **isolated/in-memory browser session** (`--headless --isolated`) so the user's active Brave desktop window on Windows 11 is never closed or disturbed.
  - From WSL, launch Brave directly with the Windows `.exe` path (interop). Do **not** set `--executablePath` on a WSL-launched MCP server: Puppeteer's `--remote-debugging-pipe` does not work across WSL interop (`Protocol error (Target.setDiscoverTargets): Target closed`). Instead launch Brave headless with `--remote-debugging-port=<port>` and a unique Windows `--user-data-dir` under `%TEMP%`, then connect the MCP server via `--browserUrl http://127.0.0.1:<port>` (WSL reaches the Windows loopback port).
  - The OMP wrapper `~/.omp/agent/brave-devtools-mcp.sh` does exactly this (starts Windows Brave headless + isolated profile, runs `npx -y brave-mcp@latest --browserUrl`, then stops Brave and removes the profile on exit). Use it as the `brave-devtools` MCP command.

## 2. Browser Testing & Debugging Tools
- **Playwright MCP (`playwright`)**:
  - Use the configured local Playwright MCP server (backed by Brave in `--headless --isolated` mode) for end-to-end **user flow testing**, UI interaction checks, navigation verification, DOM/accessibility snapshots, and functional regression tests.
- **Brave DevTools MCP (`brave-devtools`)**:
  - Use Brave DevTools for live browser inspection, console/network debugging, performance audits, SEO checks, and Lighthouse evaluations.
  - Configured in `~/.omp/agent/mcp.json` through `~/.omp/agent/brave-devtools-mcp.sh` (see Section 1). Never launch Brave against the user's existing profile; always headless + isolated temp profile.
  - OMP's native browser prelude is disabled (`browser.enabled: false` in `~/.omp/agent/config.yml`) so the `playwright` and `brave-devtools` MCP servers load; OMP silently filters browser-automation MCP servers while its native browser prelude is active. Keep these settings in sync if either is changed.
- **Parallel Testing Isolation**:
  - When multiple agents run browser checks concurrently, keep browser sessions isolated and use separate dev server ports if needed so tests do not collide.

## 3. Project-Local Skills
Install skills **locally in this project directory** (`./agents/skills/`), **never globally**, and read/understand them before use:
1. **9router**: Read and use `https://raw.githubusercontent.com/decolua/9router/refs/heads/master/skills/9router/SKILL.md`
2. **herdr**: Read and use `https://github.com/herdrdev/herdr/blob/v0.9.5/skills/herdr/SKILL.md`
3. **find-skills**: Install via `npx skills add https://github.com/vercel-labs/skills --skill find-skills` into `./agents/skills/`

## 4. Clarification, Risk & Git Safety Rules
- Ask the user for confirmation **only when there is ambiguity, conflicting requirements, missing critical context, or a high-risk/irreversible action** (such as choosing worker counts, changing architecture/scope, or running destructive commands).
- Do **not** stop to ask confirmation on small, obvious, or already-specified steps.
- **Never automatically `git commit` or `git push` changes to GitHub/remote repositories without explicit instruction from the user.**

## 5. Role Boundaries (Planner vs. Worker)
- **Planner / Orchestrator Agent**:
  - Reads `.ai/*` (`IMPLEMENTATION-PLAN.md`, `PRD.md`, `TRD.md`, `APP-FLOW.md`, `DESIGN.md`, `STATUS.md`) and `docs/*` / `README.md`.
  - Creates and updates `.ai/IMPLEMENTATION-PLAN.md` (including Definition of Done / DoD and checking off completed tasks after verification).
  - Sets up isolated **Git worktrees** per worker when running parallel tasks, coordinates worker agents, reviews worker critique/feedback with the user, revises plans when needed, polls worker status periodically, merges verified worktrees locally (without committing/pushing to GitHub unless instructed), and updates documentation/README.
- **Worker Agent**:
  - Focuses strictly on executing assigned code/implementation tasks inside its assigned working directory / Git worktree according to the approved plan and DoD.
  - **Must NOT** modify `.ai/IMPLEMENTATION-PLAN.md`, other `.ai/*` specification files, `docs/*`, or `README.md`.
  - Reports progress and completion only inside its own assigned section/block in `.ai/STATUS.md` (avoiding edits to other workers' blocks).

## 6. Lessons Learned (`LESSONS.md`)
- Log root causes, WSL/Windows path or `PATH` quirks, mistakes, coordination bugs, and prevention rules into `LESSONS.md` so future agents do not repeat the same errors.