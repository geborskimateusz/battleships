package jd.mg.ships.sim

import jd.mg.ships.engine.BotCall
import jd.mg.ships.engine.Game
import jd.mg.ships.engine.GameConfig
import jd.mg.ships.engine.GameEndReason
import jd.mg.ships.engine.GameListener
import jd.mg.ships.engine.Ocean
import jd.mg.ships.engine.PlayerId
import jd.mg.ships.engine.Rules
import jd.mg.ships.tournament.api.Bot
import kotlin.random.Random

/** Creates a fresh bot for one game from a seeded random source. */
typealias BotFactory = (Random) -> Bot

/** Result of many full games of player 1 vs player 2 through the real referee. */
data class MatchReport(
    val games: Int,
    val wins: Int,
    val endReasons: Map<GameEndReason, Int>,
    val invalidMoves: Int,
    val averageShotsInWins: Double,
    val latency: LatencyStats,
)

/** Shots a shooter needed to sink a whole fleet, over many fleets. */
data class ShootingReport(val games: Int, val average: Double, val median: Int, val p90: Int, val worst: Int, val latency: LatencyStats)

data class LatencyStats(val p50Millis: Double, val p99Millis: Double, val maxMillis: Double) {
    companion object {
        fun of(nanos: List<Long>): LatencyStats {
            if (nanos.isEmpty()) return LatencyStats(0.0, 0.0, 0.0)
            val sorted = nanos.sorted()
            fun percentile(p: Double) = sorted[((sorted.size - 1) * p).toInt()] / 1_000_000.0
            return LatencyStats(percentile(0.5), percentile(0.99), sorted.last() / 1_000_000.0)
        }
    }
}

/** Runs many games without writing logs. Deterministic for a given seed (latency aside). */
class Simulator(private val config: GameConfig = GameConfig()) {
    /** Full games through [Game] (threads, timeouts, validation), player 1 = [player]. */
    fun match(games: Int, seed: Long, player: BotFactory, opponent: BotFactory): MatchReport {
        val seeds = Random(seed)
        var wins = 0
        var invalidMoves = 0
        val shotsInWins = mutableListOf<Int>()
        val endReasons = mutableMapOf<GameEndReason, Int>()
        val latencies = ArrayList<Long>()
        repeat(games) {
            val listener = object : GameListener {
                override fun onInvalidMove(player: PlayerId, call: BotCall, reason: String) {
                    invalidMoves++
                }

                override fun onBotCall(player: PlayerId, call: BotCall, elapsedNanos: Long) {
                    if (player == PlayerId.PLAYER_1) latencies += elapsedNanos
                }
            }
            val result = Game(
                player(Random(seeds.nextLong())),
                opponent(Random(seeds.nextLong())),
                Random(seeds.nextLong()),
                listener,
                config,
            ).play()
            endReasons.merge(result.reason, 1, Int::plus)
            if (result.winner == PlayerId.PLAYER_1) {
                wins++
                shotsInWins += result.shotsFired.getValue(PlayerId.PLAYER_1)
            }
        }
        return MatchReport(
            games = games,
            wins = wins,
            endReasons = endReasons,
            invalidMoves = invalidMoves,
            averageShotsInWins = shotsInWins.average().takeUnless { it.isNaN() } ?: 0.0,
            latency = LatencyStats.of(latencies),
        )
    }

    /**
     * Shooting efficiency without an opponent shooting back: [shooter] fires at a fleet placed by [placer]
     * until it is sunk. Measures shooting (fixed placer) or placement (fixed shooter).
     */
    fun shooting(games: Int, seed: Long, shooter: BotFactory, placer: BotFactory): ShootingReport {
        val seeds = Random(seed)
        val latencies = ArrayList<Long>()
        val shots = List(games) {
            val ocean = placeFleet(placer(Random(seeds.nextLong())))
            shotsToSink(shooter(Random(seeds.nextLong())), ocean, latencies)
        }.sorted()
        return ShootingReport(
            games = games,
            average = shots.average(),
            median = shots[shots.size / 2],
            p90 = shots[((shots.size - 1) * 0.9).toInt()],
            worst = shots.last(),
            latency = LatencyStats.of(latencies),
        )
    }

    private fun placeFleet(placer: Bot): Ocean {
        val ocean = Ocean()
        val remaining = Rules.FLEET_SIZES.toMutableList()
        while (remaining.isNotEmpty()) {
            val ship = placer.placeShip(ocean.fleet, remaining.toList())
            val error = ocean.placementError(ship, remaining)
            check(error == null) { "placer produced an invalid ship: $error" }
            ocean.place(ship)
            remaining.remove(ship.size)
        }
        return ocean
    }

    private fun shotsToSink(shooter: Bot, ocean: Ocean, latencies: MutableList<Long>): Int {
        val available = LinkedHashSet(Rules.ALL_POSITIONS)
        var shots = 0
        while (!ocean.allShipsSunk) {
            val start = System.nanoTime()
            val position = shooter.chooseShot(available.toList())
            latencies += System.nanoTime() - start
            check(available.remove(position)) { "shooter picked an unavailable cell $position" }
            shots++
            shooter.onShotResult(ocean.receiveShot(position))
        }
        return shots
    }
}
