package com.ahin042.exitcoderoast.action

import com.ahin042.exitcoderoast.message.Texts
import com.intellij.notification.Notification
import com.intellij.notification.NotificationAction
import com.intellij.openapi.actionSystem.AnActionEvent

/** Turns off notifications about console errors. They come back when the IDE is restarted. */
class MuteAction : NotificationAction(Texts.current.mute) {
    override fun actionPerformed(e: AnActionEvent, notification: Notification) {
        isMuted = true
        notification.expire()
    }

    companion object {
        /** Only kept in memory, so a restart resets it. */
        @Volatile
        var isMuted: Boolean = false
            private set
    }
}
