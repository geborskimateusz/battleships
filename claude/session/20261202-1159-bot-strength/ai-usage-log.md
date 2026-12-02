# AI usage log — bot-strength

Earlier entries E1–E11: `../20261202-1039-battleships-core/ai-usage-log.md`.

## E12 — grilling on analyst findings

- **Prompt:** "run analysis again and then grill me" → 13 questions, one at a time, each with a recommended answer.
- **Output:** `0-grilling-plan/DECISIONS.md` (S1–S13) and `PLAN.md` (steps 1–7).
- **Verification:** the developer accepted every recommendation and chose "max strength" over the recommended "wins with a cap" (S1).
- **Outcome:** accepted.

## E13 — "go with full implementation" (steps 1–6)

- **Prompt:** "go with full implementation", then mid-run: "just stop and use one that you found the best".
- **Agent output, per finding** (numbers are in each step's `SUMMARY.md`):
  - **F3:** `BotSettings` and a weight sweep. No effect, so the default stays.
  - **F6:** placement-match mode. Placement moves wins vs a uniform shooter from 31 % to 70 %.
  - **F1:** edge-aware hunting, after 3 iterations. Accepted: edge fleets −5.2 shots, random fleets +0.1.
  - **F4:** bias 16 misses the 2 pp bar on one seed, so it stays 4.
  - **F2:** 4 versions of whole-fleet sampling. The only sound one gained just −0.17 shots, so it was rejected and its code removed.
  - **F7:** not started (stopped by the developer).
- **Verification:**
  - Every change was measured with 2000 games on seeds 1 and 2.
  - Two rejected variants are recorded: F1 v1/v2 and F2 without importance weights.
  - Two new tests caught a sampler flaw that the simulator average hid: distant cells won through heavy-weight fleets. Fixing it removed most of the gain.
- **Outcome:** F1 accepted, so the bot ships with F1. F3/F4 were measured and the defaults kept. F2 was rejected and removed; F7 was not done. Root log regenerated (`ships-game-20261202-132814.log`, validated).
