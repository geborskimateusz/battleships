package jd.mg.ships.engine

import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult

/** One player's own board as tracked by the referee: placed ships and the shots received. */
class Ocean {
    private val ships = mutableListOf<ShipPlacement>()
    private val shipIndexByCell = HashMap<Position, Int>()
    private val hitCells = HashSet<Position>()
    private val shotCells = HashSet<Position>()
    private var sunkShips = 0

    /** Accepted ships in acceptance order. */
    val fleet: List<ShipPlacement> get() = ships.toList()

    val allShipsSunk: Boolean get() = ships.isNotEmpty() && sunkShips == ships.size

    /** Returns why [placement] breaks the rules, or `null` when it may be placed. */
    fun placementError(placement: ShipPlacement, remainingSizes: List<Int>): String? {
        val cells = placement.cells()
        return when {
            placement.size !in remainingSizes -> "size ${placement.size} is not among remaining sizes $remainingSizes"
            cells.any { !it.isOnBoard() } -> "ship does not fit on the board"
            cells.any { it in shipIndexByCell } -> "ship overlaps another ship"
            cells.any { cell -> cell.edgeNeighbours().any { it in shipIndexByCell } } -> "ship shares an edge with another ship"
            else -> null
        }
    }

    /** Places a ship already checked with [placementError]. */
    fun place(placement: ShipPlacement) {
        val cells = placement.cells()
        require(cells.all { it.isOnBoard() && it !in shipIndexByCell }) { "invalid placement $placement" }
        val index = ships.size
        ships += placement
        cells.forEach { shipIndexByCell[it] = index }
    }

    /** Resolves a shot at a cell not shot before. */
    fun receiveShot(position: Position): Shot {
        require(position.isOnBoard()) { "shot $position is off the board" }
        require(shotCells.add(position)) { "cell $position was already shot" }
        val index = shipIndexByCell[position] ?: return Shot(position, ShotResult.MISS)
        hitCells += position
        val ship = ships[index]
        if (ship.cells().any { it !in hitCells }) return Shot(position, ShotResult.HIT)
        sunkShips++
        return Shot(position, ShotResult.SUNK, ship)
    }
}
