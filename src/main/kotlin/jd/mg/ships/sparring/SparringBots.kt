package jd.mg.ships.sparring

import jd.mg.ships.engine.Ocean
import jd.mg.ships.engine.Rules
import jd.mg.ships.engine.cells
import jd.mg.ships.engine.edgeNeighbours
import jd.mg.ships.engine.isOnBoard
import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import kotlin.random.Random

/** How a sparring bot lays out its fleet, so our shooting is not tuned to one layout. */
enum class PlacementStyle {
    /** Every valid position equally likely. */
    RANDOM,

    /** Prefers ships touching the board border. */
    EDGES,
}

/**
 * Base for local opponents: a random valid fleet (validated by the engine's own [Ocean])
 * handed out one ship per call. Sparring bots are not part of the tournament submission.
 */
abstract class SparringBot(protected val random: Random, private val placementStyle: PlacementStyle) : Bot {
    private val fleet: List<ShipPlacement> by lazy { randomFleet(random, placementStyle) }

    override fun placeShip(ownFleet: List<ShipPlacement>, remainingShipSizes: List<Int>): ShipPlacement =
        fleet.first { it !in ownFleet }
}

/** Shoots uniformly at random. Baseline: any real strategy must crush it. */
class RandomBot(random: Random, placementStyle: PlacementStyle = PlacementStyle.RANDOM) :
    SparringBot(random, placementStyle) {
    override fun chooseShot(availablePositions: List<Position>): Position = availablePositions.random(random)
}

/**
 * Hunt/target: random (or checkerboard, with [parity]) shots until a hit, then the hit's neighbours,
 * preferring cells that extend a line of hits.
 */
class HuntTargetBot(
    random: Random,
    private val parity: Boolean = false,
    placementStyle: PlacementStyle = PlacementStyle.RANDOM,
) : SparringBot(random, placementStyle) {
    private val openHits = LinkedHashSet<Position>()

    override fun chooseShot(availablePositions: List<Position>): Position {
        val available = availablePositions.toSet()
        val targets = openHits.flatMap { it.edgeNeighbours() }.filter { it in available }.distinct()
        if (targets.isNotEmpty()) {
            val inLine = targets.filter { extendsLine(it) }
            return (inLine.ifEmpty { targets }).random(random)
        }
        if (parity) {
            val checkerboard = availablePositions.filter { (it.x + it.y) % 2 == 0 }
            if (checkerboard.isNotEmpty()) return checkerboard.random(random)
        }
        return availablePositions.random(random)
    }

    override fun onShotResult(shot: Shot) {
        when (shot.result) {
            ShotResult.MISS -> Unit
            ShotResult.HIT -> openHits += shot.position
            ShotResult.SUNK -> shot.sunkShip?.cells()?.let { openHits.removeAll(it.toSet()) }
        }
    }

    /** True if [cell] continues two hits in a row (hit next to it, and another hit beyond that one). */
    private fun extendsLine(cell: Position): Boolean = openHits.any { hit ->
        val dx = hit.x - cell.x
        val dy = hit.y - cell.y
        kotlin.math.abs(dx) + kotlin.math.abs(dy) == 1 && Position(hit.x + dx, hit.y + dy) in openHits
    }
}

/** A random valid fleet in the given style, checked with the referee's rules. */
fun randomFleet(random: Random, style: PlacementStyle): List<ShipPlacement> {
    while (true) {
        val ocean = Ocean()
        val remaining = Rules.FLEET_SIZES.toMutableList()
        for (size in Rules.FLEET_SIZES) {
            val candidates = allPlacements(size).filter { ocean.placementError(it, remaining) == null }
            if (candidates.isEmpty()) break
            val preferred = if (style == PlacementStyle.EDGES) candidates.filter { touchesBorder(it) } else candidates
            val ship = preferred.ifEmpty { candidates }.random(random)
            ocean.place(ship)
            remaining.remove(size)
        }
        if (remaining.isEmpty()) return ocean.fleet
    }
}

private fun allPlacements(size: Int): List<ShipPlacement> = Direction.entries.flatMap { direction ->
    Rules.ALL_POSITIONS.map { ShipPlacement(size, it, direction) }.filter { ship -> ship.cells().all { it.isOnBoard() } }
}

private fun touchesBorder(ship: ShipPlacement): Boolean =
    ship.cells().any { it.x == 0 || it.y == 0 || it.x == Rules.BOARD_SIZE - 1 || it.y == Rules.BOARD_SIZE - 1 }
