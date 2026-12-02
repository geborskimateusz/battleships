package jd.mg.ships.bot

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.extension
import kotlin.io.path.readLines
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The bot package is copied into the tournament engine, so it may depend only on the API and the standard library. */
class BotPortabilityTest {
    private val botSources = Path.of("src/main/kotlin/jd/mg/ships/bot")
    private val allowedImports = listOf("jd.mg.ships.tournament.api.", "kotlin.", "java.")

    @Test
    fun `bot sources import only the tournament API and the standard library`() {
        val files = Files.list(botSources).use { stream -> stream.filter { it.extension == "kt" }.toList() }
        assertTrue(files.isNotEmpty(), "no bot sources found in $botSources")

        val violations = files.flatMap { file ->
            file.readLines()
                .filter { it.startsWith("import ") }
                .map { it.removePrefix("import ").trim() }
                .filter { imported -> allowedImports.none { imported.startsWith(it) } }
                .map { "${file.fileName}: $it" }
        }
        assertEquals(emptyList(), violations)
    }

    @Test
    fun `bot sources declare the bot package`() {
        Files.list(botSources).use { stream ->
            stream.filter { it.extension == "kt" }.forEach { file ->
                assertEquals("package jd.mg.ships.bot", file.readLines().first { it.startsWith("package ") }, "$file")
            }
        }
    }
}
