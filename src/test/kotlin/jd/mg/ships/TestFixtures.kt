package jd.mg.ships

import jd.mg.ships.engine.BotCall
import jd.mg.ships.engine.GameListener
import jd.mg.ships.engine.GameResult
import jd.mg.ships.engine.PlayerId
import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Direction.HORIZONTAL
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot

/** A valid full fleet: rows 0,2,4,6,8, long ships on the left, short ones on the right. */
val STANDARD_FLEET: List<ShipPlacement> = listOf(
    ShipPlacement(5, Position(0, 0), HORIZONTAL),
    ShipPlacement(4, Position(0, 2), HORIZONTAL),
    ShipPlacement(4, Position(0, 4), HORIZONTAL),
    ShipPlacement(3, Position(0, 6), HORIZONTAL),
    ShipPlacement(3, Position(0, 8), HORIZONTAL),
    ShipPlacement(3, Position(6, 0), HORIZONTAL),
    ShipPlacement(2, Position(6, 2), HORIZONTAL),
    ShipPlacement(2, Position(6, 4), HORIZONTAL),
    ShipPlacement(2, Position(6, 6), HORIZONTAL),
    ShipPlacement(2, Position(6, 8), HORIZONTAL),
)

/**
 * Test bot driven by lambdas. Defaults: places [fleet] in order, shoots the first available cell.
 */
class ScriptedBot(
    private val fleet: List<ShipPlacement> = STANDARD_FLEET,
    private val place: (List<ShipPlacement>, List<Int>) -> ShipPlacement = { own, _ -> fleet.first { it !in own } },
    private val shoot: (List<Position>) -> Position = { it.first() },
    private val onResult: (Shot) -> Unit = {},
) : Bot {
    override fun placeShip(ownFleet: List<ShipPlacement>, remainingShipSizes: List<Int>) = place(ownFleet, remainingShipSizes)

    override fun chooseShot(availablePositions: List<Position>) = shoot(availablePositions)

    override fun onShotResult(shot: Shot) = onResult(shot)
}

/** Records every event as a short string, for asserting the order of events. */
class RecordingListener : GameListener {
    val events = mutableListOf<String>()
    var result: GameResult? = null

    override fun onGameStarted(firstShooter: PlayerId) {
        events += "start $firstShooter"
    }

    override fun onShipPlaced(player: PlayerId, placement: ShipPlacement) {
        events += "place $player ${placement.size}"
    }

    override fun onShot(player: PlayerId, shot: Shot) {
        events += "shot $player ${shot.result}"
    }

    override fun onInvalidMove(player: PlayerId, call: BotCall, reason: String) {
        events += "invalid $player ${call.methodName}: $reason"
    }

    override fun onBotWarning(player: PlayerId, call: BotCall, message: String) {
        events += "warning $player ${call.methodName}"
    }

    override fun onGameOver(result: GameResult, fleets: Map<PlayerId, List<ShipPlacement>>) {
        this.result = result
        events += "over ${result.winner} ${result.reason}"
    }

    fun shooters(): List<String> = events.filter { it.startsWith("shot ") }.map { it.split(" ")[1] }

    fun invalid(): List<String> = events.filter { it.startsWith("invalid ") }
}
