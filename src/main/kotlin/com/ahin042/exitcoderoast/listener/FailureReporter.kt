package com.ahin042.exitcoderoast.listener

import com.ahin042.exitcoderoast.action.OpenErrorLocationAction
import com.ahin042.exitcoderoast.location.ErrorLocationParser
import com.ahin042.exitcoderoast.message.Failure
import com.ahin042.exitcoderoast.message.RoastPicker
import com.ahin042.exitcoderoast.notify.RoastNotifier
import com.ahin042.exitcoderoast.streak.FailureStreak
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.components.Service
import com.intellij.openapi.project.Project
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** What the user started. Later entries win when one failure is detected in several ways. */
enum class Activity { RUN, BUILD, TEST }

/**
 * A failure found by one of the listeners.
 *
 * @property detail describes the failure when a source location is not available or not enough
 * @property output text to search for the source location; it is dropped after that
 * @property findPrimaryAction looks for a better first button than the one that opens the source location.
 *   It runs on a background thread.
 */
class FailureReport(
    val failure: Failure,
    val detail: String? = null,
    val output: String = "",
    val findPrimaryAction: (() -> AnAction?)? = null,
    val secondaryAction: AnAction? = null,
)

/** Shows the result to the user. */
interface Announcer {
    suspend fun failed(report: FailureReport, streak: Int, roast: String)

    suspend fun succeeded(roast: String)
}

/**
 * Receives the results from all listeners and shows at most one notification for each of them.
 *
 * One Gradle test run can fail as a run, a build and a test at almost the same time.
 * Results are therefore collected until no new one arrives for a moment, and then handled together.
 */
@Service(Service.Level.PROJECT)
class FailureReporter internal constructor(
    private val scope: CoroutineScope,
    private val announcer: Announcer,
    private val picker: RoastPicker,
    private val waitForMore: suspend () -> Unit,
) {
    constructor(project: Project, scope: CoroutineScope) :
        this(scope, BalloonAnnouncer(project), RoastPicker(), { delay(1.seconds) })

    private val lock = Any()
    private val streak = FailureStreak()
    private val failures = mutableListOf<FailureReport>()
    private val successes = mutableSetOf<Activity>()
    private var lastFailure: Activity? = null
    private var pending: Job? = null

    fun reportFailure(report: FailureReport) {
        if (report.failure is Failure.Console) {
            // The server is still running, so this neither counts as a failed run nor belongs to one.
            scope.launch { announcer.failed(report, 0, picker.pickFailure(report.failure, 0)) }
        } else {
            collect { failures += report }
        }
    }

    fun reportSuccess(activity: Activity) = collect { successes += activity }

    /** Reports a success after [wait] if [isSuccess] still holds by then. */
    fun reportSuccessAfter(wait: Duration, activity: Activity, isSuccess: () -> Boolean) {
        scope.launch {
            delay(wait)
            if (isSuccess()) reportSuccess(activity)
        }
    }

    private fun collect(add: () -> Unit) = synchronized(lock) {
        add()
        pending?.cancel()
        pending = scope.launch {
            waitForMore()
            handleCollected()
        }
    }

    private suspend fun handleCollected() {
        var report: FailureReport? = null
        var count = 0
        var streakEnded = false
        synchronized(lock) {
            report = merge(failures)
            if (report != null) {
                count = streak.recordFailure()
                lastFailure = report?.failure?.activity
            } else if (successes.any(::endsStreak)) {
                streakEnded = streak.recordSuccess()
            }
            failures.clear()
            successes.clear()
        }
        report?.let { announcer.failed(it, count, picker.pickFailure(it.failure, count)) }
        if (streakEnded) announcer.succeeded(picker.pickSuccess())
    }

    /** Every run starts with a build, so a successful build says nothing about failing runs and tests. */
    private fun endsStreak(success: Activity) = success != Activity.BUILD || lastFailure == Activity.BUILD

    private fun merge(reports: List<FailureReport>): FailureReport? {
        val sorted = reports.sortedWith(
            compareByDescending<FailureReport> { it.failure.activity }.thenByDescending { it.hasTestCounts },
        )
        val main = sorted.firstOrNull() ?: return null
        return FailureReport(
            failure = main.failure,
            detail = sorted.filter { it.failure.activity == main.failure.activity }.firstNotNullOfOrNull { it.detail },
            output = sorted.firstOrNull { it.output.isNotBlank() }?.output.orEmpty(),
            findPrimaryAction = main.findPrimaryAction,
            secondaryAction = sorted.firstNotNullOfOrNull { it.secondaryAction },
        )
    }

    private val FailureReport.hasTestCounts: Boolean get() = (failure as? Failure.Test)?.result != null

    private val Failure.activity: Activity
        get() = when (this) {
            is Failure.Test -> Activity.TEST
            Failure.Build -> Activity.BUILD
            Failure.Run, is Failure.Console -> Activity.RUN
        }
}

private class BalloonAnnouncer(private val project: Project) : Announcer {
    override suspend fun failed(report: FailureReport, streak: Int, roast: String) {
        val (primary, open) = withContext(Dispatchers.IO) {
            report.findPrimaryAction?.invoke() to
                OpenErrorLocationAction.create(project, ErrorLocationParser.parse(report.output))
        }
        val details = listOf(report.detail, open?.description)
        // The file and line say the most about broken builds and server errors. Elsewhere they only complete the picture.
        val locationFirst = report.failure == Failure.Build || report.failure is Failure.Console
        val detail = (if (locationFirst) details.reversed() else details).firstNotNullOfOrNull { it }
        val actions = listOfNotNull(primary ?: open, report.secondaryAction)
        RoastNotifier.notifyFailure(project, report.failure, streak, roast, detail, actions)
    }

    override suspend fun succeeded(roast: String) = RoastNotifier.notifySuccess(project, roast)
}
