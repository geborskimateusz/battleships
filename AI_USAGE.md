# AI usage

**Agent:** Claude Code (Opus 5.5).

I made the decisions. The agent proposed options, wrote the code and ran the measurements. A result was accepted only after tests or simulator numbers confirmed it.

## Workflow

### 1. Grilling session before any code

The agent interviewed me about the design, one decision at a time. For each one it proposed an answer with its reasoning, and I accepted, changed or rejected it. This produced a list of [decisions](claude/session/20261202-1039-battleships-core/0-grilling-plan/DECISIONS.md) with their reasons and a step-by-step [plan](claude/session/20261202-1039-battleships-core/0-grilling-plan/PLAN.md) with a done-criterion for each step. Two examples:

- I asked for an opponent bot driven by a language model. The agent argued against it: one call takes seconds, but the limit is 500 ms per move; results are not repeatable; and thousands of test games would be too slow and costly. We chose a fast simulator with scripted opponents instead.
- Settings such as how strongly our ships prefer the board's edges were to be measured in the simulator, not guessed.

### 2. A session folder as the agent's memory

Every piece of work had its own folder under [`claude/session/`](claude/session/): one for [building the game and bot](claude/session/20261202-1039-battleships-core/), one for [making the bot stronger](claude/session/20261202-1159-bot-strength/). Each held the decisions, the plan, a summary per step (what was built, its numbers, open items), a [runbook](claude/session/20261202-1159-bot-strength/RUNBOOK.md) and a [log of prompts](claude/session/20261202-1039-battleships-core/ai-usage-log.md) and how each result was checked. An entry file pointed the agent to the current session. A new session could start with full context instead of me explaining everything again.

### 3. An analyst prompt to find a stronger strategy

A reusable [prompt](claude/prompts/analyze-games.md) turned the agent into an analyst. It runs the simulator against several opponents, reads the results and proposes improvements, ranked by expected gain. Each proposal had to be proven with numbers before and after.

## Example: from analyst finding to accepted change

**Finding** ([analyst report](claude/session/20261202-1039-battleships-core/6-analyst/analysis-20261202-1143.md)). Our bot needed **57** shots to sink fleets hidden along the border, but **51** for random fleets.

**My acceptance rule,** set in a [grilling session](claude/session/20261202-1159-bot-strength/0-grilling-plan/DECISIONS.md) before any code: the change must help on two simulator seeds, and must not cost more than 0.2 shots against random fleets.

**What the agent built.** The bot keeps a running guess of how much the opponent likes the border, and updates it after every sunk ship.

**How it was checked** ([step summary](claude/session/20261202-1159-bot-strength/3-f1-edge-aware-hunt/SUMMARY.md)). 2,000 simulated games per seed:

| Version | Random fleets | Border fleets | Decision |
|---|---|---|---|
| Before | 50.8 | 57.2 | |
| Attempt 1 | 52.9 | 44.1 | rejected: +2.1 on random |
| Attempt 2 | 51.1 | 48.4 | rejected: +0.35 on random |
| **Attempt 3** | **50.9** | **52.1** | **accepted** |

The agent found the cause of the first failure by measurement: in real random fleets, small ships touch the border more often than on an empty board. It built that measured value into the bot and added a test that re-measures it.

**What I rejected.** In the same session the agent proposed another change that looked 0.5 shots better. Two new tests showed it sometimes shot far from a fresh hit. The corrected version gained only 0.17 shots, below the bar, so it was removed ([summary](claude/session/20261202-1159-bot-strength/5-f2-fleet-sampler/SUMMARY.md)).

## How the agent's output is checked

- **The build is the gate.** `./gradlew build` and `docker build` fail if any test fails.
- **The tests are tested.** The agent broke rules on purpose (ships sharing a side, a forbidden import in the bot) to confirm the tests catch it.
- **The bot is safe to copy.** A test fails if the bot uses anything except the tournament interface and the standard library.
- **Strategy claims come with numbers** from the simulator, before and after.
