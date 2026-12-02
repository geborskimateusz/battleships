package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import kotlin.random.Random

/**
 * Plans a complete, valid fleet at once (placing ship by ship could leave no room for a large ship).
 *
 * Each ship is drawn at random from all valid positions, weighted by `1 + edgeBias * borderShare`
 * where `borderShare` is the fraction of its cells on the board border. Probability-based shooters
 * search the centre first, so a moderate bias towards the border makes our fleet harder to find.
 */
internal class FleetPlanner(private val random: Random, private val edgeBias: Double) {
    /**
     * Returns placements for [sizes] that are valid together with the already accepted [fixed] ships,
     * largest first, or `null` if no layout was found within [MAX_ATTEMPTS].
     */
    fun plan(fixed: List<ShipPlacement>, sizes: List<Int>): List<ShipPlacement>? {
        repeat(MAX_ATTEMPTS) {
            attempt(fixed, sizes)?.let { return it }
        }
        return null
    }

    private fun attempt(fixed: List<ShipPlacement>, sizes: List<Int>): List<ShipPlacement>? {
        val occupied = BooleanArray(BoardGeometry.CELL_COUNT)
        for (ship in fixed) {
            BoardGeometry.shipCells(ship)?.forEach { occupied[it] = true }
        }
        val planned = mutableListOf<ShipPlacement>()
        for (size in sizes.sortedDescending()) {
            val ship = drawShip(size, occupied) ?: return null
            BoardGeometry.shipCells(ship)?.forEach { occupied[it] = true }
            planned += ship
        }
        return planned
    }

    private fun drawShip(size: Int, occupied: BooleanArray): ShipPlacement? {
        val candidates = mutableListOf<ShipPlacement>()
        val weights = mutableListOf<Double>()
        for (direction in Direction.entries) {
            for (y in 0 until BoardGeometry.SIZE) {
                for (x in 0 until BoardGeometry.SIZE) {
                    val cells = BoardGeometry.shipCells(x, y, size, direction) ?: continue
                    if (!fits(cells, occupied)) continue
                    val borderShare = cells.count { BoardGeometry.isBorderCell(it) }.toDouble() / size
                    candidates += ShipPlacement(size, Position(x, y), direction)
                    weights += 1.0 + edgeBias * borderShare
                }
            }
        }
        if (candidates.isEmpty()) return null
        var pick = random.nextDouble() * weights.sum()
        for (i in candidates.indices) {
            pick -= weights[i]
            if (pick < 0) return candidates[i]
        }
        return candidates.last()
    }

    /** No overlap and no shared edge with an occupied cell. */
    private fun fits(cells: IntArray, occupied: BooleanArray): Boolean =
        cells.all { cell -> !occupied[cell] && BoardGeometry.edgeNeighbours(cell).none { occupied[it] } }

    private companion object {
        const val MAX_ATTEMPTS = 1_000
    }
}
