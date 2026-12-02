# Decisions — battleships-core (step 0, grilling)

Task spec: [`claude/task/zadanie-rekrutacyjne.md`](../../../task/zadanie-rekrutacyjne.md) (Polish). Contract: [`claude/task/Bot.kt`](../../../task/Bot.kt). Sample log: [`claude/task/ships-game-20261119-195948.log`](../../../task/ships-game-20261119-195948.log).

| # | Topic | Decision | Why |
|---|---|---|---|
| D1 | Way of working | Agent implements step by step; developer reviews and runs each step. Every step ends with docs updated. | Developer knows JS/Java, not Kotlin; the interview includes discussing AI usage and changing the code live. |
| D2 | Knowledge storage | Visible `claude/` folder, committed: `claude/CLAUDE.md` (entry point), `claude/session/<yyyyMMdd-HHmm>-<name>/<n>-<step>/` (snapshots). Root `CLAUDE.md` = `@claude/CLAUDE.md`. | Shareable with recruiters; any agent or dev gets context fast. |
| D3 | Repo root | `zadanie/battleships/`. Task files copied to `claude/task/`. | Matches required submission structure. |
| D4 | Toolchain | Latest stable: Gradle 9.9.3 (wrapper committed), Kotlin 2.5.0, JUnit 6.1.3 + `kotlin.test`; JDK = latest LTS, Temurin 25.0.5.1 (was 27.0.1.1 until D24). | Developer's choice: latest stable; JDK stable = LTS. |
| D5 | Bot portability | Bot code uses only Kotlin stdlib + JDK + `tournament.api`. Conservative language features. | Tournament runtime version unknown; they copy the code. |
| D6 | Local game | `./gradlew run`: ProbabilityBot (player 1) vs RandomBot. One game per run. | Task requires one game with our bot; opponent unspecified. RandomBot doubles as test helper and baseline. |
| D7 | LLM | No LLM player (500 ms limit, cost, non-determinism, weak play). LLM = analyst via Claude Code command `/analyze-games` (`claude/commands/`, symlinked from `.claude/commands`). No credentials, no API code. | Useful feedback loop + AI_USAGE material without breaking engine fidelity. |
| D8 | Evaluation | Simulator: N games without logs; reports avg shots to win, win rate, invalid moves, timeouts, p99/max latency. Sparring ladder: Random → HuntTarget → Parity+HuntTarget → Probability; varied placement. | Single games prove nothing; measure. |
| D9 | Shooting strategy | Probability density map recomputed per shot: count legal placements of each remaining ship over unknown cells; exclude misses, sunk cells and edge-neighbours of sunk ships; heavy weight on placements covering unresolved hits (implicit target mode); random tie-break. Monte Carlo full-fleet sampling only if time and simulator shows gain. | Strong, fast, testable, explainable. |
| D10 | Latency | Internal budget 50 ms/call (limit 500 ms). `onShotResult` only updates state. No heavy constructor/first call. Simulator + test assert max latency. Any sampling has a hard time cap with fallback. | JVM warm-up, GC, slower tournament machine; unknown which calls are timed. |
| D11 | Placement strategy | Plan whole fleet on first `placeShip` (random valid layout, retry on failure), hand out one ship per call; re-plan if `ownFleet` diverges. Mild edge bias, strength tuned offline in simulator, then hardcoded. No runtime learning. | Greedy per-ship placement can dead-end; new bot instance per game = no memory. |
| D12 | Invalid moves & log | `.log` strictly in sample format, accepted moves only; forfeit ends with normal `game-over: result=loss`. Diagnostics (coin toss, rejected moves, timeouts, timings, seed) to stderr. Bot exception = invalid move. Timeout (>500 ms, call on separate thread) = immediate loss. 3 consecutive invalid = loss. | Their tools may parse the log; task doesn't define extra lines. |
| D13 | Code layout | Single Gradle module, packages under `jd.mg.ships`: `tournament.api` (theirs, unchanged), `bot` (copyable), `engine`, `log`, `sparring`, `sim`, `Main.kt`. Rules intentionally duplicated in bot and engine. Test enforces `bot` imports only api + stdlib. | Matches required structure; referee must validate independently of bot. |
| D14 | Tests | Layers: rules, game flow, log format (regex per line type, sample log also passes), bot (validity over 10k seeds, sunk-neighbour exclusion, finishing hits, latency, imports), full games (1000× vs each sparring bot: 0 invalid, 0 timeouts). `Random` + `Clock` injected; bot has no-arg ctor + seeded ctor. Failing seed printed. | Reproducible, deterministic tests. |
| D15 | Git | Developer handles git/GitHub. Agent only provides `.gitignore`. | Developer's choice. |
| D16 | Steps | One session `20261202-1039-battleships-core` with steps 0–7 (see PLAN.md). | Developer's choice. |
| D17 | Language | Everything in English (code, docs, README, AI_USAGE). | Developer's choice. |
| D18 | AI_USAGE | Running `ai-usage-log.md` in the session folder: prompt (quoted), output, verification, accepted/changed. Pick best 2 at step 7. Agent: Claude Code (Opus 5.5). | Real, traceable examples for the interview. |
| D19 | CLI | `./gradlew run [--args="--seed=<n> --log-dir=<path>"]`; log in project root by default, local time zone. `./gradlew simulate --args="--games=N"` separate task, no logs. | Reproducible debugging; root log is the deliverable. |

