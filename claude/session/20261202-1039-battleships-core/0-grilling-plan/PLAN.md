# Plan — battleships-core

Decisions referenced as D# are in [DECISIONS.md](DECISIONS.md).
Each step: own folder `<n>-<name>/` with `SUMMARY.md` (what was built, why, open issues); update `claude/CLAUDE.md`, the session's `RUNBOOK.md`, `ai-usage-log.md`. Developer reviews and runs before next step.

## Game rules (short)

10×10 board, `(x,y)` = column,row, `(0,0)` top-left. Fleet: 5, 4, 4, 3, 3, 3, 2, 2, 2, 2. Ship = first cell + `HORIZONTAL` (right) / `VERTICAL` (down). Inside board, no overlap, no shared edge (corners OK). Coin toss for first shooter; turn passes after every valid shot (also hit/sunk). SUNK reveals exact ship. Win = all enemy ships sunk. Invalid move = retry; 3 consecutive invalid or >500 ms = loss.

## Steps

| # | Step | Deliverables | Done when |
|---|---|---|---|
| 0 | `grilling-plan` | DECISIONS.md, PLAN.md, ai-usage-log.md, folder skeleton, `.gitignore`, task copy | Developer accepts plan |
| 1 | `setup` | Latest stable JDK/Gradle/Kotlin/JUnit pinned; `settings.gradle.kts`, `build.gradle.kts`, wrapper; `Bot.kt` → `src/main/kotlin/jd/mg/ships/tournament/api/`; stub `Main.kt`; root `CLAUDE.md`, `claude/CLAUDE.md`, `RUNBOOK.md` (initial) | `./gradlew build` and `./gradlew run` pass |
| 2 | `game-core` | `engine`: board/fleet rules, placement validation, shot resolution, game loop (coin toss, turns, retries, 3-strike, 500 ms timeout thread, exception = invalid), injected `Random`/`Clock`, stderr diagnostics; `sparring/RandomBot` | Rules + game-flow tests green |
| 3 | `game-log` | `log`: writer in exact sample format, file name `ships-game-yyyyMMdd-HHmmss.log`, `HH:mm:ss.SSS` prefix, line order; `Main` with `--seed`, `--log-dir` | Log tests green (incl. sample log); `./gradlew run` writes valid log |
| 4 | `bot` | `bot/ProbabilityBot.kt`, `FleetPlanner.kt`, `ShotBoard.kt`; no-arg + seeded ctor; `Main` uses ProbabilityBot vs RandomBot | Bot tests + import test + 1000-game smoke vs RandomBot green; latency < 50 ms |
| 5 | `simulator` | `sparring/HuntTargetBot`, `ParityBot`, placement variants; `sim` + Gradle task `simulate`; stats report; tune edge bias (D11) | Stats table for each opponent; tuned constants committed with numbers in SUMMARY |
| 6 | `analyst` | `claude/prompts/analyze-games.md`; one run → `analysis-<date>.md`; accepted changes measured in simulator | Report + before/after numbers recorded in ai-usage-log |
| 7 | `delivery` | `README.md` (run, test, full class name `jd.mg.ships.bot.ProbabilityBot`, files to copy, link RUNBOOK), `AI_USAGE.md` (2 examples), final root `ships-game-*.log`, final review | Fresh clone: `./gradlew build run` works; submission matches required structure |

Minimum viable submission: steps 1–4 + 7. Steps 5–6 = competitive edge.

## Target layout

```text
battleships/
├── CLAUDE.md                     # @claude/CLAUDE.md
├── README.md
├── AI_USAGE.md
├── build.gradle.kts
├── settings.gradle.kts
├── gradlew, gradlew.bat, gradle/wrapper/
├── ships-game-<timestamp>.log
├── .gitignore
├── claude/
│   ├── CLAUDE.md
│   ├── prompts/analyze-games.md
│   ├── task/                     # original spec, Bot.kt, sample log
│   └── session/20261202-1039-battleships-core/
│       ├── RUNBOOK.md            # per session (D27)
│       ├── ai-usage-log.md
│       └── {0..7}-*/
└── src/
    ├── main/kotlin/jd/mg/ships/
    │   ├── tournament/api/Bot.kt
    │   ├── bot/                  # copyable
    │   ├── engine/
    │   ├── log/
    │   ├── sparring/
    │   ├── sim/
    │   └── Main.kt
    └── test/kotlin/jd/mg/ships/...
```

## RUNBOOK scope (built up per step)

Run (one game, seed, log dir), test (all, single class, single test), simulate, break (how to provoke invalid placement, repeated shot, timeout, exception — via test bots), debug (reproduce by seed, read stderr diagnostics, validate a log file), copy bot to tournament.

## Questions for recruiters

Maintained in [`RUNBOOK.md` → Unresolved questions](../RUNBOOK.md#10-unresolved-questions-to-ask-recruiters).
