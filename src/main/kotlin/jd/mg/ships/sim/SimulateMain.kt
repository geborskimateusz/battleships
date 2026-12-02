package jd.mg.ships.sim

import jd.mg.ships.bot.BotSettings
import jd.mg.ships.bot.ProbabilityBot
import jd.mg.ships.cli.CliArgs
import jd.mg.ships.sparring.HuntTargetBot
import jd.mg.ships.sparring.PlacementStyle
import jd.mg.ships.sparring.RandomBot
import java.util.Locale
import kotlin.system.exitProcess

private val DEFAULTS = BotSettings()

private val USAGE = """usage: ./gradlew simulate [--args="--games=<n> --seed=<n> --mode=<m> [bot settings]"]
  --games=<n>          games per row (default 1000)
  --seed=<n>           master seed (default 1); same seed = same games
  --mode=<m>           all (default) | match: full games vs sparring bots | shooting: shots to sink a fleet |
                       placement: shots the enemy needs per edge bias | placement-match: win % per edge bias
Bot settings for ProbabilityBot (player 1 / shooter); unset = BotSettings default:
  --edge-bias=<b>      placement edge bias (default ${DEFAULTS.edgeBias})
  --target-weight=<w>  weight base for placements through hits (default ${DEFAULTS.targetWeight})
  --uniform-prior=<p>  prior belief in a uniform placer; 1 = edge-aware hunting off (default ${DEFAULTS.uniformPrior})
Shooting mode:
  --placer=<p>         who places the target fleet: random (default) | edges | planner (our own planner)"""

private val SETTING_OPTIONS = setOf("edge-bias", "target-weight", "uniform-prior")

/** Fleet placers for shooting mode: uniform, border-only, and our own planner (mild edge bias). */
private val PLACERS: Map<String, BotFactory> = mapOf(
    "random" to { r -> RandomBot(r) },
    "edges" to { r -> RandomBot(r, PlacementStyle.EDGES) },
    "planner" to { r -> ProbabilityBot(r) },
)

/** Sparring opponents, weakest first. */
private val OPPONENTS: List<Pair<String, BotFactory>> = listOf(
    "random" to { r -> RandomBot(r) },
    "hunt-target" to { r -> HuntTargetBot(r) },
    "parity" to { r -> HuntTargetBot(r, parity = true) },
    "parity-edges" to { r -> HuntTargetBot(r, parity = true, placementStyle = PlacementStyle.EDGES) },
)

private val EDGE_BIASES = listOf(0.0, 1.0, 2.0, 4.0, 8.0, 16.0, 32.0)

/** Prints Markdown tables to stdout, so reports can be pasted into docs. */
fun main(args: Array<String>) {
    val options = try {
        CliArgs.parse(args, setOf("games", "seed", "mode", "placer", "help") + SETTING_OPTIONS)
    } catch (e: IllegalArgumentException) {
        System.err.println("error: ${e.message}\n$USAGE")
        exitProcess(2)
    }
    if (options.has("help")) {
        System.err.println(USAGE)
        return
    }
    val games = options.int("games") ?: 1000
    val seed = options.long("seed") ?: 1L
    val mode = options.string("mode") ?: "all"
    val settings = try {
        settingsFrom(options)
    } catch (e: IllegalArgumentException) {
        System.err.println("error: ${e.message}\n$USAGE")
        exitProcess(2)
    }
    val probability: BotFactory = { r -> ProbabilityBot(r, settings) }
    val simulator = Simulator()

    val changed = SETTING_OPTIONS.filter { options.has(it) }.joinToString(" ") { "$it=${options.string(it)}" }
    println("# Simulation: games=$games seed=$seed ${changed.ifEmpty { "default settings" }}")
    if (mode == "all" || mode == "match") printMatches(simulator, games, seed, probability)
    val placerName = options.string("placer") ?: "random"
    val placer = PLACERS[placerName] ?: run {
        System.err.println("error: unknown placer '$placerName'\n$USAGE")
        exitProcess(2)
    }
    if (mode == "all" || mode == "shooting") printShooting(simulator, games, seed, probability, placerName, placer)
    if (mode == "all" || mode == "placement") printPlacement(simulator, games, seed)
    if (mode == "placement-match") printPlacementMatch(simulator, games, seed)
}

