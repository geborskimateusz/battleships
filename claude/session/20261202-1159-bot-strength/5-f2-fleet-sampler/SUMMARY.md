# Step 5 — F2 whole-fleet sampling: rejected, code removed

Tried `bot/FleetSampler.kt`: complete fleets built ship by ship (a ship through each open hit first, then the rest largest first), with bitmask overlap tests. Measured against F1 (random fleets 50.89 / 50.82, edge fleets 52.08 / 52.27):

| version | random s1 / s2 | edge s1 | note |
|---|---|---|---|
| v1: hunt + target, 2000 fleets, no correction | 51.37 (300 games) | — | worse; max 21 ms |
| v2: + importance weights (agreeing / all fitting positions) | 50.37 (300 games) | — | better, but at the 20 ms cap |
| v3: target-only, 300 fleets, 10 ms cap | 50.36 / 50.44 | 52.68 (+0.6) | broke 2 new tests: after a hit it sometimes shot a distant cell (heavy-weight fleets dominated) |
| **v4: v3, counting only ships through hits** | **50.72 / 50.66** | **51.94 / 52.07** | sound, but only −0.17 / −0.16 |

Hunt-mode sampling was +0.4 worse than the exact per-ship map in every version, so the sampler only ran while finishing ships.

**Decision (S2, S13):** v4 misses the 0.3-shot bar, and v3 loses on edge fleets and is unsound. The developer said "use the one you found best", so the bot ships F1 alone. `FleetSampler`, its test, its settings and its simulator flags were deleted. After the removal, the bot reproduces F1's numbers exactly (seed 1: 50.89).

The idea isn't dead: v3's random-fleet gain suggests the whole-fleet view helps even beyond the hit ship. A sound version needs better-behaved weights (e.g. sequential Monte Carlo with resampling), which is beyond this task's budget.
