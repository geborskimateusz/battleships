package jd.mg.ships.log

import jd.mg.ships.engine.GameListener
import jd.mg.ships.engine.GameResult
import jd.mg.ships.engine.PlayerId
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import java.io.Writer
import java.nio.file.Files
import java.nio.file.Path
import java.time.Clock
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Writes the game log from player 1's perspective. Each line is flushed immediately,
 * so a crashed game still leaves the moves played so far.
 */
class GameLogWriter(private val out: Writer, private val clock: Clock) : GameListener {
    override fun onShipPlaced(player: PlayerId, placement: ShipPlacement) {
        if (player == PlayerId.PLAYER_1) write(GameLogFormat.placeShip(placement))
    }

    override fun onShot(player: PlayerId, shot: Shot) {
        write(if (player == PlayerId.PLAYER_1) GameLogFormat.shot(shot) else GameLogFormat.enemyShot(shot))
    }

    override fun onGameOver(result: GameResult, fleets: Map<PlayerId, List<ShipPlacement>>) {
        write(
            GameLogFormat.gameOver(
                won = result.winner == PlayerId.PLAYER_1,
                totalShots = result.shotsFired.getValue(PlayerId.PLAYER_1),
                enemyTotalShots = result.shotsFired.getValue(PlayerId.PLAYER_2),
            ),
        )
        fleets[PlayerId.PLAYER_2].orEmpty().forEach { write(GameLogFormat.enemyShip(it)) }
    }

    private fun write(message: String) {
        out.write(GameLogFormat.line(LocalTime.now(clock), message))
        out.write("\n")
        out.flush()
    }

    companion object {
        /** Creates `ships-game-yyyyMMdd-HHmmss.log` in [directory]; fails if that file already exists. */
        fun createLogFile(directory: Path, clock: Clock): Path {
            Files.createDirectories(directory)
            return Files.createFile(directory.resolve(GameLogFormat.fileName(LocalDateTime.now(clock))))
        }
    }
}
