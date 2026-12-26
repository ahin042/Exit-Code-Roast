package com.ahin042.exitcoderoast.console

import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * An error printed by a server that keeps running.
 *
 * @property status the HTTP status, or null when the output does not tell
 * @property exception the simple name of the exception
 * @property output the lines to search for the source location
 */
data class ConsoleError(val status: Int?, val exception: String?, val output: String)

/**
 * Finds errors in the output of a server.
 *
 * One failed request often prints several things: a log entry, a stack trace and a line in the access log.
 * Everything between the first sign of an error and the call to [take] is therefore treated as one error.
 */
class ConsoleErrorDetector(private val timeSource: TimeSource = TimeSource.Monotonic) {
    private val unfinishedLines = mutableMapOf<Any, StringBuilder>()
    private val output = StringBuilder()
    private var found = false

    /** The HTTP status of the current error, as far as it is known. */
    @get:Synchronized
    var status: Int? = null
        private set
    private var exception: String? = null
    private var lastMinorEntry: TimeMark? = null

    /**
     * Adds a piece of output, which may start and end in the middle of a line.
     * Pieces from different streams, such as stdout and stderr, are not mixed up.
     *
     * Returns true when this piece contains the first sign of a new error.
     */
    @Synchronized
    fun append(text: String, stream: Any = Unit): Boolean {
        val foundBefore = found
        val line = unfinishedLines.getOrPut(stream) { StringBuilder() }
        var start = 0
        while (true) {
            val end = text.indexOf('\n', start)
            line.appendLimited(text, start, if (end < 0) text.length else end)
            if (end < 0) break
            checkLine(line.toString().replace(ANSI_CODE, "").trimEnd())
            line.clear()
            start = end + 1
        }
        return found && !foundBefore
    }

    /** Returns the current error, if there is one, and starts over. */
    @Synchronized
    fun take(): ConsoleError? {
        if (!found) return null
        val error = ConsoleError(status, exception, output.toString())
        found = false
        status = null
        exception = null
        output.clear()
        return error
    }

    private fun checkLine(line: String) {
        if (!STACK_TRACE_LINE.containsMatchIn(line)) checkMessage(line)
        if (found && output.length < MAX_OUTPUT_LENGTH) output.append(line).append('\n')
    }

    private fun checkMessage(line: String) {
        val level = LOG_LEVEL.find(line)?.groupValues?.get(1)
        val header = EXCEPTION_HEADER.find(line)?.groupValues?.get(1)
        // The stack trace of a warning is part of the warning. It is printed right after it.
        val isMinorTrace = header != null && lastMinorEntry?.let { it.elapsedNow() < MINOR_TRACE_TIME } == true
        val isMinor = level in MINOR_LEVELS || isMinorTrace

        val lineStatus = statusOf(line)
        if (lineStatus != null || (!isMinor && (header != null || level in ERROR_LEVELS))) found = true
        if (found) {
            // The most severe status describes the error best, and the last exception is the root cause.
            status = listOfNotNull(status, lineStatus).maxOrNull()
            val name = header.takeUnless { isMinor } ?: BAD_REQUEST_EXCEPTION.find(line)?.value
            if (name != null) exception = name.substringAfterLast('.')
        }
        lastMinorEntry = if (isMinor) timeSource.markNow() else null
    }

    private fun statusOf(line: String): Int? = when {
        SERVER_ERROR.containsMatchIn(line) -> 500
        BAD_REQUEST.containsMatchIn(line) || BAD_REQUEST_EXCEPTION.containsMatchIn(line) -> 400
        // Other 4xx codes, such as 401 and 404, are everyday answers of a healthy server.
        else -> ACCESS_LOG.find(line)?.groupValues?.get(1)?.toInt()?.takeIf { it == 400 || it in 500..599 }
    }

    private fun StringBuilder.appendLimited(text: String, start: Int, end: Int) {
        val room = MAX_LINE_LENGTH - length
        if (room > 0) append(text, start, minOf(end, start + room))
    }

    private companion object {
        const val MAX_LINE_LENGTH = 2_000
        const val MAX_OUTPUT_LENGTH = 64 * 1024
        val MINOR_TRACE_TIME = 1.seconds

        val ANSI_CODE = Regex("\u001B\\[[0-9;]*[A-Za-z]")

        /** The first level in the line counts. It comes first or after a timestamp or tag, as in `[Nest] 42 - 10:00:00 ERROR [ExceptionsHandler] boom`. */
        val LOG_LEVEL = Regex("""^(?:[\d\[].{0,120}?[\s\[|])?(ERROR|FATAL|SEVERE|심각|WARN|WARNING|경고|INFO|정보|DEBUG|TRACE|error(?=:))(?=[\s\]:|])""")
        val ERROR_LEVELS = setOf("ERROR", "FATAL", "SEVERE", "심각", "error")
        val MINOR_LEVELS = setOf("WARN", "WARNING", "경고", "DEBUG", "TRACE")

        /** `java.lang.IllegalStateException: boom` or `TypeError: x is not a function` */
        val EXCEPTION_HEADER = Regex(
            """^(?:Exception in thread "[^"]*" |Caused by: |\W{0,4}(?:Uncaught )?)((?:[\w$]+\.)*[\w$]*(?:Exception|Error))(?=:|$|\s*\{)""",
        )
        val STACK_TRACE_LINE = Regex("""^\s*(?:at |\.\.\. \d+ |$)""")

        /** Tomcat translates its message, for example on a Korean system. */
        val SERVER_ERROR = Regex(
            """Servlet\.service\(\).*(?:threw exception|예외)|500 INTERNAL_SERVER_ERROR|[Ii]nternal [Ss]erver [Ee]rror""",
        )
        val BAD_REQUEST_EXCEPTION = Regex("MethodArgumentNotValidException|HttpMessageNotReadableException")
        val BAD_REQUEST = Regex("400 BAD_REQUEST")

        /** `"GET /users HTTP/1.1" 500` or `GET /users 500 12.3 ms` */
        val ACCESS_LOG = Regex("""\b(?:GET|POST|PUT|PATCH|DELETE|HEAD|OPTIONS) \S+(?: HTTP/[\d.]+)?"? (\d{3})(?!\S)""")
    }
}
