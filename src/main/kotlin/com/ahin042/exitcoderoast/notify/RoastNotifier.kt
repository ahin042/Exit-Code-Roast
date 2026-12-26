package com.ahin042.exitcoderoast.notify

import com.ahin042.exitcoderoast.message.Failure
import com.ahin042.exitcoderoast.message.Texts
import com.intellij.notification.Notification
import com.intellij.notification.NotificationType
import com.intellij.notification.impl.NotificationFullContent
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.text.StringUtil

/** Shows roasts as notification balloons. Safe to call from any thread. */
object RoastNotifier {
    /** Must match the notification group in plugin.xml. */
    private const val GROUP_ID = "Exit Code Roast"
    private const val MIN_STREAK_IN_TITLE = 3

    fun notifyFailure(
        project: Project,
        failure: Failure,
        streak: Int,
        roast: String,
        detail: String?,
        actions: List<AnAction>,
    ) {
        RoastNotification(failureTitle(failure, streak), content(roast, detail), NotificationType.ERROR)
            .setIcon(RoastIcons.Roast)
            .addActions(actions)
            .notify(project)
    }

    fun notifySuccess(project: Project, roast: String) {
        RoastNotification(Texts.current.success, content(roast, null), NotificationType.INFORMATION).notify(project)
    }

    private fun failureTitle(failure: Failure, streak: Int): String {
        val texts = Texts.current
        val title = when (failure) {
            Failure.Run -> texts.runFailed
            Failure.Build -> texts.buildFailed
            is Failure.Test -> texts.testsFailed
            is Failure.Console -> return texts.serverError
        }
        return if (streak >= MIN_STREAK_IN_TITLE) texts.inARow(title, streak) else title
    }

    /** Notification content is HTML, so the text has to be escaped. */
    private fun content(roast: String, detail: String?): String =
        listOfNotNull(roast, detail).joinToString("<br>") { StringUtil.escapeXmlEntities(it) }

    /** Without [NotificationFullContent] a wrapped roast would push the detail line out of sight. */
    private class RoastNotification(title: String, content: String, type: NotificationType) :
        Notification(GROUP_ID, title, content, type), NotificationFullContent
}
