# Step 4 — bot

## Built (`src/main/kotlin/jd/mg/ships/bot/`, copyable: imports only the API and stdlib)

- `ProbabilityBot.kt`: the tournament class. No-arg constructor plus `(Random)` and `(Random, edgeBias)` constructors. Plans the fleet on the first call and re-plans if `ownFleet` diverges or the last proposal was rejected. Shoots the cell with the highest score, with random tie-break.
- `ShotBoard.kt`: cell knowledge (UNKNOWN/MISS/HIT/SUNK/EMPTY) and the probability map. Rules it uses:
  - Edge neighbours of a sunk ship are EMPTY.
  - A candidate ship may not cover a MISS, SUNK or EMPTY cell.
  - It may not be fully HIT (that ship would already be sunk).
  - It may not sit next to a HIT it doesn't cover.
  - In target mode, only placements through hits count, weighted 20^hits.
- `FleetPlanner.kt`: whole-fleet random plan, largest ship first, weighted `1 + edgeBias * borderShare`; up to 1000 attempts.
- `BoardGeometry.kt`: board constants and index arithmetic (deliberately a duplicate of the engine's rules).

## Tests

`ProbabilityBotTest` (9), `BotPortabilityTest` (2). Mutation check: adding an engine import to `bot/` makes `BotPortabilityTest` fail.

## Latency

p99 ≈ 0.2 ms; max ≈ 8 ms, on the first, not yet optimised `placeShip`. Budget 50 ms, limit 500 ms.
