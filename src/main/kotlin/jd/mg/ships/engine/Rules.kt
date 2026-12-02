package jd.mg.ships.engine

import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import java.time.Duration

/**
 * Tournament rules as enforced by the referee.
 *
 * The copyable bot (`jd.mg.ships.bot`) keeps its own copy of these constants on purpose:
 * the referee must validate moves independently of the bot it judges.
 */
object Rules {
    const val BOARD_SIZE = 10
    val FLEET_SIZES: List<Int> = listOf(5, 4, 4, 3, 3, 3, 2, 2, 2, 2)
    const val MAX_CONSECUTIVE_INVALID_MOVES = 3
    val MOVE_TIMEOUT: Duration = Duration.ofMillis(500)

    /** Every board cell in row-major order: (0,0), (1,0) … (9,9). */
    val ALL_POSITIONS: List<Position> =
        (0 until BOARD_SIZE).flatMap { y -> (0 until BOARD_SIZE).map { x -> Position(x, y) } }
}

fun Position.isOnBoard(): Boolean = x in 0 until Rules.BOARD_SIZE && y in 0 until Rules.BOARD_SIZE

/** Cells sharing an edge with this one, limited to the board. */
fun Position.edgeNeighbours(): List<Position> =
    listOf(Position(x - 1, y), Position(x + 1, y), Position(x, y - 1), Position(x, y + 1)).filter { it.isOnBoard() }

/** Cells covered by the ship, starting at [ShipPlacement.position]; may include off-board cells for invalid placements. */
fun ShipPlacement.cells(): List<Position> = (0 until size).map { offset ->
    when (direction) {
        Direction.HORIZONTAL -> Position(position.x + offset, position.y)
        Direction.VERTICAL -> Position(position.x, position.y + offset)
    }
}
