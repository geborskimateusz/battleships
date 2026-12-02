package jd.mg.ships.engine

import java.time.Duration
import java.util.concurrent.Callable
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/**
 * Runs bot calls on a separate thread so a slow or hanging bot cannot stall the referee.
 * One invoker per game; calls are sequential.
 */
internal class BotInvoker(private val timeout: Duration) : AutoCloseable {
    private val executor = Executors.newSingleThreadExecutor { task ->
        Thread(task, "bot-call").apply { isDaemon = true }
    }

    fun <T> invoke(action: () -> T): Outcome<T> {
        val start = System.nanoTime()
        val future = executor.submit(Callable { action() })
        return try {
            val value = future.get(timeout.toNanos(), TimeUnit.NANOSECONDS)
            Outcome.Returned(value, System.nanoTime() - start)
        } catch (_: TimeoutException) {
            future.cancel(true)
            Outcome.TimedOut(System.nanoTime() - start)
        } catch (e: ExecutionException) {
            Outcome.Threw(e.cause ?: e, System.nanoTime() - start)
        }
    }

    override fun close() {
        executor.shutdownNow()
    }

    sealed interface Outcome<out T> {
        val elapsedNanos: Long

        data class Returned<T>(val value: T, override val elapsedNanos: Long) : Outcome<T>

        data class Threw(val error: Throwable, override val elapsedNanos: Long) : Outcome<Nothing>

        data class TimedOut(override val elapsedNanos: Long) : Outcome<Nothing>
    }
}
