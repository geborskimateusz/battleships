# Decisions — bot-strength (step 0, grilling)

Input: analyst runs `../../20261202-1039-battleships-core/6-analyst/analysis-20261202-1143.md` (F1–F5) and `analysis-20261202-1151.md` (F6–F7). Earlier decisions D1–D28 are in `../../20261202-1039-battleships-core/0-grilling-plan/DECISIONS.md`.

| # | Topic | Decision | Why |
|---|---|---|---|
| S1 | Goal | Maximum strength: implement F3, F6, F1, F4, F2 and F7. | Developer's choice. Tournament wins outweigh the extra code. |
| S2 | Acceptance rule | Keep a change only if its main metric beats noise on seeds 1 and 2, 2000 games each (shooting: ≥ 0.3 fewer shots on its target fleet; placement: ≥ 2 pp more wins in `placement-match`), **and** there is no regression: random-fleet average no more than 0.2 shots worse, 0 invalid moves, max latency < 50 ms, tests green. | At 2000 games the noise is about ±0.2 shots and ±1.1 pp; the rule stops noise from being accepted as a gain. |
| S3 | Order | F3 → F6 → F1 → F4 → F2 → F7. One step folder each, in a new session. | Measurement first. F1 provides the edge-aware opponent that F4 needs. F2 builds on F1's edge weighting. F7 competes with F4. |
| S4 | Settings | `BotSettings` class in `bot/` (plain class, defaults = tuned values). The no-arg constructor uses `BotSettings()`. One simulator flag per setting. `ProbabilityBot(random)` stays. | About 5 new settings; loose `Double` arguments get unreadable and easy to swap. |
| S5 | F3 target weight | Sweep {2, 5, 10, 20, 50, 100, 1000} in shooting mode, 2000 games, seeds 1 and 2. Change the default only if it passes S2; the flag stays either way. | The expected gain (≤ 0.5) is close to the noise. |
| S6 | F6 win-% mode | `--mode=placement-match`: our bot with bias b ∈ {0, 2, 4, 8, 16, 32} against a copy with default settings. Columns: win % vs uniform shooter, vs edge-aware shooter (after F1), vs parity. 2000 games per cell. F7 adds `density k=…` rows. | The tournament counts wins, not shots, and placement may be the larger lever. |
| S7 | F1 edge-aware hunt | Belief over 4 edge-preference guesses β ∈ {0, 4, 16, 64}, prior about 70/10/10/10 (a setting). After each sunk ship, update by the likelihood of its placement under each β (precomputed empty-board normalisers). Hunt weight = belief-weighted `1 + β·borderShare`. Shooting mode gets `--placer=random\|edges\|planner`. Success: `edges` ≥ 0.3 better and `random` no more than 0.2 worse. | Principled, cheap, neutral against random fleets; adapts after 1–2 sunk ships. |
| S8 | F2 fleet sampling | Build fleets ship by ship, largest first, from still-legal placements weighted by F1's belief. Reject fleets with an uncovered hit or a dead end. Stop at 2000 accepted fleets or a 20 ms safety cap; below 200 fleets, fall back to the current map. Used in hunt and target. The count cap is the normal stop (deterministic); tests disable the time cap. All numbers are `BotSettings`. | Plain rejection starves late in a game; MCMC is hard to bound and explain. |
| S9 | F4 bias pick | Maximise the worse of the win % vs uniform and win % vs edge-aware; parity win % must stay ≥ 97 %. Change only if the worse value beats bias 4 by ≥ 2 pp. | Their bot's style is unknown, so optimise the worst case. |
| S10 | F7 density placement | Weight = `(1 / mean empty-board map value of the ship's cells)^k`, k ∈ {0.5, 1, 2, 4}. `placement = EDGE \| DENSITY` setting. Replace the edge bias only if it beats the F4 winner by ≥ 2 pp on the S9 metric; otherwise delete it. | Aims directly at the shooter's model; a combined edge × density setting is likely noise. |
| S11 | Tests | Per step: unit tests of its logic (F1 belief moves, F2 fleets respect all evidence and are deterministic per seed and fall back, F7 weights). One strength guard: 200 seeded shooting games, average ≤ baseline + 1.5, threshold tightened after each accepted step. A worst-case F2 latency test < 50 ms. | Nothing guards strength today, and you will change code live at the meeting. |
| S12 | AI_USAGE | Add one example (example 3), picked after the results: F1 by default, or a well-measured rejection if F1 fails. Other steps get one row each in the corrections table. README bot section updated (new files, `BotSettings`). | The assignment asks for a short AI_USAGE. |
| S13 | Failed steps | Delete their code from `bot/` and their simulator flags; keep the numbers and the reason in SUMMARY. Exception: the F3 flag (S5). | The copied package stays lean and has no dead code. |

## Rejected

- A goal of "wins with a cap" or "showcase only" (S1).
- Accepting a change on one seed, or adding a significance test (S2).
- Loose constructor arguments (S4).
- A running-estimate or fixed edge prior for F1 (S7).
- Rejection-only or MCMC sampling (S8).
- Picking the bias by the average or by the uniform column alone (S9).
- Combined edge × density placement (S10).
- Keeping failed code behind a disabled setting (S13).
