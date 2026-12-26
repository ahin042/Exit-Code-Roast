package com.ahin042.exitcoderoast.listener

import com.ahin042.exitcoderoast.action.ShowFailedTestAction
import com.ahin042.exitcoderoast.message.Failure
import com.ahin042.exitcoderoast.message.TestResult
import com.intellij.execution.testframework.sm.runner.SMTRunnerEventsAdapter
import com.intellij.execution.testframework.sm.runner.SMTestProxy
import com.intellij.execution.testframework.sm.runner.states.TestStateInfo.Magnitude
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.ModalityState
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project

/** Reports test runs that the IDE shows as a tree of tests. */
class TestFailureListener(private val project: Project) : SMTRunnerEventsAdapter() {
    override fun onTestingFinished(testsRoot: SMTestProxy.SMRootTestProxy) {
        // The last results of a Gradle run may still be waiting for the UI thread, so get in line behind them.
        ApplicationManager.getApplication().invokeLater({
            val wasStopped = testsRoot.handler?.let(StopDetector::wasStopped) ?: false
            if (!wasStopped) report(TestSummary.of(testsRoot))
        }, ModalityState.any(), project.disposed)
    }

    private fun report(summary: TestSummary) {
        val reporter = project.service<FailureReporter>()
        val first = summary.failed.firstOrNull()
        if (first == null) {
            if (summary.passed > 0) reporter.reportSuccess(Activity.TEST)
            return
        }
        reporter.reportFailure(
            FailureReport(
                failure = Failure.Test(TestResult(summary.passed, summary.failed.size)),
                detail = summary.failedSuites,
                output = first.stacktrace.orEmpty(),
                findPrimaryAction = { ShowFailedTestAction.create(project, first) },
            ),
        )
    }
}

/** @property failedSuites names the classes or files of the failed tests, such as `UserServiceTest 외 1개` */
internal class TestSummary private constructor(val passed: Int, val failed: List<SMTestProxy>, val failedSuites: String) {
    companion object {
        fun of(root: SMTestProxy): TestSummary {
            val tests = root.allTests.filter { it !== root }
            // A suite can fail without a failed test, for example when its setup throws.
            val failed = tests.filter { test -> test.hasFailed && test.children.none { it.hasFailed } }
            val suites = failed.map { suiteName(it, root) }.distinct()
            return TestSummary(
                passed = tests.count { !it.isSuite && it.wasLaunched() && it.isPassed },
                failed = failed,
                failedSuites = if (suites.size > 1) "${suites.first()} 외 ${suites.size - 1}개" else suites.firstOrNull().orEmpty(),
            )
        }

        /** Unlike `isDefect`, this leaves out ignored tests. */
        private val SMTestProxy.hasFailed: Boolean
            get() = magnitudeInfo == Magnitude.FAILED_INDEX || magnitudeInfo == Magnitude.ERROR_INDEX

        private fun suiteName(test: SMTestProxy, root: SMTestProxy): String {
            // java:test://com.example.UserServiceTest/findsUser
            val javaClass = test.locationUrl?.takeIf { it.startsWith("java:") }
                ?.substringAfter("://")?.substringBefore('/')?.substringAfterLast('.')
            return javaClass ?: (test.parent?.takeIf { it !== root } ?: test).presentableName
        }
    }
}
