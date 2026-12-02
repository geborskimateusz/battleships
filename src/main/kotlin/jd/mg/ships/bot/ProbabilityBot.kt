package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import kotlin.random.Random

/**
 * Tournament bot.
 *
 * - Placement: plans the whole fleet on the first call ([FleetPlanner]) and returns one ship per call;
 *   re-plans if the accepted ships differ from the plan or a proposal was rejected.
 * - Shooting: fires at the cell with the highest probability score ([ShotBoard]); ties are broken at random.
 *
 * Strategy parameters come from [BotSettings]; the defaults are tuned with the simulator.
 * Every call is bounded (at most 10 ships x 200 positions per shot), well under the 500 ms move limit.
 * Depends only on the tournament API and the Kotlin standard library, so the package can be copied as is.
 */
class ProbabilityBot(private val random: Random, settings: BotSettings) : Bot {
    constructor() : this(Random.Default, BotSettings())

    constructor(random: Random) : this(random, BotSettings())

    private val planner = FleetPlanner(random, settings.edgeBias)
    private val board = ShotBoard(settings.targetWeight, settings.uniformPrior)
    private var pendingShips: List<ShipPlacement> = emptyList()
    private var lastProposal: ShipPlacement? = null

    override fun placeShip(ownFleet: List<ShipPlacement>, remainingShipSizes: List<Int>): ShipPlacement {
        val rejected = lastProposal?.let { it !in ownFleet } ?: false
        pendingShips = pendingShips.filter { it !in ownFleet }
        if (rejected || pendingShips.map { it.size }.sorted() != remainingShipSizes.sorted()) {
            pendingShips = planner.plan(ownFleet, remainingShipSizes).orEmpty()
        }
        val proposal = pendingShips.firstOrNull()
            ?: ShipPlacement(remainingShipSizes.first(), Position(0, 0), Direction.HORIZONTAL)
        lastProposal = proposal
        return proposal
    }

    override fun chooseShot(availablePositions: List<Position>): Position {
        require(availablePositions.isNotEmpty()) { "no position available to shoot" }
        val scores = board.scores()
        var best = mutableListOf<Position>()
        var bestScore = Double.NEGATIVE_INFINITY
        for (position in availablePositions) {
            val score = if (BoardGeometry.isOnBoard(position)) scores[BoardGeometry.index(position)] else continue
            if (score > bestScore) {
                bestScore = score
                best = mutableListOf(position)
            } else if (score == bestScore) {
                best += position
            }
        }
        return if (best.isEmpty()) availablePositions.random(random) else best.random(random)
    }

    override fun onShotResult(shot: Shot) {
        board.record(shot)
    }
}
