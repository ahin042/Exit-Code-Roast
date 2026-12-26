package com.ahin042.exitcoderoast.console

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

class ConsoleErrorDetectorTest {
    private val time = TestTimeSource()
    private val detector = ConsoleErrorDetector(time)

    @Test
    fun `an exception from a servlet is a 500`() {
        val error = detect(
            """
            2025-01-01T10:00:00.000+09:00 ERROR 42 --- [demo] [nio-8080-exec-1] o.a.c.c.C.[.[.[/].[dispatcherServlet]    : Servlet.service() for servlet [dispatcherServlet] in context with path [] threw exception [Request processing failed: java.lang.IllegalStateException: boom] with root cause

            java.lang.IllegalStateException: boom
            	at com.example.UserService.find(UserService.java:28) ~[main/:na]
            """,
        )

        assertEquals(500, error?.status)
        assertEquals("IllegalStateException", error?.exception)
        assertTrue(error!!.output.contains("UserService.java:28"))
    }

    @Test
    fun `understands the Korean message of Tomcat`() {
        val line = "경로 []의 컨텍스트 내의 서블릿 [dispatcherServlet]을(를) 위한 Servlet.service() 호출이, 근본 원인(root cause)과 함께, " +
            "예외 [java.lang.IllegalStateException: boom]을(를) 발생시켰습니다."

        assertEquals(500, detect("2025-01-01T10:00:00.000+09:00 ERROR 42 --- [nio-8080-exec-1] o.a.c.c.C : $line")?.status)
    }

    @Test
    fun `invalid requests in Spring are a 400`() {
        val prefix = "2025-01-01T10:00:00.000+09:00  WARN 42 --- [nio-8080-exec-1] .w.s.m.s.DefaultHandlerExceptionResolver : Resolved"
        val notValid = "$prefix [org.springframework.web.bind.MethodArgumentNotValidException: Validation failed for argument [0]]"
        val notReadable = "$prefix [org.springframework.http.converter.HttpMessageNotReadableException: JSON parse error]"

        assertEquals(ConsoleError(400, "MethodArgumentNotValidException", "$notValid\n"), detect(notValid))
        assertEquals(ConsoleError(400, "HttpMessageNotReadableException", "$notReadable\n"), detect(notReadable))
        assertEquals(400, detect("$prefix [org.springframework.web.server.ResponseStatusException: 400 BAD_REQUEST]")?.status)
    }

    @Test
    fun `reads the status from access logs`() {
        assertEquals(500, detect("""127.0.0.1 - - [01/Jan/2025 10:00:00] "GET /users HTTP/1.1" 500 -""")?.status)
        assertEquals(500, detect("GET /users 500 12.3 ms - 22")?.status)
        assertEquals(503, detect(" GET /api/users 503 in 30ms")?.status)
        assertEquals(400, detect("POST /users 400 1.2 ms")?.status)
    }

    @Test
    fun `finds errors without a status`() {
        for (line in listOf(
            "2025-01-01 10:00:00.000 ERROR 42 --- [main] c.e.UserService : could not send mail",
            "[Nest] 42  - 01/01/2025, 10:00:00 AM   ERROR [ExceptionsHandler] boom",
            "10:00:00.000 [main] ERROR com.example.App -- boom",
            "error: could not connect",
            "TypeError: users.find is not a function",
            "Exception in thread \"mailer\" java.lang.NullPointerException",
            " ⨯ Error: boom",
        )) {
            val error = detect(line)
            assertTrue(line, error != null)
            assertNull(line, error!!.status)
        }
    }

    @Test
    fun `ignores everyday output`() {
        for (line in listOf(
            "2025-01-01 10:00:00.000  INFO 42 --- [main] c.e.App : Started App in 1.2 seconds with ERROR reporting",
            "2025-01-01 10:00:00.000  WARN 42 --- [main] c.e.App : slow query",
            "GET /users 200 12.3 ms",
            "GET /favicon.ico 404 1.2 ms",
            "GET /orders/500 200 1.2 ms",
            "Compiled with 0 errors",
            "Found 0 Errors",
            "Registered GlobalExceptionHandler",
            "    at Object.<anonymous> (/app/ErrorHandler.js:3:5)",
        )) {
            assertNull(line, detect(line))
        }
    }

    @Test
    fun `the stack trace of a warning is not an error`() {
        val warning = "2025-01-01 10:00:00.000  WARN 42 --- [main] c.e.App : retrying"
        val trace = "java.io.IOException: Broken pipe\n\tat java.base/java.io.Writer.write(Writer.java:1)\nCaused by: java.io.EOFException"

        assertNull(detect("$warning\n$trace"))
        assertEquals("IOException", detect("$warning\nretry failed\njava.io.IOException: Broken pipe")?.exception)
    }

    @Test
    fun `an exception long after a warning is an error`() {
        assertNull(detect("2025-01-01 10:00:00.000  WARN 42 --- [main] c.e.App : slow query"))
        time += 5.seconds

        assertEquals("IllegalStateException", detect("java.lang.IllegalStateException: boom\n\tat A.b(A.java:1)")?.exception)
    }

    @Test
    fun `puts lines together that arrive in pieces`() {
        assertFalse(detector.append("GET /us"))
        assertFalse(detector.append("ers 50"))
        assertFalse(detector.append("0 12.3 ms"))
        assertNull(detector.take())

        assertTrue(detector.append("\nGET /"))
        assertEquals("GET /users 500 12.3 ms\n", detector.take()?.output)
    }

    @Test
    fun `does not mix up two streams`() {
        detector.append("GET /users ", "stdout")
        detector.append("TypeError: ", "stderr")
        detector.append("500 1 ms\n", "stdout")
        detector.append("boom\n", "stderr")

        assertEquals(ConsoleError(500, "TypeError", "GET /users 500 1 ms\nTypeError: boom\n"), detector.take())
    }

    @Test
    fun `everything about one request is a single error`() {
        assertTrue(detector.append("TypeError: boom\n    at find (/app/users.js:3:5)\n"))
        assertFalse(detector.append("GET /users 500 12.3 ms\n"))

        assertEquals(500, detector.take()?.status)
        assertNull(detector.take())
        assertTrue(detector.append("GET /users 500 12.3 ms\n"))
    }

    @Test
    fun `names the root cause`() {
        val error = detect("java.lang.RuntimeException: boom\n\tat A.b(A.java:1)\nCaused by: java.sql.SQLException: closed\n\t... 12 more")

        assertEquals("SQLException", error?.exception)
    }

    @Test
    fun `ignores colors and Windows line ends`() {
        val error = detect("\u001B[2m2025-01-01 10:00:00\u001B[0;39m \u001B[31mERROR\u001B[0;39m 42 --- [main] c.e.App : boom\r")

        assertEquals("2025-01-01 10:00:00 ERROR 42 --- [main] c.e.App : boom\n", error?.output)
    }

    @Test
    fun `keeps only a limited amount of output`() {
        detector.append("ERROR boom\n")
        repeat(100) { detector.append("x".repeat(1_000_000)) }
        repeat(1_000) { detector.append("\n" + "y".repeat(1_000)) }

        assertTrue(detector.take()!!.output.length < 70_000)
    }

    private fun detect(output: String): ConsoleError? {
        detector.append(output.trimIndent().trim('\n') + "\n")
        return detector.take()
    }
}
