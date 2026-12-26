package com.ahin042.exitcoderoast.action

import com.ahin042.exitcoderoast.location.ErrorLocation
import com.ahin042.exitcoderoast.message.Texts
import com.intellij.notification.Notification
import com.intellij.notification.NotificationAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.application.ReadAction
import com.intellij.openapi.fileEditor.OpenFileDescriptor
import com.intellij.openapi.project.DumbService
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.ProjectFileIndex
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.search.FilenameIndex
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.util.concurrency.annotations.RequiresBackgroundThread
import java.util.concurrent.Callable

/** Opens the place in the project where the error happened. */
class OpenErrorLocationAction(
    private val file: VirtualFile,
    private val line: Int,
    private val column: Int? = null,
) : NotificationAction(Texts.current.openErrorLocation) {
    /** Text for the detail line of the notification. */
    val description: String = "${file.name} · ${Texts.current.line(line)}"

    override fun actionPerformed(e: AnActionEvent, notification: Notification) {
        val project = e.project ?: return
        if (file.isValid) OpenFileDescriptor(project, file, line - 1, (column ?: 1) - 1).navigate(true)
    }

    companion object {
        /** Uses the first of [locations] that belongs to the project. Returns null when none does. */
        @RequiresBackgroundThread
        fun create(project: Project, locations: List<ErrorLocation>): OpenErrorLocationAction? {
            if (locations.isEmpty()) return null
            return ReadAction.nonBlocking(
                Callable {
                    locations.firstNotNullOfOrNull { location ->
                        findFile(project, location.path)?.let { OpenErrorLocationAction(it, location.line, location.column) }
                    }
                },
            ).expireWith(project).executeSynchronously()
        }

        private fun findFile(project: Project, path: String): VirtualFile? {
            val normalized = path.replace('\\', '/')
            val exact = LocalFileSystem.getInstance().findFileByPath(normalized)
            if (exact != null) return exact.takeIf { ProjectFileIndex.getInstance(project).isInContent(it) }
            return findFileByName(project, normalized)
        }

        private fun findFileByName(project: Project, path: String): VirtualFile? {
            if (DumbService.isDumb(project)) return null
            val suffix = path.split('/').filterNot { it.isEmpty() || it == "." || it == ".." }.joinToString("/")
            val fileName = suffix.substringAfterLast('/')
            val candidates = FilenameIndex.getVirtualFilesByName(fileName, GlobalSearchScope.projectScope(project))
            // Kotlin files do not have to be in a directory that matches their package.
            return candidates.filter { it.path.endsWith("/$suffix") }.ifEmpty {
                if (fileName.endsWith(".kt")) candidates else emptyList()
            }.singleOrNull()
        }
    }
}
