package jd.mg.ships.log

import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Line and file-name format of the game log, as defined by the sample log in the task. */
object GameLogFormat {
    private val LINE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss.SSS", Locale.ROOT)
    private val FILE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.ROOT)

    fun fileName(startedAt: LocalDateTime): String = "ships-game-${FILE_TIME.format(startedAt)}.log"

    fun line(time: LocalTime, message: String): String = "${LINE_TIME.format(time)} $message"

    fun placeShip(placement: ShipPlacement): String = "place-ship: ${ship(placement)}"

    fun shot(shot: Shot): String = "shot: ${shotDetails(shot)}"

    fun enemyShot(shot: Shot): String = "enemy-shot: ${shotDetails(shot)}"

    fun gameOver(won: Boolean, totalShots: Int, enemyTotalShots: Int): String =
        "game-over: result=${if (won) "win" else "loss"} total-shots=$totalShots enemy-total-shots=$enemyTotalShots"

    fun enemyShip(placement: ShipPlacement): String = "enemy-ship: ${ship(placement)}"

    private fun ship(placement: ShipPlacement): String =
        "size=${placement.size} pos=${position(placement.position)} dir=${placement.direction.name.lowercase(Locale.ROOT)}"

    private fun shotDetails(shot: Shot): String = "pos=${position(shot.position)} result=${result(shot)}"

    private fun result(shot: Shot): String = when (shot.result) {
        ShotResult.MISS -> "miss"
        ShotResult.HIT -> "hit"
        ShotResult.SUNK -> "sunk ship-size=${requireNotNull(shot.sunkShip) { "SUNK shot without ship" }.size}"
    }

    private fun position(position: Position): String = "(${position.x},${position.y})"
}
