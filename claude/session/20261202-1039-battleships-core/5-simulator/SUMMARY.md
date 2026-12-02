# Step 5 — simulator

## Built

- `sim/Simulator.kt`:
  - `match`: full games through `Game`, with threads and timeouts.
  - `shooting`: a shooter against a placed fleet, no opponent shooting back. Used to measure shooting strategies and placement strategies.
- `sim/SimulateMain.kt` + Gradle task `simulate` (`--games --seed --mode --edge-bias`). Prints Markdown tables.
- Sparring ladder: random → hunt-target → parity → parity-edges → probability (mirror).
- `FullGameTest` (6): 0 invalid moves, all games end by sinking, win-rate floors, latency, shooting beats parity by more than 10 shots.

## Edge bias tuning (D11 → D20)

2000 games, seed 11, mode placement. Shots the enemy needs to sink our fleet:

| bias | vs probability | vs parity |
|---|---|---|
| 0 | 50.84 | 70.62 |
| 1 | 51.98 | 70.50 |
| 2 | 52.64 | 70.47 |
| 4 | 53.60 | 70.23 |
| 8 | 54.57 | 69.97 |
| 16 | 55.46 | 69.79 |
| 32 | 56.53 | 69.61 |

The trend repeated with seed 1 over 1000 games. **Chosen: 4.0**: +2.8 shots against probability shooters, −0.4 against parity, and the layout stays fairly unpredictable.

## Final numbers (1000 games, seed 1, bias 4.0)

Wins: random 100 %, hunt-target 99.6 %, parity 99.3 %, parity-edges 96.7 %, mirror 47.9 %. Shooting: probability 50.66 avg (p90 56, worst 65); parity 70.53; hunt-target 79.36; random 97.80. Max latency 7.87 ms.
