package com.ahin042.exitcoderoast.action

import com.intellij.execution.runners.ExecutionEnvironment
import com.intellij.execution.runners.ExecutionUtil
import com.intellij.notification.Notification
import com.intellij.notification.NotificationAction
import com.intellij.openapi.actionSystem.AnActionEvent

/** Repeats whatever failed and closes the notification. */
class RerunAction(private val rerun: () -> Unit) : NotificationAction("다시 실행") {
    constructor(environment: ExecutionEnvironment) : this({ ExecutionUtil.restart(environment) })

    override fun actionPerformed(e: AnActionEvent, notification: Notification) {
        notification.expire()
        rerun()
    }
}
