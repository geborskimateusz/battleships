package jd.mg.ships.log

import jd.mg.ships.ScriptedBot
import jd.mg.ships.bot.ProbabilityBot
import jd.mg.ships.engine.Game
import jd.mg.ships.sparring.RandomBot
import jd.mg.ships.tournament.api.Direction.HORIZONTAL
import jd.mg.ships.tournament.api.Direction.VERTICAL
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import java.io.StringWriter
import java.nio.file.Files
import java.nio.file.Path
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import kotlin.io.path.readLines
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class GameLogTest {
    private val fixedClock = Clock.fixed(Instant.parse("2026-11-19T19:59:48.680Z"), ZoneOffset.UTC)

    @Test
    fun `lines are formatted like the sample log`() {
        val ship = ShipPlacement(5, Position(9, 3), VERTICAL)
        assertEquals("19:59:48.680 place-ship: size=5 pos=(9,3) dir=vertical", GameLogFormat.line(LocalTime.of(19, 59, 48, 680_000_000), GameLogFormat.placeShip(ship)))
        assertEquals("shot: pos=(0,2) result=miss", GameLogFormat.shot(Shot(Position(0, 2), ShotResult.MISS)))
        assertEquals("enemy-shot: pos=(5,5) result=hit", GameLogFormat.enemyShot(Shot(Position(5, 5), ShotResult.HIT)))
        assertEquals(
            "enemy-shot: pos=(7,5) result=sunk ship-size=4",
            GameLogFormat.enemyShot(Shot(Position(7, 5), ShotResult.SUNK, ShipPlacement(4, Position(4, 5), HORIZONTAL))),
        )
        assertEquals("game-over: result=loss total-shots=48 enemy-total-shots=48", GameLogFormat.gameOver(false, 48, 48))
        assertEquals("enemy-ship: size=2 pos=(3,0) dir=horizontal", GameLogFormat.enemyShip(ShipPlacement(2, Position(3, 0), HORIZONTAL)))
    }

    @Test
    fun `file name uses yyyyMMdd-HHmmss`() {
        assertEquals("ships-game-20261119-195948.log", GameLogFormat.fileName(LocalDateTime.of(2026, 11, 19, 19, 59, 48)))
    }

    @Test
    fun `sample log from the task passes the validator`() {
        val lines = javaClass.getResource("/sample-game.log")!!.readText().lines().filter { it.isNotBlank() }
        assertEquals(emptyList(), GameLogValidator.errors(lines))
    }

    @Test
    fun `logs of real games pass the validator`() {
        repeat(50) { seed ->
            val lines = playLoggedGame(seed.toLong())
            assertEquals(emptyList(), GameLogValidator.errors(lines), "seed $seed")
        }
    }

    @Test
    fun `log of a forfeited game still ends with game-over`() {
        val out = StringWriter()
        Game(ScriptedBot(shoot = { Position(-1, -1) }), ScriptedBot(), Random(1), GameLogWriter(out, fixedClock)).play()
        val lines = out.toString().lines().filter { it.isNotBlank() }
        assertEquals(emptyList(), GameLogValidator.errors(lines))
        assertTrue(lines.single { "game-over" in it }.endsWith("game-over: result=loss total-shots=0 enemy-total-shots=${lines.count { "enemy-shot" in it }}"))
    }

    @Test
    fun `validator rejects malformed logs`() {
        val good = playLoggedGame(1)
        assertTrue(GameLogValidator.errors(good.map { it.replace("result=miss", "result=MISS") }).isNotEmpty())
        assertTrue(GameLogValidator.errors(good.drop(1)).isNotEmpty(), "missing place-ship")
        assertTrue(GameLogValidator.errors(good.dropLast(1)).isNotEmpty(), "missing enemy-ship")
        assertTrue(GameLogValidator.errors(good.map { it.substring(4) }).isNotEmpty(), "bad timestamp")
    }

    @Test
    fun `log file is created in the given directory and never overwritten`() {
        val dir = Files.createTempDirectory("ships-log")
        val file: Path = GameLogWriter.createLogFile(dir, fixedClock)
        assertEquals("ships-game-20261119-195948.log", file.fileName.toString())
        assertFailsWith<java.nio.file.FileAlreadyExistsException> { GameLogWriter.createLogFile(dir, fixedClock) }
        assertTrue(file.readLines().isEmpty())
    }

    private fun playLoggedGame(seed: Long): List<String> {
        val out = StringWriter()
        val seeds = Random(seed)
        Game(ProbabilityBot(Random(seeds.nextLong())), RandomBot(Random(seeds.nextLong())), Random(seeds.nextLong()), GameLogWriter(out, fixedClock)).play()
        return out.toString().lines().filter { it.isNotBlank() }
    }
}
