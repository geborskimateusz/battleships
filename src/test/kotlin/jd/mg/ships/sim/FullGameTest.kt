package jd.mg.ships.sim

import jd.mg.ships.bot.ProbabilityBot
import jd.mg.ships.engine.GameEndReason
import jd.mg.ships.sparring.HuntTargetBot
import jd.mg.ships.sparring.PlacementStyle
import jd.mg.ships.sparring.RandomBot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Many complete games through the real referee. Seeds are fixed, so results are deterministic;
 * only the latency numbers depend on the machine.
 */
class FullGameTest {
    private val simulator = Simulator()
    private val probability: BotFactory = { r -> ProbabilityBot(r) }

    @Test
    fun `beats the random bot almost always without a single invalid move`() {
        val report = simulator.match(500, seed = 1, probability, { r -> RandomBot(r) })
        assertClean(report)
        assertTrue(report.wins >= 495, "wins: ${report.wins}/500")
    }

    @Test
    fun `beats hunt-target and parity bots with any placement style`() {
        val opponents: List<BotFactory> = listOf(
            { r -> HuntTargetBot(r) },
            { r -> HuntTargetBot(r, parity = true) },
            { r -> HuntTargetBot(r, parity = true, placementStyle = PlacementStyle.EDGES) },
        )
        for (opponent in opponents) {
            val report = simulator.match(300, seed = 2, probability, opponent)
            assertClean(report)
            assertTrue(report.wins >= 270, "wins: ${report.wins}/300")
        }
    }

    @Test
    fun `mirror match is balanced and clean`() {
        val report = simulator.match(300, seed = 3, probability, probability)
        assertClean(report)
        assertTrue(report.wins in 105..195, "wins: ${report.wins}/300")
    }

    @Test
    fun `sparring bots never make invalid moves either`() {
        val report = simulator.match(200, seed = 4, { r -> HuntTargetBot(r, placementStyle = PlacementStyle.EDGES) }, { r -> RandomBot(r) })
        assertClean(report)
    }

    @Test
    fun `stays far below the move time limit`() {
        simulator.match(50, seed = 5, probability, { r -> RandomBot(r) }) // JIT warm-up
        val report = simulator.match(300, seed = 6, probability, { r -> RandomBot(r) })
        assertTrue(report.latency.p99Millis < 5.0, "p99 ${report.latency.p99Millis} ms")
        assertTrue(report.latency.maxMillis < 50.0, "max ${report.latency.maxMillis} ms (budget 50 ms, limit 500 ms)")
    }

    @Test
    fun `shooting needs far fewer shots than the sparring bots`() {
        val placer: BotFactory = { r -> RandomBot(r) }
        val ours = simulator.shooting(300, seed = 7, probability, placer)
        val parity = simulator.shooting(300, seed = 7, { r -> HuntTargetBot(r, parity = true) }, placer)
        assertTrue(ours.average < parity.average - 10, "ours ${ours.average} vs parity ${parity.average}")
        assertTrue(ours.worst < 70, "worst ${ours.worst}")
    }

    private fun assertClean(report: MatchReport) {
        assertEquals(0, report.invalidMoves, "invalid moves")
        assertEquals(mapOf(GameEndReason.ALL_SHIPS_SUNK to report.games), report.endReasons)
    }
}