private fun settingsFrom(options: CliArgs): BotSettings {
    fun double(name: String, default: Double): Double = options.string(name)?.let {
        it.toDoubleOrNull() ?: throw IllegalArgumentException("--$name must be a number, got '$it'")
    } ?: default
    return BotSettings(
        edgeBias = double("edge-bias", DEFAULTS.edgeBias),
        targetWeight = double("target-weight", DEFAULTS.targetWeight),
        uniformPrior = double("uniform-prior", DEFAULTS.uniformPrior),
    )
}

private fun printMatches(simulator: Simulator, games: Int, seed: Long, probability: BotFactory) {
    println("\n## Full games: ProbabilityBot (player 1) vs opponent\n")
    println("| opponent | win % | avg shots in wins | end reasons | invalid moves | p50 ms | p99 ms | max ms |")
    println("|---|---|---|---|---|---|---|---|")
    for ((name, opponent) in OPPONENTS + ("probability" to probability)) {
        val r = simulator.match(games, seed, probability, opponent)
        println(
            "| $name | ${fmt(100.0 * r.wins / r.games)} | ${fmt(r.averageShotsInWins)} | ${r.endReasons} | " +
                "${r.invalidMoves} | ${fmt(r.latency.p50Millis)} | ${fmt(r.latency.p99Millis)} | ${fmt(r.latency.maxMillis)} |",
        )
    }
}

private fun printShooting(
    simulator: Simulator,
    games: Int,
    seed: Long,
    probability: BotFactory,
    placerName: String,
    placer: BotFactory,
) {
    println("\n## Shooting: shots to sink a fleet placed by '$placerName' (lower is better)\n")
    println("| shooter | avg | median | p90 | worst | max ms |")
    println("|---|---|---|---|---|---|")
    for ((name, shooter) in OPPONENTS.filter { it.first != "parity-edges" } + ("probability" to probability)) {
        val r = simulator.shooting(games, seed, shooter, placer)
        println("| $name | ${fmt(r.average)} | ${r.median} | ${r.p90} | ${r.worst} | ${fmt(r.latency.maxMillis)} |")
    }
}

private fun printPlacement(simulator: Simulator, games: Int, seed: Long) {
    println("\n## Placement: shots the enemy needs to sink our fleet, per edge bias (higher is better; probability shooter = uniform hunting)\n")
    println("| edge bias | vs probability shooter | vs parity shooter |")
    println("|---|---|---|")
    for (bias in EDGE_BIASES) {
        val placer: BotFactory = { r -> ProbabilityBot(r, BotSettings(edgeBias = bias)) }
        val vsProbability = simulator.shooting(games, seed, { r -> ProbabilityBot(r, BotSettings(uniformPrior = 1.0)) }, placer)
        val vsParity = simulator.shooting(games, seed, { r -> HuntTargetBot(r, parity = true) }, placer)
        println("| ${fmt(bias)} | ${fmt(vsProbability.average)} | ${fmt(vsParity.average)} |")
    }
}

/**
 * Win % of ProbabilityBot with edge bias b (player 1) against a copy with default settings (or a sparring
 * shooter). Both sides shoot alike, so the difference comes from player 1's placement.
 */
private fun printPlacementMatch(simulator: Simulator, games: Int, seed: Long) {
    val shooters: List<Pair<String, BotFactory>> = listOf(
        "uniform" to { r -> ProbabilityBot(r, BotSettings(uniformPrior = 1.0)) },
        "edge-aware" to { r -> ProbabilityBot(r) },
        "parity" to { r -> HuntTargetBot(r, parity = true) },
    )
    println("\n## Placement match: win % of our bot with edge bias b vs opponent shooter (higher is better)\n")
    println("| edge bias | " + shooters.joinToString(" | ") { "win % vs ${it.first}" } + " |")
    println("|---|" + shooters.joinToString("") { "---|" })
    for (bias in PLACEMENT_MATCH_BIASES) {
        val player: BotFactory = { r -> ProbabilityBot(r, BotSettings(edgeBias = bias)) }
        val cells = shooters.map { (_, opponent) ->
            val r = simulator.match(games, seed, player, opponent)
            fmt(100.0 * r.wins / r.games)
        }
        println("| ${fmt(bias)} | ${cells.joinToString(" | ")} |")
    }
}

private val PLACEMENT_MATCH_BIASES = listOf(0.0, 2.0, 4.0, 8.0, 16.0, 32.0)

private fun fmt(value: Double): String = String.format(Locale.ROOT, "%.2f", value)
