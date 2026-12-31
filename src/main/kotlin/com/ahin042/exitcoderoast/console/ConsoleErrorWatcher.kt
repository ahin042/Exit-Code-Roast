package com.ahin042.exitcoderoast.console

import com.ahin042.exitcoderoast.action.MuteAction
import com.ahin042.exitcoderoast.listener.Activity
import com.ahin042.exitcoderoast.listener.FailureReport
import com.ahin042.exitcoderoast.listener.FailureReporter
import com.ahin042.exitcoderoast.listener.activityOf
import com.ahin042.exitcoderoast.message.Failure
import com.ahin042.exitcoderoast.notify.Cooldown
import com.intellij.execution.ExecutionListener
import com.intellij.execution.process.ProcessEvent
import com.intellij.execution.process.ProcessHandler
import com.intellij.execution.process.ProcessListener
import com.intellij.execution.process.ProcessOutputTypes
import com.intellij.execution.runners.ExecutionEnvironment
import com.intellij.openapi.Disposable
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.util.Key
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** Watches the output of servers for errors that do not stop them. */
class ConsoleErrorWatcher(private val project: Project) : ExecutionListener {
    override fun processStarted(executorId: String, env: ExecutionEnvironment, handler: ProcessHandler) =
        project.service<ConsoleErrors>().watch(env, handler)
}

/** Reports console errors, but only one per [Cooldown] for the whole project. */
@Service(Service.Level.PROJECT)
class ConsoleErrors(private val project: Project, private val scope: CoroutineScope) : Disposable {
    private val cooldown = Cooldown(10.seconds)

    /** Stops on its own when the process ends or the project is closed. */
    fun watch(env: ExecutionEnvironment, handler: ProcessHandler) {
        val detector = ConsoleErrorDetector()
        val watching = Disposer.newDisposable(this, "Console error watcher")
        handler.addProcessListener(object : ProcessListener {
            override fun onTextAvailable(event: ProcessEvent, outputType: Key<*>) {
                if (MuteAction.isMuted || outputType == ProcessOutputTypes.SYSTEM) return
                if (detector.append(event.text, outputType)) scope.launch { report(env, handler, detector) }
            }

            override fun processTerminated(event: ProcessEvent) = Disposer.dispose(watching)
        }, watching)
        // The listener may not hear about a process that ended before it was added.
        if (handler.isProcessTerminated) Disposer.dispose(watching)
    }

    private suspend fun report(env: ExecutionEnvironment, handler: ProcessHandler, detector: ConsoleErrorDetector) {
        // Give the rest of the stack trace and the access log time to arrive.
        delay(WAIT_FOR_DETAILS)
        // Without a status it may be the reason why the server is about to stop. RunFailureListener takes care of that.
        if (detector.status == null) delay(WAIT_FOR_EXIT)
        val error = detector.take() ?: return
        if (handler.isProcessTerminating || handler.isProcessTerminated) return
        if (activityOf(env) != Activity.RUN || MuteAction.isMuted || !cooldown.tryAcquire()) return

        project.service<FailureReporter>().reportFailure(
            FailureReport(
                failure = Failure.Console(error.status),
                detail = error.exception ?: error.status?.let { "HTTP $it" } ?: env.runProfile.name,
                output = error.output,
                secondaryAction = MuteAction(),
            ),
        )
    }

    override fun dispose() = Unit

    private companion object {
        val WAIT_FOR_DETAILS = 500.milliseconds
        val WAIT_FOR_EXIT = 1500.milliseconds
    }
}
