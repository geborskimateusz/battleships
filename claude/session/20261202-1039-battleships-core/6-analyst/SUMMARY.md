# Step 6 — analyst

## Built

- `claude/prompts/analyze-games.md`: a reusable analyst prompt (D28; it was a `/analyze-games` slash command reached through a `.claude/commands` symlink).
  - It gathers the rules, the bot code, fresh simulator output and a logged game.
  - It writes `6-analyst/analysis-<time>.md` with up to 5 findings, each giving evidence → hypothesis → change → expected effect → measuring command → risk.
- No API code and no credentials (D7).

## First run (2026-12-02 11:43)

Report: [`analysis-20261202-1143.md`](analysis-20261202-1143.md). Inputs were 1000-game simulator output plus 20 logged games, with every shot classified as hunt or target.

Ranked proposals, awaiting the developer's decision:
1. F3: target-weight sweep (cheap).
2. F1: edge-aware hunt prior. Biggest measured gap: +6.5 shots against edge-placed fleets.
3. F2: whole-fleet Monte Carlo sampling with a hard time cap.
4. F4: re-check the edge bias after F1.
5. F5: latency and robustness need no action.
