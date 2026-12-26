package com.ahin042.exitcoderoast.listener

import com.intellij.execution.process.BaseProcessHandler
import com.intellij.execution.process.ProcessHandler
import com.intellij.openapi.util.Key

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

    /** The first check covers the Stop and Rerun buttons. */
    fun wasStopped(handler: ProcessHandler): Boolean =
        handler.getUserData(ProcessHandler.TERMINATION_REQUESTED) == true || handler.getUserData(STOPPED_FROM_IDE) == true
}
