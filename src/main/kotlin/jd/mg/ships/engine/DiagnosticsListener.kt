package jd.mg.ships.engine

import jd.mg.ships.tournament.api.ShipPlacement
import java.io.PrintStream
import java.util.EnumMap
import java.util.Locale

/**
 * Human-readable game diagnostics for stderr: coin toss, rejected moves, warnings, result and slowest calls.
 * The game log file never contains these lines (it keeps the tournament format).
 */
class DiagnosticsListener(private val out: PrintStream) : GameListener {
    private val slowestCall = EnumMap<PlayerId, Pair<BotCall, Long>>(PlayerId::class.java)

    override fun onGameStarted(firstShooter: PlayerId) {
        out.println("[game] first shooter: $firstShooter")
    }

    override fun onInvalidMove(player: PlayerId, call: BotCall, reason: String) {
        out.println("[invalid] $player ${call.methodName}: $reason")
    }

    override fun onBotWarning(player: PlayerId, call: BotCall, message: String) {
        out.println("[warning] $player ${call.methodName}: $message")
    }

    override fun onBotCall(player: PlayerId, call: BotCall, elapsedNanos: Long) {
        val current = slowestCall[player]
        if (current == null || elapsedNanos > current.second) slowestCall[player] = call to elapsedNanos
    }

    override fun onGameOver(result: GameResult, fleets: Map<PlayerId, List<ShipPlacement>>) {
        out.println(
            "[game] winner: ${result.winner} (${result.reason}), shots: " +
                PlayerId.entries.joinToString { "$it=${result.shotsFired[it]}" },
        )
        slowestCall.forEach { (player, call) ->
            out.println("[latency] $player slowest call: ${call.first.methodName} ${formatMillis(call.second)}")
        }
    }

    private fun formatMillis(nanos: Long): String = String.format(Locale.ROOT, "%.3f ms", nanos / 1_000_000.0)
}
