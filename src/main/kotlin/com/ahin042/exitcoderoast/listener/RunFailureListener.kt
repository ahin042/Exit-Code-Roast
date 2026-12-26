package com.ahin042.exitcoderoast.listener

import com.ahin042.exitcoderoast.action.RerunAction
import com.ahin042.exitcoderoast.message.Failure
import com.ahin042.exitcoderoast.message.Texts
import com.intellij.execution.ExecutionListener
import com.intellij.execution.RunCanceledByUserException
import com.intellij.execution.process.ProcessEvent
import com.intellij.execution.process.ProcessHandler
import com.intellij.execution.process.ProcessListener
import com.intellij.execution.process.ProcessOutputTypes
import com.intellij.execution.runners.ExecutionEnvironment
import com.intellij.execution.testframework.sm.runner.ui.SMTRunnerConsoleView
import com.intellij.openapi.components.service
import com.intellij.openapi.externalSystem.service.execution.ExternalSystemRunConfiguration
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Key
import java.util.concurrent.CancellationException
import kotlin.time.Duration.Companion.seconds

/** Reports processes that end with an exit code other than 0. */
class RunFailureListener(private val project: Project) : ExecutionListener {
    private val reporter get() = project.service<FailureReporter>()

    override fun processStarting(executorId: String, env: ExecutionEnvironment, handler: ProcessHandler) = OutputTail.attach(handler)

    override fun processStarted(executorId: String, env: ExecutionEnvironment, handler: ProcessHandler) {
        // Some processes are started before the IDE gets to call processStarting.
        OutputTail.attach(handler)
        // A server does not end on its own, so there is no exit code that tells that it started well.
        // Long builds and tests do not count.
        reporter.reportSuccessAfter(SERVER_IS_UP_AFTER, Activity.RUN) {
            !handler.isProcessTerminating && !handler.isProcessTerminated && activityOf(env) == Activity.RUN
        }
    }

    override fun processTerminating(executorId: String, env: ExecutionEnvironment, handler: ProcessHandler) =
        StopDetector.processTerminating(handler)

    override fun processTerminated(executorId: String, env: ExecutionEnvironment, handler: ProcessHandler, exitCode: Int) {
        val output = OutputTail.detach(handler)
        when {
            StopDetector.wasStopped(handler) -> return
            exitCode == 0 -> reporter.reportSuccess(activityOf(env))
            else -> reportFailure(env, Texts.current.exitCode(exitCode.toString()), output)
        }
    }

    override fun processNotStarted(executorId: String, env: ExecutionEnvironment, cause: Throwable?) {
        // Without a cause a task before the launch failed or was canceled. Failed builds have their own listeners.
        if (cause == null || cause is CancellationException || cause is RunCanceledByUserException) return
        reportFailure(env, Texts.current.notStarted, output = "")
    }

    private fun reportFailure(env: ExecutionEnvironment, reason: String, output: String) = reporter.reportFailure(
        FailureReport(
            failure = when (activityOf(env)) {
                Activity.RUN -> Failure.Run
                Activity.BUILD -> Failure.Build
                Activity.TEST -> Failure.Test(result = null)
            },
            // The exit code of a Gradle run is always 1. GradleFailureListener knows the one of the program.
            detail = if (env.runProfile is ExternalSystemRunConfiguration) null else "${env.runProfile.name} · $reason",
            output = output,
            secondaryAction = RerunAction(env),
        ),
    )

    private companion object {
        val SERVER_IS_UP_AFTER = 30.seconds
    }
}

/** `run`, `bootRun`, `quarkusDev` or the `:com.example.App.main()` that the IDE creates to run a class. */
private val RUN_TASK = Regex("""(?:^|:)run$|Run$|Dev$|\.main\(\)$""")
private val FILE_NAME = Regex("""\.[a-z]{2,4}$""")
private val NOT_A_LETTER = Regex("""[^A-Za-z]+""")
private val TEST_WORDS = setOf("test", "tests")
private val BUILD_WORDS = setOf("build", "compile", "package", "verify", "install", "lint")

/** Tells what kind of process [env] starts. Tests are only recognized once the process has been started. */
internal fun activityOf(env: ExecutionEnvironment): Activity {
    val profile = env.runProfile
    return when {
        profile is ExternalSystemRunConfiguration ->
            if (profile.settings.taskNames.any(RUN_TASK::containsMatchIn)) Activity.RUN else Activity.BUILD
        env.contentToReuse?.executionConsole is SMTRunnerConsoleView -> Activity.TEST
        else -> activityOf(profile.name)
    }
}

/** npm scripts and Maven goals are told apart by their name, such as `build:prod` or `app [clean,install]`. */
private fun activityOf(name: String): Activity {
    if (FILE_NAME.containsMatchIn(name)) return Activity.RUN
    val words = name.substringAfterLast('[').split(NOT_A_LETTER)
    return when {
        words.any { it in TEST_WORDS } -> Activity.TEST
        words.any { it in BUILD_WORDS } -> Activity.BUILD
        else -> Activity.RUN
    }
}

/** Keeps the end of some output in memory. */
internal class OutputTail : ProcessListener {
    private val text = StringBuilder()

    fun append(chunk: String) {
        synchronized(text) {
            text.append(chunk)
            if (text.length > 2 * MAX_LENGTH) text.delete(0, text.length - MAX_LENGTH)
        }
    }

    fun content(): String = synchronized(text) { text.takeLast(MAX_LENGTH).toString() }

    override fun onTextAvailable(event: ProcessEvent, outputType: Key<*>) {
        if (outputType != ProcessOutputTypes.SYSTEM) append(event.text)
    }

    companion object {
        private const val MAX_LENGTH = 64 * 1024
        private val KEY = Key.create<OutputTail>("com.ahin042.exitcoderoast.outputTail")

        fun attach(handler: ProcessHandler) {
            if (handler.getUserData(KEY) != null) return
            val tail = OutputTail()
            handler.putUserData(KEY, tail)
            handler.addProcessListener(tail)
        }

        fun detach(handler: ProcessHandler): String {
            val tail = handler.getUserData(KEY) ?: return ""
            handler.putUserData(KEY, null)
            handler.removeProcessListener(tail)
            return tail.content()
        }
    }
}
