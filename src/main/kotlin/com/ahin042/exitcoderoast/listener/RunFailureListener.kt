package com.ahin042.exitcoderoast.listener

import com.ahin042.exitcoderoast.action.RerunAction
import com.ahin042.exitcoderoast.message.Failure
import com.intellij.execution.ExecutionListener
import com.intellij.execution.RunCanceledByUserException
import com.intellij.execution.process.ProcessEvent
import com.intellij.execution.process.ProcessHandler
import com.intellij.execution.process.ProcessListener
import com.intellij.execution.process.ProcessOutputTypes
import com.intellij.execution.runners.ExecutionEnvironment
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Key
import java.util.concurrent.CancellationException

/** Reports processes that end with an exit code other than 0. */
class RunFailureListener(private val project: Project) : ExecutionListener {
    private val reporter get() = project.service<FailureReporter>()

    override fun processStarting(executorId: String, env: ExecutionEnvironment, handler: ProcessHandler) = OutputTail.attach(handler)

    // Some processes are started before the IDE gets to call processStarting.
    override fun processStarted(executorId: String, env: ExecutionEnvironment, handler: ProcessHandler) = OutputTail.attach(handler)

    override fun processTerminating(executorId: String, env: ExecutionEnvironment, handler: ProcessHandler) =
        StopDetector.processTerminating(handler)

    override fun processTerminated(executorId: String, env: ExecutionEnvironment, handler: ProcessHandler, exitCode: Int) {
        val output = OutputTail.detach(handler)
        when {
            StopDetector.wasStopped(handler) -> return
            exitCode == 0 -> reporter.reportSuccess(Activity.RUN)
            else -> reportFailure(env, "종료 코드 $exitCode", output)
        }
    }

    override fun processNotStarted(executorId: String, env: ExecutionEnvironment, cause: Throwable?) {
        // Without a cause a task before the launch failed or was canceled. Failed builds have their own listeners.
        if (cause == null || cause is CancellationException || cause is RunCanceledByUserException) return
        reportFailure(env, "시작하지 못함", output = "")
    }

    private fun reportFailure(env: ExecutionEnvironment, reason: String, output: String) = reporter.reportFailure(
        FailureReport(
            failure = Failure.Run,
            detail = "${env.runProfile.name} · $reason",
            output = output,
            secondaryAction = RerunAction(env),
        ),
    )
}

/** Keeps the end of the output in memory until the process ends. */
private class OutputTail : ProcessListener {
    private val text = StringBuilder()

    override fun onTextAvailable(event: ProcessEvent, outputType: Key<*>) {
        if (outputType == ProcessOutputTypes.SYSTEM) return
        synchronized(text) {
            text.append(event.text)
            if (text.length > 2 * MAX_LENGTH) text.delete(0, text.length - MAX_LENGTH)
        }
    }

    private fun content(): String = synchronized(text) { text.takeLast(MAX_LENGTH).toString() }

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
