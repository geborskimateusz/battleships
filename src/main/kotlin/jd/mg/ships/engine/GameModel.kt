package jd.mg.ships.engine

import java.time.Duration

enum class PlayerId {
    PLAYER_1,
    PLAYER_2,
    ;

    val opponent: PlayerId get() = if (this == PLAYER_1) PLAYER_2 else PLAYER_1
}

/** The `Bot` method the engine called. */
enum class BotCall(val methodName: String) {
    PLACE_SHIP("placeShip"),
    CHOOSE_SHOT("chooseShot"),
    ON_SHOT_RESULT("onShotResult"),
}

enum class GameEndReason {
    /** The winner sank the whole enemy fleet. */
    ALL_SHIPS_SUNK,

    /** The loser made [GameConfig.maxConsecutiveInvalidMoves] invalid moves in a row. */
    INVALID_MOVES,

    /** The loser exceeded [GameConfig.moveTimeout] on a single call. */
    TIMEOUT,
}

data class GameResult(
    val winner: PlayerId,
    val reason: GameEndReason,
    val firstShooter: PlayerId,
    val shotsFired: Map<PlayerId, Int>,
) {
    val loser: PlayerId get() = winner.opponent
}

data class GameConfig(
    val moveTimeout: Duration = Rules.MOVE_TIMEOUT,
    val maxConsecutiveInvalidMoves: Int = Rules.MAX_CONSECUTIVE_INVALID_MOVES,
)
