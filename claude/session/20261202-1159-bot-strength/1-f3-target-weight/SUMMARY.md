# Step 1 — F3 target weight + `BotSettings`

**Built**
- `bot/BotSettings.kt`: one plain class holding every tunable setting, with the tuned values as defaults (S4). `ProbabilityBot(random, settings)`; the no-arg and `(random)` constructors use the defaults.
- `ShotBoard(targetWeight, …)`: the weight is no longer a constant.
- Simulator flag `--target-weight=<w>`.
- `sim/StrengthGuardTest`: 200 seeded shooting games; average must be ≤ baseline + 1.5 (S11).

**Numbers** (`simulate --mode=shooting --target-weight=<w> --games=2000 --seed=<s>`):

| weight | 2 | 5 | 10 | 20 | 50 | 100 | 1000 |
|---|---|---|---|---|---|---|---|
| seed 1 | 50.79 | 50.78 | 50.78 | 50.78 | 50.78 | 50.78 | 50.78 |
| seed 2 | 50.74 | 50.74 | 50.74 | 50.74 | 50.74 | 50.74 | 50.74 |

**Decision:** no gain (S5), so the default stays 20 and the flag stays. Why it doesn't matter: the no-touch rule already rules out placements that cover only some of a line of adjacent hits, so the weight almost never changes the best cell.
