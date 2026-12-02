# Step 2 — game-core

## Built (`src/main/kotlin/jd/mg/ships/engine/`)

- `Rules.kt`: board size, fleet, 3-strike limit, 500 ms timeout; `cells()`, `isOnBoard()`, `edgeNeighbours()`.
- `Ocean.kt`: one player's board as seen by the referee; `placementError` (size, fit, overlap, shared edge), `receiveShot` (miss/hit/sunk with ship).
- `Game.kt`: single-use referee. Coin toss → P1 places → P2 places → alternate shots. Invalid move = retry; 3 in a row = `INVALID_MOVES` loss; exception = invalid move; null return = invalid move; `onShotResult` exception = warning only; timeout on any call = `TIMEOUT` loss. The winning shot ends the game without calling `onShotResult`.
- `BotInvoker.kt`: runs each bot call on a daemon thread with `Future.get(timeout)`.
- `GameListener.kt` (+ `CompositeGameListener`), `GameModel.kt` (`PlayerId`, `BotCall`, `GameResult`, `GameConfig`, `GameEndReason`), `DiagnosticsListener.kt` (stderr).
- `sparring/SparringBots.kt`: `RandomBot`, `HuntTargetBot` (optional parity), `PlacementStyle` (RANDOM, EDGES); fleets validated by `Ocean`.

## Tests

`OceanTest` (9), `GameTest` (12). Mutation check: disabling the shared-edge rule makes `OceanTest` fail.

## Open

The tournament's exact behaviour for exceptions, the counter reset and the last `onShotResult` is an assumption: RUNBOOK §10.
