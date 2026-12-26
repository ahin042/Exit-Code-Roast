package com.ahin042.exitcoderoast.action

import com.ahin042.exitcoderoast.location.ErrorLocationParser
import com.ahin042.exitcoderoast.message.Texts
import com.intellij.execution.testframework.sm.runner.SMTestProxy
import com.intellij.notification.Notification
import com.intellij.notification.NotificationAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.application.ReadAction
import com.intellij.openapi.fileEditor.OpenFileDescriptor
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.util.concurrency.annotations.RequiresBackgroundThread
import java.util.concurrent.Callable

/** Opens the source of a failed test. */
class ShowFailedTestAction private constructor(
    private val file: VirtualFile,
    private val open: (Project) -> OpenFileDescriptor,
) : NotificationAction(Texts.current.showFailedTest) {
    override fun actionPerformed(e: AnActionEvent, notification: Notification) {
        val project = e.project ?: return
        if (file.isValid) open(project).navigate(true)
    }

    companion object {
        /** Prefers the line that failed over the start of the test. Returns null when the source is not found. */
        @RequiresBackgroundThread
        fun create(project: Project, test: SMTestProxy): ShowFailedTestAction? =
            ReadAction.nonBlocking(Callable { find(project, test) }).expireWith(project).executeSynchronously()

        private fun find(project: Project, test: SMTestProxy): ShowFailedTestAction? {
            val location = test.getLocation(project, GlobalSearchScope.projectScope(project)) ?: return null
            val file = location.virtualFile ?: return null
            val failedLine = ErrorLocationParser.parse(test.stacktrace.orEmpty())
                .firstOrNull { it.path.substringAfterLast('/') == file.name }?.line
            if (failedLine != null) return ShowFailedTestAction(file) { OpenFileDescriptor(it, file, failedLine - 1, 0) }
            val offset = location.psiElement.textOffset
            return ShowFailedTestAction(file) { OpenFileDescriptor(it, file, offset) }
        }
    }
}
