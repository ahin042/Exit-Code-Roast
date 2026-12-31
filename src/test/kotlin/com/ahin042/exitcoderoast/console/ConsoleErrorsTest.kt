package com.ahin042.exitcoderoast.console

import com.intellij.execution.process.NopProcessHandler
import com.intellij.execution.process.ProcessListener
import com.intellij.execution.runners.ExecutionEnvironment
import com.intellij.openapi.Disposable
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

class ConsoleErrorsTest {
    /** Tells whether the listener that was added to it has been removed again. */
    private class Process : NopProcessHandler() {
        var released = false
            private set

        override fun addProcessListener(listener: ProcessListener, parentDisposable: Disposable) {
            super.addProcessListener(listener, parentDisposable)
            Disposer.register(parentDisposable) { released = true }
        }
    }

    // Only needed to report an error, which no test here does.
    private val project = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(Project::class.java)) { _, method, _ ->
        error("Unexpected call: ${method.name}")
    } as Project
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val errors = ConsoleErrors(project, scope)

    @After
    fun tearDown() {
        Disposer.dispose(errors)
        scope.cancel()
    }

    @Test
    fun `stops watching when the process ends`() {
        val ended = watch(Process())
        val running = watch(Process())
        assertFalse(ended.released)

        ended.destroyProcess()

        assertTrue(ended.released)
        assertFalse(running.released)
    }

    @Test
    fun `does not keep watching a process that has already ended`() {
        val process = Process().apply {
            startNotify()
            destroyProcess()
        }

        errors.watch(ExecutionEnvironment(), process)

        assertTrue(process.released)
    }

    @Test
    fun `stops watching when the project is closed`() {
        val process = watch(Process())

        Disposer.dispose(errors)

        assertTrue(process.released)
    }

    private fun watch(process: Process): Process {
        errors.watch(ExecutionEnvironment(), process)
        process.startNotify()
        return process
    }
}
