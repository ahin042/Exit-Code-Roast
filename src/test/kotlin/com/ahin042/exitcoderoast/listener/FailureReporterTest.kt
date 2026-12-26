package com.ahin042.exitcoderoast.listener

import com.ahin042.exitcoderoast.message.Failure
import com.ahin042.exitcoderoast.message.RoastPicker
import com.ahin042.exitcoderoast.message.TestResult
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import kotlin.time.Duration.Companion.ZERO

class FailureReporterTest {
    private data class Shown(val failure: Failure?, val streak: Int)

    private val shown = mutableListOf<Shown>()
    private val reports = mutableListOf<FailureReport>()
    private val announcer = object : Announcer {
        override suspend fun failed(report: FailureReport, streak: Int, roast: String) {
            shown += Shown(report.failure, streak)
            reports += report
        }

        override suspend fun succeeded(roast: String) {
            shown += Shown(null, 0)
        }
    }

    /** Completing it stands for the moment in which no new results arrive. */
    private var quiet = CompletableDeferred<Unit>()

    // Unconfined coroutines run right away on the test thread, so nothing here depends on real time.
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val reporter = FailureReporter(scope, announcer, RoastPicker()) { quiet.await() }

    private val success = Shown(null, 0)
    private val test = Failure.Test(TestResult(passed = 3, failed = 1))

    @Test
    fun `waits for more results before showing anything`() {
        reporter.reportFailure(FailureReport(Failure.Run))
        assertEquals(emptyList<Shown>(), shown)

        settle()
        assertEquals(listOf(Shown(Failure.Run, 1)), shown)
    }

    @Test
    fun `shows and counts one failure once with test before build before run`() {
        fail(Failure.Run, test, Failure.Build)
        fail(Failure.Build, Failure.Run)
        fail(Failure.Run, Failure.Run)

        assertEquals(listOf(Shown(test, 1), Shown(Failure.Build, 2), Shown(Failure.Run, 3)), shown)
    }

    @Test
    fun `keeps useful parts of the other reports`() {
        val rerun = action()
        reporter.reportFailure(FailureReport(Failure.Run, "App · 종료 코드 1", "run output", secondaryAction = rerun))
        reporter.reportFailure(FailureReport(Failure.Build, "compileJava", "build output"))
        reporter.reportFailure(FailureReport(test, "UserServiceTest"))
        settle()

        val report = reports.single()
        assertEquals("UserServiceTest", report.detail)
        assertEquals("build output", report.output)
        assertSame(rerun, report.secondaryAction)
    }

    @Test
    fun `prefers the test report that knows the counts`() {
        fail(Failure.Test(null), test, Failure.Test(null))

        assertEquals(listOf(Shown(test, 1)), shown)
    }

    @Test
    fun `takes the detail from another report about the same activity only`() {
        reporter.reportFailure(FailureReport(Failure.Run))
        reporter.reportFailure(FailureReport(Failure.Run, "DemoApplication · 종료 코드 42"))
        settle()
        reporter.reportFailure(FailureReport(Failure.Build))
        reporter.reportFailure(FailureReport(Failure.Run, "DemoApplication · 종료 코드 1"))
        settle()

        assertEquals(listOf("DemoApplication · 종료 코드 42", null), reports.map { it.detail })
    }

    @Test
    fun `a server that stays up counts as a success`() {
        repeat(2) { fail(Failure.Run) }
        reporter.reportSuccessAfter(ZERO, Activity.RUN) { false }
        settle()
        assertEquals(2, shown.size)

        reporter.reportSuccessAfter(ZERO, Activity.RUN) { true }
        settle()
        assertEquals(success, shown.last())
    }

    @Test
    fun `a failure outweighs successes that arrive with it`() {
        fail(Failure.Run)
        reporter.reportSuccess(Activity.BUILD)
        reporter.reportFailure(FailureReport(Failure.Run))
        reporter.reportSuccess(Activity.RUN)
        settle()

        assertEquals(listOf(Shown(Failure.Run, 1), Shown(Failure.Run, 2)), shown)
    }

    @Test
    fun `celebrates success after two failures once and starts over`() {
        fail(Failure.Run)
        fail(Failure.Run)
        succeed(Activity.RUN)
        succeed(Activity.RUN)
        fail(Failure.Run)

        assertEquals(listOf(Shown(Failure.Run, 1), Shown(Failure.Run, 2), success, Shown(Failure.Run, 1)), shown)
    }

    @Test
    fun `success after one failure is silent but starts over`() {
        fail(Failure.Build)
        succeed(Activity.TEST)
        fail(Failure.Build)

        assertEquals(listOf(Shown(Failure.Build, 1), Shown(Failure.Build, 1)), shown)
    }

    @Test
    fun `the build before a run does not end a streak of failing runs`() {
        repeat(3) {
            succeed(Activity.BUILD)
            fail(Failure.Run)
        }
        succeed(Activity.BUILD)

        assertEquals(listOf(1, 2, 3), shown.map { it.streak })
    }

    @Test
    fun `a successful build ends a streak of failing builds`() {
        repeat(2) { fail(Failure.Build) }
        succeed(Activity.BUILD)

        assertEquals(success, shown.last())
    }

    @Test
    fun `console errors are shown at once and do not touch the streak`() {
        fail(Failure.Run)
        reporter.reportFailure(FailureReport(Failure.Console(500)))
        assertEquals(Shown(Failure.Console(500), 0), shown.last())

        fail(Failure.Run)
        assertEquals(Shown(Failure.Run, 2), shown.last())
    }

    @Test
    fun `a console error does not hide a failure that is about to be shown`() {
        reporter.reportFailure(FailureReport(Failure.Run))
        reporter.reportFailure(FailureReport(Failure.Console(null)))
        settle()

        assertEquals(listOf(Shown(Failure.Console(null), 0), Shown(Failure.Run, 1)), shown)
    }

    @Test
    fun `shows nothing after the project is closed`() {
        reporter.reportFailure(FailureReport(Failure.Run))
        scope.cancel()
        settle()
        reporter.reportFailure(FailureReport(Failure.Console(500)))

        assertEquals(emptyList<Shown>(), shown)
    }

    private fun fail(vararg failures: Failure) {
        failures.forEach { reporter.reportFailure(FailureReport(it)) }
        settle()
    }

    private fun succeed(activity: Activity) {
        reporter.reportSuccess(activity)
        settle()
    }

    private fun settle() {
        val current = quiet
        quiet = CompletableDeferred()
        current.complete(Unit)
    }

    private fun action() = object : AnAction() {
        override fun actionPerformed(e: AnActionEvent) = Unit
    }
}
