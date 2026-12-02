package jd.mg.ships.sim

import jd.mg.ships.bot.ProbabilityBot
import jd.mg.ships.sparring.RandomBot
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Fails the build if a change makes the bot shoot clearly worse. The threshold is the accepted baseline
 * (`simulate --mode=shooting`, 2000 games) plus 1.5 shots: loose enough for 200 games, tight enough to catch a break.
 * Tighten it after each accepted strategy change.
 */
class StrengthGuardTest {
    @Test
    fun `sinks a random fleet in no more shots than the accepted baseline allows`() {
        val report = Simulator().shooting(200, seed = 11, { r -> ProbabilityBot(r) }, { r -> RandomBot(r) })
        assertTrue(report.average <= BASELINE_SHOTS + MARGIN, "average ${report.average} > $BASELINE_SHOTS + $MARGIN")
    }

    private companion object {
        /** Accepted baseline: average shots vs a random fleet, seeds 1 and 2 (50.89 / 50.82), 2000 games each. */
        const val BASELINE_SHOTS = 50.86
        const val MARGIN = 1.5
    }
}
