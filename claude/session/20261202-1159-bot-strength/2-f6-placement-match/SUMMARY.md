# Step 2 — F6 win-% placement mode

**Built:** `simulate --mode=placement-match`. Our bot plays with edge bias b against a copy with default settings, or against a parity bot. Both sides shoot alike, so the difference comes from our placement.

**Numbers before F1** (2000 games per cell):

| edge bias | vs uniform, seed 1 | seed 2 | vs parity, seed 1 | seed 2 |
|---|---|---|---|---|
| 0 | 30.60 | 31.40 | 99.70 | 99.35 |
| 2 | 44.50 | 42.15 | 99.65 | 99.70 |
| 4 | 49.40 | 49.85 | 99.45 | 99.50 |
| 8 | 58.25 | 58.05 | 99.55 | 99.60 |
| 16 | 64.10 | 64.05 | 99.70 | 99.80 |
| 32 | 68.95 | 70.00 | 99.35 | 99.75 |

**Finding confirmed:** against a uniform shooter, placement moves the win rate from 31 % to 70 %. Against parity it makes no difference, because we win anyway.
