# Step 3 — game-log

## Built

- `log/GameLogFormat.kt`: exact line formats from the sample log; `HH:mm:ss.SSS` prefix; file name `ships-game-yyyyMMdd-HHmmss.log`.
- `log/GameLogWriter.kt`: `GameListener` from player 1's perspective, flushed per line. `createLogFile` never overwrites.
- `log/GameLogValidator.kt` + Gradle task `validateLog`: syntax, section order, fleet sizes, duplicate shots, timestamps, `game-over` counts.
- `cli/CliArgs.kt`; `Main.kt` with `--seed`, `--log-dir`, `--help`. Seeds are derived from one master seed, so a game replays deterministically.

## Tests

`GameLogTest` (7): sample log valid, 50 real games valid, forfeit log, malformed logs rejected. `CliArgsTest` (3).

## Verified

`./gradlew run` → `ships-game-20261202-110201.log` in the repo root; `validateLog` OK.