## Rejected

- LLM as an opponent bot (see D7).
- Multi-module Gradle (breaks required structure; import test instead).
- Hidden `.claude/` as knowledge store (developer wants visible folder; only `.claude/commands` symlink lives there).
- Extra lines in `.log` for invalid moves (format risk).

## Added during implementation

| # | Topic | Decision | Why |
|---|---|---|---|
| D20 | Edge bias | `ProbabilityBot.DEFAULT_EDGE_BIAS = 4.0` | Simulator: +2.8 shots vs probability shooters, −0.4 vs parity; higher values make the layout predictable. See `5-simulator/SUMMARY.md`. |
| D21 | `onShotResult` on the winning shot | Not called; the game ends first | No use to the bot; avoids losing a won game by a timeout. RUNBOOK §10 Q7. |
| D22 | Log validator | `GameLogValidator` in main code + `./gradlew validateLog` | Usable in tests, by developers and by agents. |
| D23 | Bot helpers | `internal` classes in `bot/` (4 files) | Keeps the public surface to `ProbabilityBot` only. |
| D24 | JDK version | Switched from 27 (latest, non-LTS) to **25 LTS** in `build.gradle.kts` (`jvmToolchain(25)` + both `JavaLanguageVersion.of(25)`) | Developer wants the most stable and secure choice; LTS gets long-term security updates and is more likely on the recruiters' machines. 48/48 tests green on 25. |
| D20 (confirmed) | Edge bias | Developer kept 4.0 "for now" | Revisit after the first analyst run or the recruiters' answers. |
| D25 | Reviewer setup | Docker image: two stages (`eclipse-temurin:25-jdk` builds and runs the tests, `25-jre` runs); entry point `battleships <game\|simulate\|validate-log>`; logs go to a mounted `/out`. Gradle stays as the second option. Install specifics for this PC live in the gitignored `CLAUDE.local.md`. | Reviewers shouldn't have to install a JDK; docs describe only the essentials. |
| D26 | Docker Compose | Not used; plain `docker run` commands documented in RUNBOOK §1 | One short-lived container: Compose adds a file, unreliable `UID`/`GID` interpolation and a hard-coded time zone, for shorter commands only. |
| D27 | Runbook location | `claude/session/<session>/RUNBOOK.md`, one per session (replaces the single `claude/RUNBOOK.md` from D2). A new session starts from a copy of the latest one. | Developer: runbooks are per session; each session's runbook matches the code as of that session. |
| D28 | One agent folder | Only `claude/` (no `.claude/`). `claude/commands/` → `claude/prompts/`; `/analyze-games` slash command → prompt file the agent is told to follow. Project-wide `claude/CLAUDE.md` and `claude/task/` stay at the `claude/` level; time-bound material lives in `claude/session/`. Root `CLAUDE.md` / `CLAUDE.local.md` stay (Claude Code loads them only from the root). | Developer wants a single visible folder; `.claude/` existed only for slash-command discovery. Costs only the `/` shortcut. |
