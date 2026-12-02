# Step 3 — F1 edge-aware hunting

**Built**
- `ShotBoard`: a belief over edge preferences β ∈ {0, 4, 16, 64}, starting at `uniformPrior` = 0.85 for β = 0.
  - Each sunk ship updates the belief by `(1 + β·share) / (1 + β·m_size)`, where `m_size` is the mean border share in uniform random fleets (`UNIFORM_FLEET_BORDER_SHARE`, checked by sampling in `ShotBoardTest`).
  - Hunt placements are weighted by that ratio averaged over the belief. Target mode stays unweighted.
- `BoardGeometry.candidates(size)`: placements precomputed once.
- Simulator: `--uniform-prior`, `--placer=random|edges|planner`, and an `edge-aware` column in placement-match.
- `ShotBoardTest`: 6 tests.

**Iterations** (seed 1, 2000 games, avg shots; random / edges / planner):

| version | random | edges | planner |
|---|---|---|---|
| before (prior 1.0 = off) | 50.78 | 57.24 | 53.42 |
| v1: mean β, empty-board normaliser, prior 0.7 | 52.91 | 44.07 | 49.43 |
| v2: fleet baseline, mixture, prior 0.8 | 51.13 | 48.41 | 51.40 |
| **v3: v2 + hunt-only, prior 0.85 (kept)** | **50.89** | **52.08** | **52.24** |

v1 failed: uniform random fleets already put small ships on the border more often (size 2: 0.49 vs 0.29 on an empty board), so the belief drifted even for uniform placers. Edge weighting in target mode helped edges but cost random fleets.

**Final, both seeds:**

| placer | before s1 / s2 | after s1 / s2 | Δ |
|---|---|---|---|
| random | 50.78 / 50.74 | 50.89 / 50.82 | +0.11 / +0.08 (≤ 0.2 ✓) |
| edges | 57.24 / 57.39 | 52.08 / 52.27 | −5.2 / −5.1 ✓ |
| planner | 53.42 / 53.42 | 52.24 / 52.51 | −1.2 / −0.9 |

Full games vs `parity-edges`: wins 97.85 → 99.70 %, shots 57.2 → 52.2. Latency unchanged (max ≈ 9 ms). **Accepted** (S2, S7).

Trade-off on record: a prior of 0.5 gives −13 on edges, but costs +1.2 on random fleets, so it fails S2.
