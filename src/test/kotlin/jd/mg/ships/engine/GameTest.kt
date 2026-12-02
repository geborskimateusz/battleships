package jd.mg.ships.engine

import jd.mg.ships.RecordingListener
import jd.mg.ships.STANDARD_FLEET
import jd.mg.ships.ScriptedBot
import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Direction.HORIZONTAL
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import java.time.Duration
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class GameTest {
    private val fastTimeout = GameConfig(moveTimeout = Duration.ofMillis(100))

    private fun play(player1: Bot, player2: Bot, seed: Long = 1, config: GameConfig = fastTimeout): RecordingListener {
        val listener = RecordingListener()
        Game(player1, player2, Random(seed), listener, config).play()
        return listener
    }

    @Test
    fun `game ends when a fleet is sunk and players alternate starting with the coin toss winner`() {
        val listener = play(ScriptedBot(), ScriptedBot())
        val result = listener.result!!

        assertEquals(GameEndReason.ALL_SHIPS_SUNK, result.reason)
        val shooters = listener.shooters()
        assertEquals(result.firstShooter.name, shooters.first())
        shooters.zipWithNext().forEach { (a, b) -> assertTrue(a != b, "turns must alternate") }
        // Both shoot row by row; the first shooter reaches the last ship cell first.
        assertEquals(result.firstShooter, result.winner)
        assertEquals(result.shotsFired.getValue(result.winner), shooters.count { it == result.winner.name })
    }

    @Test
    fun `coin toss picks either player depending on the seed`() {
        val firstShooters = (1L..20L).map { seed -> play(ScriptedBot(), ScriptedBot(), seed).result!!.firstShooter }.toSet()
        assertEquals(PlayerId.entries.toSet(), firstShooters)
    }

    @Test
    fun `both fleets are placed before the first shot`() {
        val events = play(ScriptedBot(), ScriptedBot()).events
        val firstShot = events.indexOfFirst { it.startsWith("shot ") }
        assertEquals(20, events.subList(0, firstShot).count { it.startsWith("place ") })
    }

    @Test
    fun `after an invalid shot the same player shoots again`() {
        var calls = 0
        val repeatsFirstCell = ScriptedBot(shoot = { available -> if (calls++ == 1) Position(0, 0) else available.first() })
        val listener = play(repeatsFirstCell, ScriptedBot(), seed = firstShooterSeed(PlayerId.PLAYER_1))

        val events = listener.events
        val invalidIndex = events.indexOfFirst { it.startsWith("invalid PLAYER_1 chooseShot: cell") }
        assertTrue(invalidIndex > 0, "repeated shot must be rejected: $events")
        assertEquals("shot PLAYER_1", events[invalidIndex + 1].substringBeforeLast(' '))
    }

    @Test
    fun `three invalid shots in a row lose the game`() {
        val offBoard = ScriptedBot(shoot = { Position(10, 10) })
        val listener = play(offBoard, ScriptedBot(), seed = firstShooterSeed(PlayerId.PLAYER_1))

        assertEquals(GameEndReason.INVALID_MOVES, listener.result!!.reason)
        assertEquals(PlayerId.PLAYER_2, listener.result!!.winner)
        assertEquals(3, listener.invalid().size)
    }

    @Test
    fun `invalid move counter resets after a valid move`() {
        var calls = 0
        // Pattern per turn: invalid, invalid, valid — never three in a row.
        val sloppy = ScriptedBot(shoot = { available -> if (calls++ % 3 < 2) Position(-1, 0) else available.first() })
        val listener = play(sloppy, ScriptedBot())

        assertEquals(GameEndReason.ALL_SHIPS_SUNK, listener.result!!.reason)
        assertTrue(listener.invalid().size > 3)
    }

    @Test
    fun `three invalid placements in a row lose the game`() {
        val overlapping = ScriptedBot(place = { _, _ -> ShipPlacement(5, Position(8, 0), HORIZONTAL) })
        val listener = play(overlapping, ScriptedBot())

        assertEquals(GameEndReason.INVALID_MOVES, listener.result!!.reason)
        assertEquals(PlayerId.PLAYER_2, listener.result!!.winner)
        assertTrue(listener.invalid().all { "does not fit" in it })
    }

    @Test
    fun `bot exception counts as an invalid move`() {
        var calls = 0
        val flaky = ScriptedBot(shoot = { available -> if (calls++ == 0) error("boom") else available.first() })
        val listener = play(flaky, ScriptedBot(), seed = firstShooterSeed(PlayerId.PLAYER_1))

        assertEquals(listOf("invalid PLAYER_1 chooseShot: threw IllegalStateException: boom"), listener.invalid())
        assertEquals(GameEndReason.ALL_SHIPS_SUNK, listener.result!!.reason)
    }

    @Test
    fun `exception in onShotResult is a warning, not an invalid move`() {
        val listener = play(ScriptedBot(onResult = { error("boom") }), ScriptedBot())

        assertTrue(listener.events.any { it == "warning PLAYER_1 onShotResult" })
        assertTrue(listener.invalid().isEmpty())
        assertEquals(GameEndReason.ALL_SHIPS_SUNK, listener.result!!.reason)
    }

    @Test
    fun `a call over the time limit loses immediately`() {
        val slow = ScriptedBot(shoot = { available ->
            Thread.sleep(500)
            available.first()
        })
        val listener = play(slow, ScriptedBot(), seed = firstShooterSeed(PlayerId.PLAYER_1))

        assertEquals(GameEndReason.TIMEOUT, listener.result!!.reason)
        assertEquals(PlayerId.PLAYER_2, listener.result!!.winner)
        assertEquals(0, listener.result!!.shotsFired.getValue(PlayerId.PLAYER_1))
    }

    @Test
    fun `slow placement loses too`() {
        val slow = ScriptedBot(place = { own, _ ->
            Thread.sleep(500)
            STANDARD_FLEET.first { it !in own }
        })
        assertEquals(GameEndReason.TIMEOUT, play(slow, ScriptedBot()).result!!.reason)
    }

    @Test
    fun `a game can be played only once`() {
        val game = Game(ScriptedBot(), ScriptedBot(), Random(1), config = fastTimeout)
        game.play()
        assertFailsWith<IllegalStateException> { game.play() }
    }

    /** A seed whose coin toss lets [player] shoot first. */
    private fun firstShooterSeed(player: PlayerId): Long =
        (1L..100L).first { seed -> (if (Random(seed).nextBoolean()) PlayerId.PLAYER_1 else PlayerId.PLAYER_2) == player }
}
