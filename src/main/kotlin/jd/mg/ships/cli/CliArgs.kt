package jd.mg.ships.cli

/** Minimal `--name=value` argument parser for the command-line entry points. */
class CliArgs private constructor(private val values: Map<String, String>) {
    fun string(name: String): String? = values[name]

    fun long(name: String): Long? = values[name]?.let {
        it.toLongOrNull() ?: throw IllegalArgumentException("--$name must be a whole number, got '$it'")
    }

    fun int(name: String): Int? = values[name]?.let {
        it.toIntOrNull() ?: throw IllegalArgumentException("--$name must be a whole number, got '$it'")
    }

    fun has(name: String): Boolean = name in values

    companion object {
        /** Parses `--name=value` and bare `--flag` arguments; unknown names are rejected. */
        fun parse(args: Array<String>, allowed: Set<String>): CliArgs {
            val values = args.associate { arg ->
                require(arg.startsWith("--")) { "unexpected argument '$arg'" }
                val name = arg.removePrefix("--").substringBefore('=')
                require(name in allowed) { "unknown option --$name" }
                name to arg.substringAfter('=', missingDelimiterValue = "")
            }
            return CliArgs(values)
        }
    }
}
