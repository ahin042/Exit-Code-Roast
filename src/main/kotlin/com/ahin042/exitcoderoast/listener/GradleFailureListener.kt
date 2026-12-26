package com.ahin042.exitcoderoast.listener

import com.ahin042.exitcoderoast.message.Failure
import com.ahin042.exitcoderoast.message.Texts
import com.intellij.execution.process.ProcessOutputType
import com.intellij.openapi.components.service
import com.intellij.openapi.externalSystem.model.task.ExternalSystemTaskId
import com.intellij.openapi.externalSystem.model.task.ExternalSystemTaskNotificationListener
import com.intellij.openapi.externalSystem.model.task.ExternalSystemTaskType
import com.intellij.openapi.externalSystem.service.internal.ExternalSystemProcessingManager
import org.jetbrains.plugins.gradle.util.GradleConstants
import java.util.concurrent.ConcurrentHashMap

/**
 * Finds out why a Gradle run failed. Loaded only when the Gradle plugin is available.
 *
 * [RunFailureListener] sees the same runs, but only knows that they failed.
 */
class GradleFailureListener : ExternalSystemTaskNotificationListener {
    private val outputs = ConcurrentHashMap<ExternalSystemTaskId, OutputTail>()

    override fun onStart(projectPath: String, id: ExternalSystemTaskId) {
        if (id.type == ExternalSystemTaskType.EXECUTE_TASK && id.projectSystemId == GradleConstants.SYSTEM_ID) {
            outputs[id] = OutputTail()
        }
    }

    override fun onTaskOutput(id: ExternalSystemTaskId, text: String, outputType: ProcessOutputType) {
        outputs[id]?.append(text)
    }

    override fun beforeCancel(id: ExternalSystemTaskId) {
        // Gradle reports a canceled run as failed.
        if (outputs.remove(id) == null) return
        ExternalSystemProcessingManager.getInstance().findTask(id)?.let(StopDetector::taskCanceling)
    }

    override fun onFailure(projectPath: String, id: ExternalSystemTaskId, exception: Exception) {
        val output = outputs.remove(id)?.content() ?: return
        val project = id.findProject() ?: return
        val reason = output + "\n" + exception.message.orEmpty()
        val task = FAILED_TASK.find(reason)?.groupValues?.get(1)
        val exitCode = EXIT_CODE.find(reason)?.groupValues?.get(1)
        val report = when {
            FAILED_TESTS in reason -> FailureReport(Failure.Test(result = null), task, output)
            exitCode != null -> FailureReport(Failure.Run, "${programName(task)} · ${Texts.current.exitCode(exitCode)}", output)
            else -> FailureReport(Failure.Build, task, output)
        }
        project.service<FailureReporter>().reportFailure(report)
    }

    override fun onEnd(projectPath: String, id: ExternalSystemTaskId) {
        outputs.remove(id)
    }

    /** Turns `:com.example.DemoApplication.main()` into `DemoApplication`. Other tasks keep their name. */
    private fun programName(task: String?): String {
        if (task == null) return "Gradle"
        return if (task.endsWith(MAIN)) task.removeSuffix(MAIN).substringAfterLast(':').substringAfterLast('.') else task
    }

    private companion object {
        const val MAIN = ".main()"
        const val FAILED_TESTS = "There were failing tests"
        val FAILED_TASK = Regex("""Execution failed for task '([^']+)'""")
        val EXIT_CODE = Regex("""finished with non-zero exit value (-?\d+)""")
    }
}
