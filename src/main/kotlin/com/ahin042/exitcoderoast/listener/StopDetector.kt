package com.ahin042.exitcoderoast.listener

import com.intellij.execution.process.BaseProcessHandler
import com.intellij.execution.process.ProcessHandler
import com.intellij.openapi.externalSystem.model.task.ExternalSystemTask
import com.intellij.openapi.externalSystem.model.task.ExternalSystemTaskState
import com.intellij.openapi.externalSystem.service.execution.ExternalSystemProcessHandler
import com.intellij.openapi.util.Key
import com.intellij.openapi.util.UserDataHolder

/** Tells processes that the user stopped apart from those that ended on their own. */
object StopDetector {
    private val STOPPED_FROM_IDE = Key.create<Boolean>("com.ahin042.exitcoderoast.stoppedFromIde")

    /**
     * Has to be called when [handler] is about to terminate.
     *
     * If the process is still alive at that point, the IDE is ending it, for example because the user closed its tab.
     */
    fun processTerminating(handler: ProcessHandler) {
        if (handler is BaseProcessHandler<*> && handler.process.isAlive) handler.putUserData(STOPPED_FROM_IDE, true)
    }

    /** Has to be called when [task] is about to be canceled. Its state is not enough, a canceled Gradle build ends as failed. */
    fun taskCanceling(task: ExternalSystemTask) {
        (task as? UserDataHolder)?.putUserData(STOPPED_FROM_IDE, true)
    }

    /** The first check covers the Stop and Rerun buttons. */
    fun wasStopped(handler: ProcessHandler): Boolean =
        handler.getUserData(ProcessHandler.TERMINATION_REQUESTED) == true ||
            handler.getUserData(STOPPED_FROM_IDE) == true ||
            wasCanceled(handler)

    /** Gradle builds can also be canceled from the progress bar and the Build window. */
    private fun wasCanceled(handler: ProcessHandler): Boolean {
        val task = (handler as? ExternalSystemProcessHandler)?.task ?: return false
        return (task as? UserDataHolder)?.getUserData(STOPPED_FROM_IDE) == true ||
            task.state == ExternalSystemTaskState.CANCELING ||
            task.state == ExternalSystemTaskState.CANCELED
    }
}
