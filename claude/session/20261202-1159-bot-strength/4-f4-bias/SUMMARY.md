# Step 4 — F4 edge bias re-check

`simulate --mode=placement-match` after F1, 2000 games per cell:

| edge bias | uniform s1 / s2 | edge-aware s1 / s2 | parity s1 / s2 | worst case s1 / s2 |
|---|---|---|---|---|
| 0 | 37.20 / 39.95 | 38.20 / 40.00 | 99.50 / 99.40 | 37.20 / 39.95 |
| 2 | 50.60 / 50.90 | 47.80 / 45.85 | 99.80 / 99.70 | 47.80 / 45.85 |
| **4** | 56.05 / 57.75 | 51.20 / 51.15 | 99.50 / 99.75 | **51.20 / 51.15** |
| 8 | 63.05 / 65.40 | 50.80 / 53.90 | 99.70 / 99.35 | 50.80 / 53.90 |
| 16 | 70.40 / 71.35 | 53.00 / 53.70 | 99.70 / 99.75 | 53.00 / 53.70 |
| 32 | 74.50 / 76.75 | 52.30 / 51.80 | 99.75 / 99.80 | 52.30 / 51.80 |

**Decision (S9):** bias 16 beats 4 by +1.8 / +2.55 pp in the worst case, which misses the 2 pp bar on seed 1. **The default stays 4.**
- Against an edge-aware shooter, every bias from 4 to 32 lands at 51–54 %: F1 neutralises the edge trick.
- Against a uniform shooter, a higher bias pays a lot (+14–19 pp at 16–32).
- If the recruiters say their bot hunts uniformly, bias 16 is the pick.
- The table was measured before F2 and was not re-run afterwards.
