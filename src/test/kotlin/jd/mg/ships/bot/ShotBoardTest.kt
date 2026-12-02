package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Direction.HORIZONTAL
import jd.mg.ships.tournament.api.Direction.VERTICAL
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Edge-aware hunting: the belief about the opponent's edge preference, learned from sunk ships. */
class ShotBoardTest {
    private val borderShips = listOf(
        ShipPlacement(2, Position(0, 0), HORIZONTAL),
        ShipPlacement(2, Position(9, 3), VERTICAL),
        ShipPlacement(2, Position(4, 9), HORIZONTAL),
        ShipPlacement(2, Position(0, 6), VERTICAL),
    )
    private val interiorShips = listOf(
        ShipPlacement(2, Position(2, 2), HORIZONTAL),
        ShipPlacement(2, Position(6, 2), VERTICAL),
        ShipPlacement(2, Position(2, 6), HORIZONTAL),
        ShipPlacement(2, Position(6, 6), VERTICAL),
    )

    @Test
    fun `starts from the configured prior`() {
        assertEquals(0.85, ShotBoard(uniformPrior = 0.85).uniformBelief, 1e-9)
    }

    @Test
    fun `ships sunk along the border shift the belief towards an edge preference`() {
        val board = ShotBoard(uniformPrior = 0.85)
        borderShips.forEach { sink(board, it) }
        assertTrue(board.uniformBelief < 0.5, "uniform belief ${board.uniformBelief}")
    }

    @Test
    fun `ships sunk in the interior confirm a uniform placer`() {
        val board = ShotBoard(uniformPrior = 0.85)
        interiorShips.forEach { sink(board, it) }
        assertTrue(board.uniformBelief > 0.95, "uniform belief ${board.uniformBelief}")
    }

    @Test
    fun `with an edge belief the hunt map prefers border cells`() {
        val neutral = ShotBoard(uniformPrior = 1.0)
        val edgeAware = ShotBoard(uniformPrior = 0.85)
        borderShips.forEach { sink(neutral, it); sink(edgeAware, it) }
        val border = BoardGeometry.index(Position(9, 7))
        val centre = BoardGeometry.index(Position(4, 4))
        val neutralRatio = neutral.scores()[border] / neutral.scores()[centre]
        val edgeRatio = edgeAware.scores()[border] / edgeAware.scores()[centre]
        assertTrue(edgeRatio > neutralRatio * 1.2, "border/centre: neutral $neutralRatio, edge-aware $edgeRatio")
    }

    @Test
    fun `turned off, the belief never moves`() {
        val board = ShotBoard(uniformPrior = 1.0)
        borderShips.forEach { sink(board, it) }
        assertEquals(1.0, board.uniformBelief, 1e-9)
    }

    @Test
    fun `uniform-fleet border shares match sampled random fleets`() {
        val planner = FleetPlanner(Random(1), edgeBias = 0.0)
        val sums = mutableMapOf<Int, Double>()
        val counts = mutableMapOf<Int, Int>()
        repeat(3_000) {
            for (ship in planner.plan(emptyList(), BoardGeometry.FLEET_SIZES)!!) {
                val cells = BoardGeometry.shipCells(ship)!!
                sums.merge(ship.size, cells.count { BoardGeometry.isBorderCell(it) }.toDouble() / ship.size, Double::plus)
                counts.merge(ship.size, 1, Int::plus)
            }
        }
        for ((size, expected) in ShotBoard.UNIFORM_FLEET_BORDER_SHARE) {
            val sampled = sums.getValue(size) / counts.getValue(size)
            assertTrue(abs(sampled - expected) < 0.02, "size $size: sampled $sampled, constant $expected")
        }
    }

    private fun sink(board: ShotBoard, ship: ShipPlacement) {
        val cells = BoardGeometry.shipCells(ship)!!
        for (cell in cells.dropLast(1)) board.record(Shot(position(cell), ShotResult.HIT))
        board.record(Shot(position(cells.last()), ShotResult.SUNK, ship))
    }

    private fun position(cell: Int) = Position(cell % BoardGeometry.SIZE, cell / BoardGeometry.SIZE)
}
