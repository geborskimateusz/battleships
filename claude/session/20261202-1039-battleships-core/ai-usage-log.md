# AI usage log — battleships-core

Agent: Claude Code (Opus 5.5). Entries collected per step; best 2 go to `AI_USAGE.md` at step 7.

Format: prompt (quoted) → agent output → verification → accepted / changed.

---

## E1 — step 0: LLM opponent idea → analyst command

- **Prompt:** "Then a second bot that will be an LLM'bot that will run 'evaluation games' of this bot that had requirements in the task decription (I will provide credentials to LLM later)"
- **Agent output:** Challenged it: LLM call takes 1–10 s vs 500 ms per-move limit (engine would have to break tournament fidelity), LLMs play battleships poorly (weak evaluation signal), cost + non-determinism (no 10k-game stats), credentials/deps must not leak into copied bot. Offered: A) LLM player, B) LLM analyst of logs + stats, C) deterministic simulator.
- **Verification:** Cross-checked against task constraints (`zadanie-rekrutacyjne.md`: 500 ms limit, copy without extra libraries) and an external note the developer pasted (recommends referee + sparring bots + statistical evaluation).
- **Outcome:** Developer chose B + C. LLM became a Claude Code command `/analyze-games` (no credentials, no API code); simulator with sparring ladder is the real evaluation (D7, D8).

## E2 — step 0: per-step session folders → one session with nested steps

- **Prompt:** "it is a session with nested steps inside a session not each session unders clade/session. It has to be claude/session/battleships-core/ 0/1/2/3/4 their names"
- **Agent output:** Had proposed one session folder per step; restructured to `claude/session/<datetime>-battleships-core/<n>-<step>/`.
- **Verification:** Developer review of proposed tree.
- **Outcome:** Changed per developer (D16).

## E3 — steps 2–7: "go with full implementation"

- **Prompt:** "go with full implementation"
- **Agent output:** engine, log, bot, sparring bots, simulator, analyst command, docs. 48 tests.
- **Verification:**
  - All tests green on the first run, which looked suspicious, so the agent ran a mutation check: removed the shared-edge rule from `Ocean` and added an engine import to `bot/`.
  - `OceanTest` and `BotPortabilityTest` failed as expected; the code was then restored.
  - The real `./gradlew run` log passed `validateLog`, and the task's sample log passes the same validator.
- **Outcome:** accepted pending developer review.

## E4 — step 5: edge bias tuning

- **Prompt:** same as E3; the plan (D11) required the bias to be set by measurement.
- **Agent output:** placement mode in the simulator; 2000 games × 7 biases (table in `5-simulator/SUMMARY.md`).
- **Verification:** re-run with a different seed (1000 games) showed the same trend; full tests green with the new constant.
- **Outcome:** 4.0 chosen over the best-scoring 32.0, as a trade-off with predictability and parity shooters. Developer confirmed: "keep bias for now".

## E5 — end of session: JDK 27 → 25 LTS

- **Prompt:** "stay on stable version so if you suggest more secure and stable is 25 so switch"
- **Agent output:** switched to JDK 25 LTS; changed the toolchain in `build.gradle.kts`; updated README, RUNBOOK, CLAUDE.md and DECISIONS (D24).
- **Verification:** `./gradlew clean build run` on JDK 25: 48/48 tests green; a game ran and wrote a log.
- **Outcome:** accepted.

## E6 — reviewer setup: docs cleanup + Docker

- **Prompt:** "From all docs that you have produces can you remove info about jdk, gradle isntallation stuff? This was done only and only for my PC setup." / "Maybe it is better to dockerize this app"
- **Agent output:**
  - Removed SDKMAN and install steps from every doc; they moved to the gitignored `CLAUDE.local.md`.
  - Added `Dockerfile` (JDK stage builds and tests, JRE stage runs), `docker/entrypoint.sh` and `.dockerignore`.
  - Documented Docker as the first option in README and RUNBOOK.
