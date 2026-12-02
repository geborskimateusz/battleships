package jd.mg.ships.engine

import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot

/** Observer of a game. Every method has a no-op default, so implementations override only what they need. */
interface GameListener {
    fun onGameStarted(firstShooter: PlayerId) {}

    fun onShipPlaced(player: PlayerId, placement: ShipPlacement) {}

    fun onShot(player: PlayerId, shot: Shot) {}

    /** A move was rejected; the same player tries again unless the limit is reached. */
    fun onInvalidMove(player: PlayerId, call: BotCall, reason: String) {}

    /** A call failed without being a move (e.g. `onShotResult` threw); the game goes on. */
    fun onBotWarning(player: PlayerId, call: BotCall, message: String) {}

    /** Wall-clock time of every bot call, timeouts included. */
    fun onBotCall(player: PlayerId, call: BotCall, elapsedNanos: Long) {}

    fun onGameOver(result: GameResult, fleets: Map<PlayerId, List<ShipPlacement>>) {}

    companion object {
        val NONE: GameListener = object : GameListener {}
    }
}

/** Forwards every event to [listeners] in order. */
class CompositeGameListener(private val listeners: List<GameListener>) : GameListener {
    constructor(vararg listeners: GameListener) : this(listeners.toList())

    override fun onGameStarted(firstShooter: PlayerId) = listeners.forEach { it.onGameStarted(firstShooter) }

    override fun onShipPlaced(player: PlayerId, placement: ShipPlacement) =
        listeners.forEach { it.onShipPlaced(player, placement) }

    override fun onShot(player: PlayerId, shot: Shot) = listeners.forEach { it.onShot(player, shot) }

    override fun onInvalidMove(player: PlayerId, call: BotCall, reason: String) =
        listeners.forEach { it.onInvalidMove(player, call, reason) }

    override fun onBotWarning(player: PlayerId, call: BotCall, message: String) =
        listeners.forEach { it.onBotWarning(player, call, message) }

    override fun onBotCall(player: PlayerId, call: BotCall, elapsedNanos: Long) =
        listeners.forEach { it.onBotCall(player, call, elapsedNanos) }

    override fun onGameOver(result: GameResult, fleets: Map<PlayerId, List<ShipPlacement>>) =
        listeners.forEach { it.onGameOver(result, fleets) }
}
