package com.ahin042.exitcoderoast.location

import java.net.URLDecoder

/**
 * A place in a source file as printed in some output.
 *
 * [path] may be absolute, relative or just a file name. [line] and [column] start at 1.
 */
data class ErrorLocation(val path: String, val line: Int, val column: Int? = null)

/** Finds source locations in compiler output and stack traces. */
object ErrorLocationParser {
    private const val MAX_LINE_LENGTH = 2_000
    private const val MAX_LOCATIONS = 100

    private const val EXTENSION =
        "(?:java|kts?|groovy|gradle|scala|[cm]?[jt]s|[jt]sx|vue|svelte|astro|css|s[ac]ss|less|html|json|xml|ya?ml|properties)"

    /** `:28`, `:28:5`, `:[28,5]`, `(28,5)` or `: (28, 5)` */
    private const val POSITION = """(?::(\d+)(?::(\d+))?|:\[(\d+)(?:,(\d+))?]|(?:: )?\((\d+), ?(\d+)\))"""

    private val WARNING = Regex("""^\s*(?:w: |\[WARN)|: (?:warning|경고):|\bwarning TS\d""")

    /** `at com.example.UserService.find(UserService.java:28)` */
    private val STACK_FRAME = Regex("""(?:^|\s)at (?:[^\s(]*/)?([^\s()]+)\.[^()]*\(([^\s:()]+\.$EXTENSION):(\d+)\)""")

    /** Absolute paths may contain spaces. */
    private val ABSOLUTE_PATH = Regex(
        """(?<![\w.:/\\-])(file://(?:/(?=[A-Za-z]:))?)?((?:/|[A-Za-z]:[/\\])[^:()"'<>|]*?\.$EXTENSION)$POSITION""",
    )

    private val RELATIVE_PATH = Regex("""([^\s:()\[\]"'<>|]+\.$EXTENSION)$POSITION""")

    /** Returns the distinct locations in [text] in order of appearance. Warnings are skipped. */
    fun parse(text: String): List<ErrorLocation> =
        text.lineSequence().mapNotNull(::parseLine).distinct().take(MAX_LOCATIONS).toList()

    private fun parseLine(fullLine: String): ErrorLocation? {
        val line = fullLine.take(MAX_LINE_LENGTH)
        if (WARNING.containsMatchIn(line)) return null
        return parseStackFrame(line) ?: parseAbsolutePath(line) ?: parseRelativePath(line)
    }

    private fun parseStackFrame(line: String): ErrorLocation? {
        val (className, fileName, lineNumber) = STACK_FRAME.find(line)?.destructured ?: return null
        val directory = className.substringBeforeLast('.', "").replace('.', '/')
        return location(if (directory.isEmpty()) fileName else "$directory/$fileName", listOf(lineNumber))
    }

    private fun parseAbsolutePath(line: String): ErrorLocation? {
        val groups = ABSOLUTE_PATH.find(line)?.groupValues ?: return null
        val path = if (groups[1].isEmpty()) groups[2] else decodeUrl(groups[2])
        return location(path, groups.drop(3))
    }

    private fun parseRelativePath(line: String): ErrorLocation? {
        val groups = RELATIVE_PATH.find(line)?.groupValues ?: return null
        return location(groups[1], groups.drop(2))
    }

    private fun location(path: String, position: List<String>): ErrorLocation? {
        val numbers = position.filter { it.isNotEmpty() }.map { it.toIntOrNull() }
        val line = numbers.firstOrNull()?.takeIf { it > 0 } ?: return null
        return ErrorLocation(path, line, numbers.getOrNull(1)?.takeIf { it > 0 })
    }

    private fun decodeUrl(path: String): String =
        try {
            URLDecoder.decode(path.replace("+", "%2B"), Charsets.UTF_8)
        } catch (_: IllegalArgumentException) {
            path
        }
}
