# RUNBOOK — bot-strength (copied from battleships-core; update as steps land)

How to set up, run, test, break and debug this project, written for both developers and agents. Every command runs from the repo root.

## 1. Setup

Two options; pick one.

**Docker** (nothing else to install):

```bash
docker build -t battleships .      # compiles and runs all tests; the image is built only if they pass
```

**Gradle** (needs JDK 25):

```bash
./gradlew build                    # the wrapper downloads Gradle itself
```

Versions: JDK 25 (LTS), Gradle 9.9.3 (wrapper), Kotlin 2.5.0, JUnit 6.1.3 + `kotlin.test`, all pinned in `build.gradle.kts` and `gradle/wrapper/gradle-wrapper.properties`.

### Docker command reference

Plain `docker` only; no Compose (D26). The image's entry point is `battleships <game|simulate|validate-log> [options]`, and the default is `game`.

Options are written directly, e.g. `game --seed=42`, not inside `--args="..."`. They are the same as for Gradle. `--help` prints usage, which mentions `./gradlew`; the options are identical.

The commands below share these flags:
- **`-v "$PWD:/out"`:** the container writes logs to `/out`, which maps to your current folder on the host.
- **`--user "$(id -u):$(id -g)"`:** the log is owned by you, not root (Linux; on macOS and Windows it isn't needed).
- **`-e TZ=Europe/Warsaw`:** the container runs in UTC, so log timestamps and the file name are in UTC without it. Put your own zone here.

| Task | Command |
|---|---|
| Build image (runs all tests; fails if any test fails) | `docker build -t battleships .` |
| Rebuild from scratch | `docker build --no-cache -t battleships .` |
| Build with full output (see test failures) | `docker build --progress=plain -t battleships .` |
| One game, log in current dir | `docker run --rm -v "$PWD:/out" --user "$(id -u):$(id -g)" -e TZ=Europe/Warsaw battleships` |
| Replay a game | `docker run --rm -v "$PWD:/out" --user "$(id -u):$(id -g)" battleships game --seed=42` |
| Log into a subfolder | `docker run --rm -v "$PWD:/out" --user "$(id -u):$(id -g)" battleships game --log-dir=logs` |
| Game usage | `docker run --rm battleships game --help` |
| Simulate, all modes (~1 min) | `docker run --rm battleships simulate` |
| Simulate one mode | `docker run --rm battleships simulate --games=2000 --mode=placement --seed=11` |
| Try another edge bias | `docker run --rm battleships simulate --mode=match --edge-bias=8` |
| Save the simulator report | `docker run --rm battleships simulate > build/sim.md` |
| Validate a log in current dir | `docker run --rm -v "$PWD:/out" battleships validate-log ships-game-<timestamp>.log` |
| Build the test image (JDK + sources) | `docker build --target build -t battleships-build .` |
| All tests in a container | `docker run --rm battleships-build ./gradlew --no-daemon test --rerun` |
| One test class in a container | `docker run --rm battleships-build ./gradlew --no-daemon test --rerun --tests '*GameTest'` |
| Shell inside the runtime image | `docker run --rm -it --entrypoint sh battleships` |
| Remove the images | `docker image rm battleships battleships-build` |

Files: `Dockerfile` (two stages: `build` = JDK, compiles and tests; final = JRE, runs), `docker/entrypoint.sh` (dispatches `game` / `simulate` / `validate-log`), `.dockerignore`.

The sections below show Gradle commands. Use the table above for the Docker equivalent of each.

## 2. Run one game

```bash
./gradlew run                                    # ProbabilityBot (P1) vs RandomBot (P2)
./gradlew run --args="--seed=42"                 # deterministic replay
./gradlew run --args="--log-dir=build/logs"      # log elsewhere (keeps repo root clean)
./gradlew run --args="--help"
```

- **Log file:** `ships-game-yyyyMMdd-HHmmss.log`, in the current directory by default (the repo root under Gradle), with local time.
  - Its format is exactly that of `claude/task/ships-game-20261119-195948.log`.
  - It is created fresh and never overwritten; two runs in the same second fail with `FileAlreadyExistsException`.
- **stderr:**

```text
[game] seed: 42 (replay: ./gradlew run --args="--seed=42")
[game] first shooter: PLAYER_1
[invalid] PLAYER_2 chooseShot: cell Position(x=0, y=0) was already shot     # only if it happens
[warning] PLAYER_1 onShotResult: threw ...                                  # only if it happens
[game] winner: PLAYER_1 (ALL_SHIPS_SUNK), shots: PLAYER_1=54, PLAYER_2=53
[latency] PLAYER_1 slowest call: placeShip 6.700 ms
[game] log: /abs/path/ships-game-20261202-105657.log
```

The same seed replays the same coin toss, fleets and shots. Timestamps and latency still differ.

## 3. Test

```bash
./gradlew test                                          # everything (~15 s)
./gradlew test --tests 'jd.mg.ships.engine.GameTest'    # one class
./gradlew test --tests '*GameTest.three invalid*'       # one test (pattern on the name)
./gradlew test --rerun                                  # force re-run when up to date
```

Reports: `build/reports/tests/test/index.html`. Raw XML: `build/test-results/test/`.

| Test class | Covers |
|---|---|
| `engine.OceanTest` | Placement rules (corner OK, edge/overlap/off-board/size rejected), miss/hit/sunk, repeated shot |
| `engine.GameTest` | Coin toss, alternation, both fleets placed before shots, invalid retry, 3-strike loss, counter reset, exception = invalid, `onShotResult` exception = warning, timeout = loss, single use |
| `log.GameLogTest` | Exact line format, file name, sample log valid, 50 real game logs valid, forfeit log, validator catches malformed logs, no overwrite |
| `bot.ProbabilityBotTest` | No-arg constructor, valid fleet for 2,000 seeds, re-planning, rejection handling, only available cells, target after a hit, line extension, sunk-neighbour exclusion, adjacent-hit deduction |
| `bot.BotPortabilityTest` | `bot/` imports only `tournament.api`, `kotlin.*`, `java.*` |
| `sim.FullGameTest` | Hundreds of games per opponent: 0 invalid moves, all end by sinking; win rates; latency p99 < 5 ms and max < 50 ms after warm-up; shooting beats parity by more than 10 shots |
| `cli.CliArgsTest` | Argument parsing |

Tests use fixed seeds, so results are deterministic. Only the latency assertions depend on the machine. If `stays far below the move time limit` fails on a loaded machine, re-run before suspecting the bot.

## 4. Simulate

```bash
./gradlew simulate                                           # all modes, 1000 games, seed 1 (~1 min)
./gradlew simulate --args="--games=2000 --mode=placement --seed=11"
./gradlew simulate --args="--mode=match --edge-bias=8"       # try another bias without editing code
./gradlew simulate --args="--mode=shooting --placer=edges"   # shoot at border-only fleets (random | edges | planner)
./gradlew simulate --args="--mode=placement-match"           # win % per edge bias vs uniform / edge-aware / parity
./gradlew simulate --args="--help"
```

Modes:
- **`match`:** full games through the referee (threads, timeouts) against every sparring bot and against itself. Shows win %, average shots in wins, end reasons, invalid moves and latency (p50/p99/max).
- **`shooting`:** shots each shooter needs to sink a random fleet, with no opponent shooting back.
- **`placement`:** shots a probability shooter (uniform hunting) and a parity shooter need to sink fleets placed with each edge bias. Higher is better.
- **`placement-match`:** win % of our bot with each edge bias against a copy with default settings (uniform or edge-aware hunting) and against parity. Not part of `all`; slow.

Every `BotSettings` value has a flag: `--edge-bias`, `--target-weight`, `--uniform-prior` (`1` = edge-aware hunting off).

The output is Markdown. Save it with `| tee build/sim.md`.

Baseline (1000 games, seed 1, edge bias 4.0, 2026-12-02): random-fleet shooting averages **50.7 shots** (parity 70.5, random 97.8). Wins: 100 % vs random, 99.3 % vs parity, 47.9 % vs itself. Max latency 7.9 ms.

## 5. Break it on purpose

Every failure path can be triggered with `ScriptedBot` (`src/test/kotlin/jd/mg/ships/TestFixtures.kt`), and each has a test in `GameTest`:

| Failure | How | Expected |
|---|---|---|
| Invalid placement | `ScriptedBot(place = { _, _ -> ShipPlacement(5, Position(8,0), HORIZONTAL) })` | 3× `[invalid] ... does not fit` → `INVALID_MOVES`, opponent wins |
| Repeated / off-board shot | `ScriptedBot(shoot = { Position(10, 10) })` | 3× invalid → loss |
| Bot exception | `shoot = { error("boom") }` | counts as an invalid move |
| Timeout | `shoot = { Thread.sleep(600); it.first() }` | immediate `TIMEOUT` loss (tests use a 100 ms limit via `GameConfig`) |
| Broken rule in engine | e.g. remove the shared-edge check in `Ocean.placementError` | `OceanTest` fails |
| Forbidden bot dependency | add `import jd.mg.ships.engine.Rules` to a file in `bot/` | `BotPortabilityTest` fails |
| Malformed log | edit a log line | `./gradlew validateLog --args="<file>"` exits 1 with the line number |

To play a broken bot in a real run, temporarily swap `player2` in `Main.kt`.

## 6. Debug

- **Reproduce a game:** take the seed from stderr and run `./gradlew run --args="--seed=<n> --log-dir=build/debug"`.
- **Check a log:** `./gradlew validateLog --args="<file>"`. It checks syntax, section order, fleet sizes, duplicate shots, timestamps and the shot counts in `game-over`.
- **Inspect the bot's thinking:** `ShotBoard.scores()` returns the 100-cell probability map. In a test, feed `onShotResult` the shots you need (see `ProbabilityBotTest`) and assert on `scores()` or `chooseShot`.
- **A simulator run fails** (`check` error "placer produced an invalid ship" or "shooter picked an unavailable cell"): the message names the bot and the cell. Reproduce with the same `--seed` and `--games`.
- **Slow calls:** `[latency]` lines in `run`, and the p99/max columns in `simulate --mode=match`. The first `placeShip` is the slowest because the JIT hasn't warmed up yet.
- **IDE:** open the repo root in IntelliJ IDEA as a Gradle project, set the project JDK to 25, and run `Main.kt` or any test with the gutter icon.

## 7. Copy the bot to the tournament

1. Copy `src/main/kotlin/jd/mg/ships/bot/{ProbabilityBot,BotSettings,ShotBoard,FleetPlanner,BoardGeometry}.kt` into the tournament source tree. Keep the `jd.mg.ships.bot` package.
2. It needs only `jd.mg.ships.tournament.api` (their `Bot.kt`) and the Kotlin standard library.
3. Register the class as `jd.mg.ships.bot.ProbabilityBot`. It has a public no-argument constructor, and each game gets a new instance.
4. Helper classes are `internal`. That's fine within one Gradle module; if their engine compiles the bot in a separate module, the helpers still only need to be visible to `ProbabilityBot`.

## 8. Analyse with the LLM

Tell the agent: *"Run the analysis in `claude/prompts/analyze-games.md`"*.
1. It runs the simulator and a logged game, reads the bot code, and writes `claude/session/<session>/6-analyst/analysis-<time>.md` with ranked, measurable proposals.
2. The developer decides which to implement.
3. Each accepted change must show simulator numbers before and after, recorded in `ai-usage-log.md`.

## 9. Troubleshooting

| Symptom | Fix |
|---|---|
| `Cannot find a Java installation ... languageVersion=25` | Install JDK 25 or use Docker. As a last resort, change `jvmToolchain(25)` and both `JavaLanguageVersion.of(25)` in `build.gradle.kts` to an installed JDK (≥ 21). |
| Docker build fails at `build` | A test failed; the output above names it. Reproduce with `./gradlew test` or read the report in the build stage. |
| `Downloading ... gradle-9.9.3-bin.zip failed: timeout` | Network hiccup while the wrapper downloads Gradle; re-run. The timeout is raised to 60 s (`networkTimeout` in `gradle/wrapper/gradle-wrapper.properties`). |
| Log file owned by root | Add `--user "$(id -u):$(id -g)"` to `docker run`. |
| `FileAlreadyExistsException` on `run` | Two runs in the same second; wait a second or use `--log-dir` |
| Latency test fails | Machine under load; re-run (see section 3) |
| Slow first build | Gradle/Kotlin downloads once; later builds are incremental |

## 10. Unresolved questions (to ask recruiters)

The answers could change how the engine or bot behaves. The current assumption is in brackets.

1. **Runtime version:** Which Kotlin and JVM versions does the tournament engine use? *(Assumption: unknown, so the bot uses only stdlib and JDK APIs and conservative language features.)*
2. **Timed calls:** Does the 500 ms limit apply to every `Bot` call (`placeShip`, `chooseShot`, `onShotResult`) and to the constructor? *(Assumption: all calls; budget 50 ms each; trivial constructor.)*
3. **Bot exception:** If a bot method throws, is that an invalid move (another attempt, counting toward the 3) or an immediate loss? *(Assumption: invalid move. An exception in `onShotResult` is only a warning.)*
4. **Log format:** Should the log record invalid moves or the coin toss, or contain exactly the line types from the sample? On a loss by timeout or 3 invalid moves, is a normal `game-over: result=loss` line expected? *(Assumption: sample line types only; forfeit gives a normal `game-over` line; diagnostics go to stderr.)*
5. **`placeShip` input:** Is `ownFleet` always the previously accepted ships in acceptance order? May the bot place sizes in any order? *(Assumption: any remaining size may be returned; the bot does not rely on order.)*
6. **Invalid-move counter:** Does the "3 consecutive invalid moves" counter reset after a valid move, and is it shared between placement and shooting? *(Assumption: it resets after any valid move; one counter covers both phases.)*
7. **Last shot:** Is `onShotResult` called for the shot that wins the game? *(Our engine skips it; the bot doesn't depend on it either way.)*
