package jd.mg.ships

import jd.mg.ships.bot.ProbabilityBot
import jd.mg.ships.cli.CliArgs
import jd.mg.ships.engine.CompositeGameListener
import jd.mg.ships.engine.DiagnosticsListener
import jd.mg.ships.engine.Game
import jd.mg.ships.log.GameLogWriter
import jd.mg.ships.sparring.RandomBot
import java.nio.file.Files
import java.nio.file.Path
import java.time.Clock
import kotlin.random.Random
import kotlin.system.exitProcess

private const val USAGE = """usage: ./gradlew run [--args="--seed=<n> --log-dir=<path>"]
  --seed=<n>        replay a game: same seed = same coin toss, fleets and shots
  --log-dir=<path>  where ships-game-yyyyMMdd-HHmmss.log is written (default: current directory)"""

/** Plays one game: ProbabilityBot (player 1) vs RandomBot (player 2), logged from player 1's perspective. */
fun main(args: Array<String>) {
    val options = try {
        CliArgs.parse(args, setOf("seed", "log-dir", "help"))
    } catch (e: IllegalArgumentException) {
        System.err.println("error: ${e.message}\n$USAGE")
        exitProcess(2)
    }
    if (options.has("help")) {
        System.err.println(USAGE)
        return
    }
    val seed = options.long("seed") ?: Random.nextLong()
    val seeds = Random(seed)
    val clock = Clock.systemDefaultZone()

    System.err.println("[game] seed: $seed (replay: ./gradlew run --args=\"--seed=$seed\")")
    val logFile = GameLogWriter.createLogFile(Path.of(options.string("log-dir") ?: "."), clock)
    Files.newBufferedWriter(logFile).use { writer ->
        Game(
            player1 = ProbabilityBot(Random(seeds.nextLong())),
            player2 = RandomBot(Random(seeds.nextLong())),
            random = Random(seeds.nextLong()),
            listener = CompositeGameListener(GameLogWriter(writer, clock), DiagnosticsListener(System.err)),
        ).play()
    }
    System.err.println("[game] log: ${logFile.toAbsolutePath().normalize()}")
}
