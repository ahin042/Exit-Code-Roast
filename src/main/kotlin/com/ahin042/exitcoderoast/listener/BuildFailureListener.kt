package com.ahin042.exitcoderoast.listener

import com.ahin042.exitcoderoast.action.RerunAction
import com.ahin042.exitcoderoast.message.Failure
import com.intellij.openapi.compiler.CompilationStatusListener
import com.intellij.openapi.compiler.CompileContext
import com.intellij.openapi.compiler.CompilerManager
import com.intellij.openapi.compiler.CompilerMessage
import com.intellij.openapi.compiler.CompilerMessageCategory
import com.intellij.openapi.components.service
import com.intellij.openapi.fileEditor.OpenFileDescriptor
import com.intellij.openapi.project.Project

/** Reports builds that the IDE runs with its own compiler. Loaded only when the Java plugin is available. */
class BuildFailureListener(private val project: Project) : CompilationStatusListener {
    override fun compilationFinished(aborted: Boolean, errors: Int, warnings: Int, compileContext: CompileContext) {
        if (aborted) return
        val reporter = project.service<FailureReporter>()
        if (errors == 0) return reporter.reportSuccess(Activity.BUILD)

        val messages = compileContext.getMessages(CompilerMessageCategory.ERROR)
        val scope = compileContext.compileScope
        reporter.reportFailure(
            FailureReport(
                failure = Failure.Build,
                detail = messages.firstOrNull()?.message?.lineSequence()?.first()?.take(MAX_DETAIL_LENGTH),
                output = messages.mapNotNull(::locationOf).joinToString("\n"),
                secondaryAction = RerunAction { CompilerManager.getInstance(project).make(scope, null) },
            ),
        )
    }

    private fun locationOf(message: CompilerMessage): String? {
        val position = message.navigatable as? OpenFileDescriptor ?: return null
        if (position.line < 0) return null
        return "${position.file.path}:${position.line + 1}:${position.column.coerceAtLeast(0) + 1}"
    }

    private companion object {
        const val MAX_DETAIL_LENGTH = 100
    }
}
