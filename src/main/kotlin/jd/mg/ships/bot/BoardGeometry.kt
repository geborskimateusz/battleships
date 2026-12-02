package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement

/**
 * Board constants and cell arithmetic for the bot. Cells are addressed by index `y * SIZE + x`.
 * Self-contained on purpose: the bot package must not depend on the engine.
 */
internal object BoardGeometry {
    const val SIZE = 10
    const val CELL_COUNT = SIZE * SIZE
    val FLEET_SIZES: List<Int> = listOf(5, 4, 4, 3, 3, 3, 2, 2, 2, 2)

    fun index(x: Int, y: Int): Int = y * SIZE + x

    fun index(position: Position): Int = index(position.x, position.y)

    fun isOnBoard(position: Position): Boolean = position.x in 0 until SIZE && position.y in 0 until SIZE

    /** Cell indices of a ship starting at ([x],[y]), or `null` if it does not fit on the board. */
    fun shipCells(x: Int, y: Int, size: Int, direction: Direction): IntArray? {
        val horizontal = direction == Direction.HORIZONTAL
        val endX = if (horizontal) x + size - 1 else x
        val endY = if (horizontal) y else y + size - 1
        if (x < 0 || y < 0 || endX >= SIZE || endY >= SIZE) return null
        return IntArray(size) { offset -> if (horizontal) index(x + offset, y) else index(x, y + offset) }
    }

    fun shipCells(placement: ShipPlacement): IntArray? =
        shipCells(placement.position.x, placement.position.y, placement.size, placement.direction)

    /** Indices of cells sharing an edge with [cell]. */
    fun edgeNeighbours(cell: Int): IntArray {
        val x = cell % SIZE
        val y = cell / SIZE
        val result = IntArray(4)
        var count = 0
        if (x > 0) result[count++] = cell - 1
        if (x < SIZE - 1) result[count++] = cell + 1
        if (y > 0) result[count++] = cell - SIZE
        if (y < SIZE - 1) result[count++] = cell + SIZE
        return result.copyOf(count)
    }

    /** Every on-board placement of a ship of [size], with its cells and border share; computed once. */
    fun candidates(size: Int): List<Candidate> = CANDIDATES_BY_SIZE.getValue(size)

    private val CANDIDATES_BY_SIZE: Map<Int, List<Candidate>> = FLEET_SIZES.distinct().associateWith { size ->
        val result = mutableListOf<Candidate>()
        for (direction in Direction.entries) {
            for (y in 0 until SIZE) {
                for (x in 0 until SIZE) {
                    val cells = shipCells(x, y, size, direction) ?: continue
                    val borderShare = cells.count { isBorderCell(it) }.toDouble() / size
                    result += Candidate(ShipPlacement(size, Position(x, y), direction), cells, borderShare)
                }
            }
        }
        result
    }

    fun isBorderCell(cell: Int): Boolean {
        val x = cell % SIZE
        val y = cell / SIZE
        return x == 0 || y == 0 || x == SIZE - 1 || y == SIZE - 1
    }
}

/** One possible position of a ship: its placement, cell indices and the fraction of cells on the board border. */
internal class Candidate(val placement: ShipPlacement, val cells: IntArray, val borderShare: Double)
