package jd.mg.ships.engine

import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Position
import kotlin.random.Random

/**
 * Referee for one game between two bots. Single use: create a new [Game] (and new bots) for every game.
 *
 * Flow: coin toss for the first shooter → player 1 places its fleet → player 2 places its fleet →
 * players alternate shots until one fleet is sunk. After an invalid move the same player tries again;
 * [GameConfig.maxConsecutiveInvalidMoves] in a row, or one call over [GameConfig.moveTimeout], loses the game.
 * A bot exception counts as an invalid move.
 */
class Game(
    private val player1: Bot,
    private val player2: Bot,
    private val random: Random,
    private val listener: GameListener = GameListener.NONE,
    private val config: GameConfig = GameConfig(),
) {
    private var played = false

    fun play(): GameResult {
        check(!played) { "a Game can be played only once" }
        played = true
        return BotInvoker(config.moveTimeout).use { invoker ->
            val players = mapOf(
                PlayerId.PLAYER_1 to PlayerState(PlayerId.PLAYER_1, player1),
                PlayerId.PLAYER_2 to PlayerState(PlayerId.PLAYER_2, player2),
            )
            val firstShooter = if (random.nextBoolean()) PlayerId.PLAYER_1 else PlayerId.PLAYER_2
            listener.onGameStarted(firstShooter)
            val result = Match(invoker, players, firstShooter).play()
            listener.onGameOver(result, players.mapValues { (_, state) -> state.ocean.fleet })
            result
        }
    }

    private class PlayerState(val id: PlayerId, val bot: Bot) {
        val ocean = Ocean()
        val remainingSizes = Rules.FLEET_SIZES.toMutableList()

        /** Opponent cells not shot yet, in row-major order. */
        val targets = LinkedHashSet(Rules.ALL_POSITIONS)
        var shotsFired = 0
        var consecutiveInvalidMoves = 0
    }

    private sealed interface Move<out T> {
        data class Valid<T>(val value: T) : Move<T>

        data class Invalid(val reason: String) : Move<Nothing>

        data object TimedOut : Move<Nothing>
    }

    private inner class Match(
        private val invoker: BotInvoker,
        private val players: Map<PlayerId, PlayerState>,
        private val firstShooter: PlayerId,
    ) {
        fun play(): GameResult {
            for (id in PlayerId.entries) {
                placeFleet(players.getValue(id))?.let { return it }
            }
            var shooter = players.getValue(firstShooter)
            while (true) {
                val defender = players.getValue(shooter.id.opponent)
                takeTurn(shooter, defender)?.let { return it }
                shooter = defender
            }
        }

        /** Returns the game result if the player forfeits while placing, otherwise `null`. */
        private fun placeFleet(player: PlayerState): GameResult? {
            while (player.remainingSizes.isNotEmpty()) {
                val fleet = player.ocean.fleet
                val remaining = player.remainingSizes.toList()
                when (val move = callBot(player, BotCall.PLACE_SHIP) { player.bot.placeShip(fleet, remaining) }) {
                    Move.TimedOut -> return forfeit(player, GameEndReason.TIMEOUT)
                    is Move.Invalid -> rejectMove(player, BotCall.PLACE_SHIP, move.reason)?.let { return it }
                    is Move.Valid -> {
                        val placement = move.value
                        val error = player.ocean.placementError(placement, remaining)
                        if (error != null) {
                            rejectMove(player, BotCall.PLACE_SHIP, "$error: $placement")?.let { return it }
                        } else {
                            player.ocean.place(placement)
                            player.remainingSizes.remove(placement.size)
                            player.consecutiveInvalidMoves = 0
                            listener.onShipPlaced(player.id, placement)
                        }
                    }
                }
            }
            return null
        }

        /** One valid shot by [shooter]; returns the game result if the game ended, otherwise `null`. */
        private fun takeTurn(shooter: PlayerState, defender: PlayerState): GameResult? {
            while (true) {
                val available = shooter.targets.toList()
                when (val move = callBot(shooter, BotCall.CHOOSE_SHOT) { shooter.bot.chooseShot(available) }) {
                    Move.TimedOut -> return forfeit(shooter, GameEndReason.TIMEOUT)
                    is Move.Invalid -> rejectMove(shooter, BotCall.CHOOSE_SHOT, move.reason)?.let { return it }
                    is Move.Valid -> {
                        val position = move.value
                        if (position !in shooter.targets) {
                            rejectMove(shooter, BotCall.CHOOSE_SHOT, shotError(position))?.let { return it }
                            continue
                        }
                        return resolveShot(shooter, defender, position)
                    }
                }
            }
        }

        private fun resolveShot(shooter: PlayerState, defender: PlayerState, position: Position): GameResult? {
            shooter.targets.remove(position)
            shooter.shotsFired++
            shooter.consecutiveInvalidMoves = 0
            val shot = defender.ocean.receiveShot(position)
            listener.onShot(shooter.id, shot)
            if (defender.ocean.allShipsSunk) return result(shooter.id, GameEndReason.ALL_SHIPS_SUNK)
            return when (val notified = callBot(shooter, BotCall.ON_SHOT_RESULT) { shooter.bot.onShotResult(shot) }) {
                Move.TimedOut -> forfeit(shooter, GameEndReason.TIMEOUT)
                is Move.Invalid -> {
                    listener.onBotWarning(shooter.id, BotCall.ON_SHOT_RESULT, notified.reason)
                    null
                }
                is Move.Valid -> null
            }
        }

        private fun shotError(position: Position): String =
            if (position.isOnBoard()) "cell $position was already shot" else "shot $position is off the board"

        private fun <T> callBot(player: PlayerState, call: BotCall, action: () -> T): Move<T> {
            val outcome = invoker.invoke(action)
            listener.onBotCall(player.id, call, outcome.elapsedNanos)
            return when (outcome) {
                is BotInvoker.Outcome.TimedOut -> Move.TimedOut
                is BotInvoker.Outcome.Threw ->
                    Move.Invalid("threw ${outcome.error::class.simpleName}: ${outcome.error.message}")
                // A bot written in Java can return null despite the Kotlin signature.
                is BotInvoker.Outcome.Returned ->
                    if ((outcome.value as Any?) == null) Move.Invalid("returned null") else Move.Valid(outcome.value)
            }
        }

        /** Records an invalid move; returns the result if it was one too many, otherwise `null`. */
        private fun rejectMove(player: PlayerState, call: BotCall, reason: String): GameResult? {
            player.consecutiveInvalidMoves++
            listener.onInvalidMove(player.id, call, reason)
            return if (player.consecutiveInvalidMoves >= config.maxConsecutiveInvalidMoves) {
                forfeit(player, GameEndReason.INVALID_MOVES)
            } else {
                null
            }
        }

        private fun forfeit(loser: PlayerState, reason: GameEndReason): GameResult = result(loser.id.opponent, reason)

        private fun result(winner: PlayerId, reason: GameEndReason) = GameResult(
            winner = winner,
            reason = reason,
            firstShooter = firstShooter,
            shotsFired = players.mapValues { (_, state) -> state.shotsFired },
        )
    }
}
