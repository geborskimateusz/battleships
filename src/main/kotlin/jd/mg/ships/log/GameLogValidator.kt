package jd.mg.ships.log

import jd.mg.ships.engine.Rules
import java.nio.file.Path
import kotlin.io.path.readLines
import kotlin.system.exitProcess

/**
 * Checks a game log against the format of the task's sample log: line syntax, section order,
 * fleet sizes, unique shots, non-decreasing timestamps and the shot counts in `game-over`.
 */
object GameLogValidator {
    private const val TIME = """\d{2}:\d{2}:\d{2}\.\d{3}"""
    private const val POS = """pos=\((\d),(\d)\)"""
    private const val SHIP = """size=(\d) $POS dir=(?:horizontal|vertical)"""
    private const val RESULT = """result=(?:miss|hit|sunk ship-size=\d)"""

    private val LINE = Regex("""^($TIME) ([a-z-]+): (.*)$""")
    private val BODIES = mapOf(
        "place-ship" to Regex("^$SHIP$"),
        "shot" to Regex("^$POS $RESULT$"),
        "enemy-shot" to Regex("^$POS $RESULT$"),
        "game-over" to Regex("""^result=(?:win|loss) total-shots=(\d+) enemy-total-shots=(\d+)$"""),
        "enemy-ship" to Regex("^$SHIP$"),
    )

    /** Section of each line type; sections must not go backwards. */
    private val SECTION = mapOf("place-ship" to 0, "shot" to 1, "enemy-shot" to 1, "game-over" to 2, "enemy-ship" to 3)

    /** Returns the problems found; empty means the log is valid. */
    fun errors(lines: List<String>): List<String> {
        val errors = mutableListOf<String>()
        val parsed = lines.mapIndexedNotNull { index, line ->
            val match = LINE.matchEntire(line)
            val body = match?.let { BODIES[it.groupValues[2]]?.matchEntire(it.groupValues[3]) }
            if (match == null || body == null) {
                errors += "line ${index + 1}: unexpected format: $line"
                null
            } else {
                ParsedLine(index + 1, match.groupValues[1], match.groupValues[2], body)
            }
        }
        if (errors.isNotEmpty()) return errors

        parsed.zipWithNext().forEach { (a, b) ->
            if (SECTION.getValue(b.type) < SECTION.getValue(a.type)) errors += "line ${b.number}: ${b.type} after ${a.type}"
            if (b.time < a.time) errors += "line ${b.number}: timestamp goes backwards"
        }

        val placed = parsed.filter { it.type == "place-ship" }.map { it.body.groupValues[1].toInt() }
        val shots = parsed.filter { it.type == "shot" }
        val enemyShots = parsed.filter { it.type == "enemy-shot" }
        if ((shots.isNotEmpty() || enemyShots.isNotEmpty()) && placed.sorted() != Rules.FLEET_SIZES.sorted()) {
            errors += "place-ship sizes $placed do not match fleet ${Rules.FLEET_SIZES}"
        }
        listOf(shots, enemyShots).forEach { side ->
            side.groupBy { it.body.groupValues[1] to it.body.groupValues[2] }.filterValues { it.size > 1 }.forEach { (pos, dup) ->
                errors += "lines ${dup.map { it.number }}: cell $pos shot more than once by ${dup.first().type}"
            }
        }

        val gameOver = parsed.filter { it.type == "game-over" }
        if (gameOver.size != 1) {
            errors += "expected exactly one game-over line, found ${gameOver.size}"
        } else {
            val (total, enemyTotal) = gameOver.single().body.destructured
            if (total.toInt() != shots.size) errors += "game-over total-shots=$total but ${shots.size} shot lines"
            if (enemyTotal.toInt() != enemyShots.size) errors += "game-over enemy-total-shots=$enemyTotal but ${enemyShots.size} enemy-shot lines"
        }
        val enemyShips = parsed.filter { it.type == "enemy-ship" }.map { it.body.groupValues[1].toInt() }
        // Without shots a player may have forfeited during placement, leaving the enemy fleet incomplete.
        val shootingStarted = shots.isNotEmpty() || enemyShots.isNotEmpty()
        if (shootingStarted && enemyShips.sorted() != Rules.FLEET_SIZES.sorted()) {
            errors += "enemy-ship sizes $enemyShips do not match fleet ${Rules.FLEET_SIZES}"
        }
        if (enemyShips.size > Rules.FLEET_SIZES.size) errors += "too many enemy-ship lines: ${enemyShips.size}"
        return errors
    }

    private class ParsedLine(val number: Int, val time: String, val type: String, val body: MatchResult)
}

/** `./gradlew validateLog --args="<file>"`: exits 0 if the log is valid, 1 with the problems otherwise. */
fun main(args: Array<String>) {
    if (args.size != 1) {
        System.err.println("usage: ./gradlew validateLog --args=\"<path to ships-game-*.log>\"")
        exitProcess(2)
    }
    val file = Path.of(args.single())
    val errors = GameLogValidator.errors(file.readLines().filter { it.isNotBlank() })
    if (errors.isEmpty()) {
        println("OK: $file")
    } else {
        errors.forEach { System.err.println(it) }
        exitProcess(1)
    }
}
