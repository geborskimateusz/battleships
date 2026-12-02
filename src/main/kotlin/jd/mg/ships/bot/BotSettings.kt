package jd.mg.ships.bot

/**
 * Tunable strategy parameters of [ProbabilityBot]. The defaults are the values chosen with the simulator
 * (`./gradlew simulate`); the tournament uses them through the no-argument constructor.
 */
class BotSettings(
    /** Placement: weight `1 + edgeBias * borderShare` per ship, so the fleet leans towards the border. */
    val edgeBias: Double = 4.0,
    /** Shooting: a placement through `n` unsunk hits counts `targetWeight^n` times. */
    val targetWeight: Double = 20.0,
    /**
     * Shooting: prior belief that the opponent places ships without an edge preference; the rest is split
     * evenly over mild, strong and border-only preferences. `1.0` turns edge-aware hunting off.
     */
    val uniformPrior: Double = 0.85,
)
