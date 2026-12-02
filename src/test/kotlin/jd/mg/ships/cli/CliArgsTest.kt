package jd.mg.ships.cli

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CliArgsTest {
    private val allowed = setOf("seed", "log-dir", "help")

    @Test
    fun `parses values and flags`() {
        val args = CliArgs.parse(arrayOf("--seed=42", "--log-dir=build/logs", "--help"), allowed)
        assertEquals(42L, args.long("seed"))
        assertEquals("build/logs", args.string("log-dir"))
        assertTrue(args.has("help"))
    }

    @Test
    fun `missing options are null`() {
        assertNull(CliArgs.parse(emptyArray(), allowed).long("seed"))
    }

    @Test
    fun `rejects unknown options, bare words and bad numbers`() {
        assertFailsWith<IllegalArgumentException> { CliArgs.parse(arrayOf("--games=1"), allowed) }
        assertFailsWith<IllegalArgumentException> { CliArgs.parse(arrayOf("seed=1"), allowed) }
        assertFailsWith<IllegalArgumentException> { CliArgs.parse(arrayOf("--seed=abc"), allowed).long("seed") }
    }
}
