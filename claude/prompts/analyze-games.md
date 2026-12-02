# Prompt: analyse games

How to use it: tell the agent *"Run the analysis in `claude/prompts/analyze-games.md`"*, optionally adding the number of games and a focus (shooting, placement or latency).

---

You are the analyst for the Battleships tournament bot in this repo. Don't change code while following this prompt; produce a report that the developer decides on.

Parameters from the developer's request (defaults: 1000 games, all areas).

## Inputs to gather

1. Rules and constraints: `README.md`; latency budget 50 ms per call (hard limit 500 ms); `bot/` may import only the tournament API and the standard library.
2. Bot code: everything in `src/main/kotlin/jd/mg/ships/bot/`.
3. Fresh statistics: run `./gradlew simulate -q --args="--games=<n> --seed=1"`.
4. One or two logged games: `./gradlew run -q --args="--seed=<n> --log-dir=build/analysis"`; read the `.log` and stderr.

## What to look for

- Shooting: average / p90 / worst shots vs a random fleet; gap between `parity-edges` and `random` opponents (placement sensitivity); wasted shots in logs (shots that could not contain a ship, slow finishing after first hit).
- Placement: edge-bias table; risk of predictability.
- Latency: p99 and max per call vs the 50 ms budget.
- Rule deductions the bot does not use yet.

## Output

Write `claude/session/<current session folder>/<step>/analysis-<yyyyMMdd-HHmm>.md` with:

1. Current numbers (table copied from the simulator).
2. Up to 5 findings, each: evidence (numbers or log lines) → hypothesis → proposed change (file, function) → expected effect → how to measure (exact simulate command) → risk (latency, portability, overfitting to sparring bots).
3. A ranked shortlist: what to try first.

Then append an entry to `claude/session/<current session folder>/ai-usage-log.md` (prompt, output summary, verification plan). The developer accepts or rejects each finding; accepted ones are implemented separately and must show before/after simulator numbers.
