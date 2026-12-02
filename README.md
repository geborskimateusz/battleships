# Battleships

A Battleships game and a bot that plays it for a tournament. Each run plays one game, our bot against a bot that shoots at random, and saves the game to a log file (`ships-game-<date>-<time>.log`).

## How good is the bot

We measured it over 2,000 games against bots of different strength.

| Opponent | We win |
|---|---|
| Shoots at random | 100 % |
| Hunts around its hits | 99.95 % |
| Hunts around its hits, searches in a checkerboard pattern | 99.5 % |
| Same, and hides its ships along the edges | 99.35 % |

To sink a whole fleet, our bot needs about **51 shots**. A good conventional bot needs about 70, a random one about 98.

## How the bot works

The bot does no random sampling and no simulation. Before every shot it **counts**, exactly, every way the remaining enemy ships could still fit on the board, and shoots the square that the most of those ways cover. Chance plays a part in only two places: placing our own ships, and choosing between squares with equal scores.

### One shot, step by step

```mermaid
flowchart TD
    A[Our turn] --> B{Is there a hit on a<br/>ship not yet sunk?}
    B -- no --> H["<b>Search</b><br/>For each ship still afloat, list every position<br/>that fits what we know.<br/>Each square scores the number of positions covering it,<br/>adjusted by how much the enemy seems to like edges."]
    B -- yes --> T["<b>Finish it</b><br/>Count only positions that pass through the hits.<br/>Through 1 hit counts ×20, through 2 hits ×400, …"]
    H --> S[Shoot the highest-scoring square<br/>ties: pick one at random]
    T --> S
    S --> R{Result}
    R -- miss --> M[Mark the square empty]
    R -- hit --> X[Mark the square as hit]
    R -- sunk --> K["Mark the ship sunk.<br/>Squares touching it by a side are empty: never shoot them.<br/>Update the guess about the enemy's edge preference."]
    M --> A
    X --> A
    K --> A
```

**Why counting works.** On an empty board, a middle square can be covered by many more ship positions than a corner, so the bot starts near the middle. Every miss rules out every position through that square, and the scores around it drop. Nobody wrote these rules by hand: they come from the counting.

**What "fits what we know" means.** A position is ruled out if it covers a miss, a sunk ship, or a square known to be empty. It is also ruled out if it would touch a hit by a side without covering it, because ships never share a side.

### Placing our own ships

The bot plans the whole fleet at once, biggest ship first. Each ship's position is picked at random, but positions along the border get more weight. That's because bots like ours search the middle first.

### The three settings

All three are in `BotSettings.kt`. The values were chosen by playing thousands of simulated games.

| Setting | Value | What it does |
|---|---|---|
| Edge bias | 4 | Placing our ships: a position fully on the border is 5× as likely to be picked as one in the middle (1 + 4). Half on the border: 3×. |
| Target weight | 20 | Finishing a hit ship: a position through one hit counts 20×, through two hits 400×. The bot stays on a hit ship and lines its shots up along the hits. |
| Starting belief | 0.85 | Learning the opponent. The bot starts 85 % sure the enemy places ships at random, and splits the other 15 % evenly over "mild", "strong" and "border only" edge preference. After each sink it checks how much of the ship sat on the border and shifts the guess. Search scores then lean towards the border by that amount. Against random fleets the guess stays near "random". |

**Speed.** Each move takes under 1 ms, well within the 500 ms limit.

## Run it

You only need Docker:

```bash
docker build -t battleships .                                          # build and run all tests
docker run --rm -v "$PWD:/out" --user "$(id -u):$(id -g)" battleships  # play one game, log saved here
docker run --rm battleships simulate --games=1000                      # play 1,000 games, show statistics
```

With Java 25 installed you can use Gradle instead:

```bash
./gradlew run                                   # play one game
./gradlew run --args="--seed=42"                # replay a specific game
./gradlew test                                  # all tests
./gradlew simulate --args="--help"              # statistics and their options
./gradlew validateLog --args="<log file>"       # check a log matches the tournament format
```

## Handing the bot to the tournament

Copy the folder `src/main/kotlin/jd/mg/ships/bot/` (5 files). The bot's class is `jd.mg.ships.bot.ProbabilityBot`. It uses nothing outside the tournament's own interface and standard Kotlin/Java, and a test checks this.

How the AI assistant was used: [AI_USAGE.md](AI_USAGE.md).