- **Verification:**
  - `docker build` ran all 48 tests.
  - In the container: the game wrote its log to the mounted folder, owned by the host user (local time with `-e TZ`); `validate-log` passed; `simulate` worked; an unknown command exits with 2.
  - `grep` confirmed no SDKMAN mentions remain in the committed docs.
- **Outcome:** accepted.

## E7 — Compose rejected; RUNBOOK Docker reference; AI_USAGE enhanced

- **Prompt:** "why adding docker compose? give me example" → "dont add compose, use plain docker run. Add all required commands to the runbook + also enhance AI_AGENTS file"
- **Agent output:**
  - Showed a Compose example with its downsides and recommended against it (D26).
  - Added a Docker command reference table to RUNBOOK §1: build, rebuild, game, replay, log dir, help, simulate, validate, a test image with all or one test class, shell, cleanup.
  - Asked which file "AI_AGENTS" meant, since none exists; the developer chose AI_USAGE.md. It now has a table of corrections and the checking/session practices.
- **Verification:** every new Docker command was run in a container before being documented, including `--log-dir` and tests in `battleships-build`.
- **Outcome:** accepted.

## E8 — runbook per session

- **Prompt:** "the runbook has to be in battleships/claude/session/20261202-1039-battleships-core bcause runbooks are per session"
- **Agent output:** moved `claude/RUNBOOK.md` to the session folder; updated every reference (README, AI_USAGE, CLAUDE.md, PLAN, DECISIONS D2 → D27, step summaries, `build.gradle.kts`); CLAUDE.md now says a new session copies the latest RUNBOOK.
- **Verification:** `grep` found no remaining `claude/RUNBOOK.md` paths; build still green.
- **Outcome:** accepted.

## E9 — one agent folder

- **Prompt:** "why there is a claude and .claude in this repo? I want only single" (plus: should `task/` and `CLAUDE.md` move into the session?)
- **Agent output:** explained that `.claude/` existed only for slash-command discovery, and that `task/` and `CLAUDE.md` are project-wide, not tied to a session. Recommended keeping them, deleting `.claude/`, and turning the command into a prompt file.
- **Verification:** `grep` found no remaining `.claude` or `claude/commands` references outside history notes; build and Docker image still green.
- **Outcome:** accepted (D28).
- **Side finding:** the Docker rebuild failed because downloading the Gradle distribution timed out (the wrapper's default limit is 10 s). The agent raised `networkTimeout` to 60 s and added a troubleshooting row to the RUNBOOK; the rebuild passed and a container game produced a valid log.

## E10 — first analyst run

- **Prompt:** "run this analyst" (it followed `claude/prompts/analyze-games.md`)
- **Agent output:** `6-analyst/analysis-20261202-1143.md`, with 5 findings ranked F3 → F1 → F2 → F4 (F5 needs no action).
  - Key evidence: 50 shots per game = 30 ship cells + 11.5 hunt misses + 8.6 target misses.
  - The shooter needs +6.5 shots against edge-placed fleets (57.2 vs 50.7).
- **Verification:**
  - Every number comes from a command the report names: a 1000-game simulate, and 20 seeded logs replayed with a classification script.
  - No code was changed.
- **Outcome:** awaiting the developer's accept/reject per finding.

## E11 — second analyst run

- **Prompt:** "run analysis again and then grill me" (it followed `claude/prompts/analyze-games.md`)
- **Agent output:** `6-analyst/analysis-20261202-1151.md`.
  - Seed 1 reproduced run 1 exactly; seed 2 with 2000 games came within ±0.1 shots of it.
  - New findings: F6, a win-% placement mode (each shot is worth about 7 pp against a strong opponent, so placement may matter more than shooting), and F7, anti-density placement.
- **Verification:** numbers come from the two simulate commands named in the report; the 7 pp per shot is an estimate from σ ≈ 4 shots and has to be confirmed with F6. No code was changed.
- **Outcome:** grilling session on F1–F7 follows.
