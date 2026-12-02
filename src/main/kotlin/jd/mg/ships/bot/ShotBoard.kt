package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult

/**
 * What the bot knows about the opponent's board, and the probability map built from it.
 *
 * Deductions from the rules (ships never share an edge):
 * - cells next to a sunk ship are empty;
 * - an unsunk hit can belong only to a ship that also covers every edge-adjacent hit,
 *   so a candidate ship may not end next to a hit it does not cover.
 *
 * Edge-aware hunting: the bot keeps a belief over how strongly the opponent prefers the border. Under a
 * preference `beta`, a ship position is `(1 + beta * borderShare) / (1 + beta * m)` times as likely as under a
 * uniform placer, where `m` is the mean border share of that ship size in uniform random fleets
 * ([UNIFORM_FLEET_BORDER_SHARE]). Each sunk ship's exact position updates the belief by that ratio, and the map
 * weights every hunt placement by the ratio averaged over the belief. Against uniform placers the belief
 * stays near `beta = 0`, so the map stays close to the plain count.
 */
internal class ShotBoard(
    private val targetWeight: Double = BotSettings().targetWeight,
    uniformPrior: Double = BotSettings().uniformPrior,
) {
    private enum class Cell { UNKNOWN, MISS, HIT, SUNK, EMPTY }

    private val cells = Array(BoardGeometry.CELL_COUNT) { Cell.UNKNOWN }
    private val remainingShips = BoardGeometry.FLEET_SIZES.toMutableList()
    private val belief = DoubleArray(EDGE_BETAS.size) { k ->
        if (k == 0) uniformPrior else (1.0 - uniformPrior) / (EDGE_BETAS.size - 1)
    }

    val remainingShipSizes: List<Int> get() = remainingShips.toList()

    /** Belief that the opponent places without an edge preference (`beta = 0`). */
    val uniformBelief: Double get() = belief[0]

    /** How much more likely a ship of [size] with [borderShare] is than under a uniform placer, given the belief. */
    fun edgeWeight(size: Int, borderShare: Double): Double {
        var weight = 0.0
        for (k in EDGE_BETAS.indices) weight += belief[k] * likelihoodRatio(k, size, borderShare)
        return weight
    }

    fun record(shot: Shot) {
        if (!BoardGeometry.isOnBoard(shot.position)) return
        val cell = BoardGeometry.index(shot.position)
        when (shot.result) {
            ShotResult.MISS -> cells[cell] = Cell.MISS
            ShotResult.HIT -> cells[cell] = Cell.HIT
            ShotResult.SUNK -> recordSunk(cell, shot)
        }
    }

    private fun recordSunk(cell: Int, shot: Shot) {
        val shipCells = shot.sunkShip?.let { BoardGeometry.shipCells(it) }
        if (shipCells == null) {
            cells[cell] = Cell.HIT
            return
        }
        shipCells.forEach { cells[it] = Cell.SUNK }
        for (shipCell in shipCells) {
            for (neighbour in BoardGeometry.edgeNeighbours(shipCell)) {
                if (cells[neighbour] == Cell.UNKNOWN) cells[neighbour] = Cell.EMPTY
            }
        }
        updateBelief(shipCells)
        remainingShips.remove(shipCells.size)
    }

    /** Bayes update: how likely was this exact ship position under each edge preference? */
    private fun updateBelief(shipCells: IntArray) {
        val size = shipCells.size
        if (size !in BoardGeometry.FLEET_SIZES) return
        val share = shipCells.count { BoardGeometry.isBorderCell(it) }.toDouble() / size
        var total = 0.0
        for (k in EDGE_BETAS.indices) {
            belief[k] *= likelihoodRatio(k, size, share)
            total += belief[k]
        }
        if (total > 0) for (k in belief.indices) belief[k] /= total
    }

    /** True if the cell may still hold an unhit part of a ship. */
    fun isUnknown(cell: Int): Boolean = cells[cell] == Cell.UNKNOWN

    /** True if the cell holds a hit of a ship that is not sunk yet. */
    fun isOpenHit(cell: Int): Boolean = cells[cell] == Cell.HIT

    /**
     * Score per cell: the weighted number of ways the remaining ships can cover it.
     * With unsunk hits on the board only placements through those hits count (target mode);
     * otherwise every consistent placement counts (hunt mode), weighted by the expected edge preference.
     */
    fun scores(): DoubleArray {
        val hunt = DoubleArray(BoardGeometry.CELL_COUNT)
        val target = DoubleArray(BoardGeometry.CELL_COUNT)
        var targetFound = false
        for (size in remainingShips) {
            for (candidate in BoardGeometry.candidates(size)) {
                val hits = hitsIfConsistent(candidate.cells) ?: continue
                if (hits == 0) {
                    addUnknown(hunt, candidate.cells, edgeWeight(size, candidate.borderShare))
                } else {
                    // No edge weighting here: once a ship is hit, its own cells decide (measured: weighting costs shots).
                    addUnknown(target, candidate.cells, Math.pow(targetWeight, hits.toDouble()))
                    targetFound = true
                }
            }
        }
        return if (targetFound) target else hunt
    }

    /** Number of hits covered by a candidate ship, or `null` if the ship contradicts what we know. */
    fun hitsIfConsistent(shipCells: IntArray): Int? {
        var hits = 0
        for (cell in shipCells) {
            when (cells[cell]) {
                Cell.MISS, Cell.SUNK, Cell.EMPTY -> return null
                Cell.HIT -> hits++
                Cell.UNKNOWN -> Unit
            }
        }
        // A fully hit ship would already have been reported as sunk.
        if (hits == shipCells.size) return null
        for (cell in shipCells) {
            for (neighbour in BoardGeometry.edgeNeighbours(cell)) {
                if (cells[neighbour] == Cell.HIT && neighbour !in shipCells) return null
            }
        }
        return hits
    }

    private fun addUnknown(scores: DoubleArray, shipCells: IntArray, weight: Double) {
        for (cell in shipCells) {
            if (cells[cell] == Cell.UNKNOWN) scores[cell] += weight
        }
    }

    internal companion object {
        /** Edge preferences the bot considers: none, mild, strong, border only. */
        val EDGE_BETAS = doubleArrayOf(0.0, 4.0, 16.0, 64.0)

        /**
         * Mean border share per ship size in uniform random fleets (largest ship placed first, no touching).
         * Higher than on an empty board because small ships are pushed outwards; measured by sampling and
         * checked by `ShotBoardTest`.
         */
        val UNIFORM_FLEET_BORDER_SHARE: Map<Int, Double> = mapOf(2 to 0.489, 3 to 0.405, 4 to 0.325, 5 to 0.252)

        fun likelihoodRatio(k: Int, size: Int, borderShare: Double): Double {
            val beta = EDGE_BETAS[k]
            return (1.0 + beta * borderShare) / (1.0 + beta * UNIFORM_FLEET_BORDER_SHARE.getValue(size))
        }
    }
}
