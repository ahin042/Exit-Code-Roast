package com.ahin042.exitcoderoast.listener

import com.ahin042.exitcoderoast.message.Texts
import com.intellij.execution.testframework.sm.runner.SMTestProxy
import org.junit.Assert.assertEquals
import org.junit.Test

class TestSummaryTest {
    private val root = SMTestProxy.SMRootTestProxy()

    @Test
    fun `counts passed and failed tests`() {
        val suite = suite("com.example.UserServiceTest")
        test(suite, "saves") { setFinished() }
        test(suite, "finds") { setTestFailed("boom", null, false) }
        test(suite, "crashes") { setTestFailed("boom", null, true) }

        val summary = TestSummary.of(root)

        assertEquals(1, summary.passed)
        assertEquals(listOf("finds", "crashes"), summary.failed.map { it.name })
        assertEquals("UserServiceTest", summary.failedSuites)
    }

    @Test
    fun `ignored tests neither pass nor fail`() {
        val suite = suite("com.example.UserServiceTest")
        test(suite, "saves") { setFinished() }
        test(suite, "later") { setTestIgnored("not now", null) }
        suite.setFinished()

        val summary = TestSummary.of(root)

        assertEquals(1, summary.passed)
        assertEquals(emptyList<SMTestProxy>(), summary.failed)
    }

    @Test
    fun `interrupted tests neither pass nor fail`() {
        val suite = suite("com.example.UserServiceTest")
        test(suite, "saves") { setFinished() }
        test(suite, "hangs") { setTerminated() }

        val summary = TestSummary.of(root)

        assertEquals(1, summary.passed)
        assertEquals(emptyList<SMTestProxy>(), summary.failed)
    }

    @Test
    fun `names the first suite and how many others failed`() {
        for (name in listOf("com.example.UserServiceTest", "com.example.PostServiceTest", "com.example.TagServiceTest")) {
            test(suite(name), "works") { setTestFailed("boom", null, false) }
        }

        assertEquals(Texts.current.andMore("UserServiceTest", 2), TestSummary.of(root).failedSuites)
    }

    @Test
    fun `uses the file name when there is no class`() {
        val file = SMTestProxy("user.test.js", true, null).also(root::addChild)
        test(file, "finds a user", url = null) { setTestFailed("boom", null, false) }

        assertEquals("user.test.js", TestSummary.of(root).failedSuites)
    }

    private fun suite(className: String) = SMTestProxy(className, true, "java:suite://$className").also(root::addChild)

    private fun test(
        suite: SMTestProxy,
        name: String,
        url: String? = "java:test://${suite.name}/$name",
        finish: SMTestProxy.() -> Unit,
    ) {
        val test = SMTestProxy(name, false, url)
        suite.addChild(test)
        test.setStarted()
        test.finish()
    }
}
