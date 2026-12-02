package jd.mg.ships.bot

import jd.mg.ships.STANDARD_FLEET
import jd.mg.ships.engine.Ocean
import jd.mg.ships.engine.Rules
import jd.mg.ships.engine.edgeNeighbours
import jd.mg.ships.tournament.api.Direction.HORIZONTAL
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProbabilityBotTest {
    @Test
    fun `has the public no-argument constructor required by the tournament`() {
        val bot = ProbabilityBot::class.java.getConstructor().newInstance()
        assertTrue(bot is jd.mg.ships.tournament.api.Bot)
    }

    @Test
    fun `places a valid full fleet for every seed`() {
        repeat(2_000) { seed ->
            val ocean = placeWithReferee(ProbabilityBot(Random(seed)), firstShip = null)
            assertEquals(Rules.FLEET_SIZES.sorted(), ocean.fleet.map { it.size }.sorted(), "seed $seed")
        }
    }

    @Test
    fun `re-plans around ships it did not plan`() {
        repeat(200) { seed ->
            val ocean = placeWithReferee(ProbabilityBot(Random(seed)), firstShip = STANDARD_FLEET[0])
            assertEquals(10, ocean.fleet.size, "seed $seed")
        }
    }

    @Test
    fun `proposes a different valid ship after a rejection`() {
        val bot = ProbabilityBot(Random(7))
        val first = bot.placeShip(emptyList(), Rules.FLEET_SIZES)
        // Same input again = previous proposal was not accepted.
        val second = bot.placeShip(emptyList(), Rules.FLEET_SIZES)
        assertNull(Ocean().placementError(second, Rules.FLEET_SIZES))
        assertTrue(first != second || bot.placeShip(emptyList(), Rules.FLEET_SIZES) != first)
    }

    @Test
    fun `always shoots one of the available positions`() {
        val bot = ProbabilityBot(Random(1))
        assertEquals(Position(9, 9), bot.chooseShot(listOf(Position(9, 9))))
        val subset = listOf(Position(0, 0), Position(5, 5), Position(3, 7))
        repeat(20) { assertContains(subset, bot.chooseShot(subset)) }
    }

    @Test
    fun `after a hit shoots a neighbour of it`() {
        val bot = ProbabilityBot(Random(1))
        val hit = Position(5, 5)
        bot.onShotResult(Shot(hit, ShotResult.HIT))
        assertContains(hit.edgeNeighbours(), bot.chooseShot(Rules.ALL_POSITIONS - hit))
    }

    @Test
    fun `after two hits in a row extends the line`() {
        repeat(20) { seed ->
            val bot = ProbabilityBot(Random(seed))
            val hits = listOf(Position(4, 5), Position(5, 5))
            hits.forEach { bot.onShotResult(Shot(it, ShotResult.HIT)) }
            assertContains(listOf(Position(3, 5), Position(6, 5)), bot.chooseShot(Rules.ALL_POSITIONS - hits.toSet()))
        }
    }

    @Test
    fun `never targets cells next to a sunk ship`() {
        val board = ShotBoard()
        val ship = ShipPlacement(3, Position(4, 4), HORIZONTAL)
        board.record(Shot(Position(4, 4), ShotResult.HIT))
        board.record(Shot(Position(5, 4), ShotResult.HIT))
        board.record(Shot(Position(6, 4), ShotResult.SUNK, ship))

        val scores = board.scores()
        val neighbours = listOf(Position(3, 4), Position(7, 4)) + (4..6).flatMap { listOf(Position(it, 3), Position(it, 5)) }
        for (cell in neighbours) {
            val index = BoardGeometry.index(cell)
            assertFalse(board.isUnknown(index), "$cell")
            assertEquals(0.0, scores[index], "$cell")
        }
        assertTrue(board.isUnknown(BoardGeometry.index(Position(3, 3))), "corners may hold another ship")
        assertEquals(Rules.FLEET_SIZES - 3, board.remainingShipSizes)
    }

    @Test
    fun `a lone hit next to another hit is never treated as a separate ship`() {
        val board = ShotBoard()
        board.record(Shot(Position(0, 0), ShotResult.HIT))
        board.record(Shot(Position(0, 1), ShotResult.HIT))
        val scores = board.scores()
        // Ships cannot share edges, so (0,0)-(0,1) is one vertical ship: (1,0) and (1,1) are impossible.
        assertEquals(0.0, scores[BoardGeometry.index(Position(1, 0))])
        assertEquals(0.0, scores[BoardGeometry.index(Position(1, 1))])
        assertTrue(scores[BoardGeometry.index(Position(0, 2))] > 0)
    }

    /** Places a fleet through the referee's own rules; [firstShip] is forced before the bot starts. */
    private fun placeWithReferee(bot: ProbabilityBot, firstShip: ShipPlacement?): Ocean {
        val ocean = Ocean()
        val remaining = Rules.FLEET_SIZES.toMutableList()
        if (firstShip != null) {
            ocean.place(firstShip)
            remaining.remove(firstShip.size)
        }
        while (remaining.isNotEmpty()) {
            val ship = bot.placeShip(ocean.fleet, remaining.toList())
            val error = ocean.placementError(ship, remaining)
            assertNull(error, "invalid proposal $ship")
            ocean.place(ship)
            remaining.remove(ship.size)
        }
        return ocean
    }
}
