# Plan — bot-strength

Decisions: `DECISIONS.md` (S1–S13). Every step: before/after numbers on seeds 1 and 2 (2000 games) in its `SUMMARY.md`, judged by S2; then update `claude/CLAUDE.md`, this session's `RUNBOOK.md` and `ai-usage-log.md`.

| Step | Folder | Work | Done when |
|---|---|---|---|
| 1 | `1-f3-target-weight/` | `BotSettings` (S4); `targetWeight` setting and `--target-weight`; sweep (S5); strength-guard test (S11) | Sweep table recorded; default kept or changed by S2; tests green |
| 2 | `2-f6-placement-match/` | `--mode=placement-match` (S6) with uniform and parity columns | Table for b ∈ {0…32} recorded |
| 3 | `3-f1-edge-aware-hunt/` | Belief over β in `ShotBoard` (S7); `--placer`; edge-aware column added to placement-match | S7 criteria met, or code removed (S13) |
| 4 | `4-f4-bias/` | Re-run placement-match; pick the bias (S9) | Default bias decided with numbers |
| 5 | `5-f2-fleet-sampler/` | `FleetSampler` (S8), tests, latency worst case | S2 met and max < 50 ms, or code removed |
| 6 | `6-f7-density-placement/` | Density placement (S10) | Beats the F4 winner by ≥ 2 pp, or code removed |
| 7 | `7-delivery/` | README, AI_USAGE example 3 (S12), RUNBOOK, regenerate the root log | Docker build green; docs match the code |

## Unresolved

- Recruiter answers (old RUNBOOK §10) may change S9/S10 if they reveal their bot's style.
