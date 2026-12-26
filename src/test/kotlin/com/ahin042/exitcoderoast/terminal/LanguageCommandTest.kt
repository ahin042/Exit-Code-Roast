package com.ahin042.exitcoderoast.terminal

import com.ahin042.exitcoderoast.message.Language
import com.intellij.openapi.util.SystemInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.io.path.writeText

class LanguageCommandTest {
    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var settings: Path
    private lateinit var bin: Path

    @Before
    fun install() {
        settings = folder.root.toPath().resolve("Application Support/exit-code-roast")
        bin = LanguageCommand.install(settings)
    }

    @Test
    fun `sets the language`() {
        assertEquals(0, error("in", "english"))
        assertEquals(Language.ENGLISH, language())

        assertEquals(0, error("in", "korea"))
        assertEquals(Language.KOREAN, language())

        assertEquals(0, error("IN", "English"))
        assertEquals(Language.ENGLISH, language())

        assertEquals(0, error("in", "korean"))
        assertEquals(Language.KOREAN, language())
    }

    @Test
    fun `keeps the language when the command is not understood`() {
        error("in", "english")

        assertNotEquals(0, error())
        assertNotEquals(0, error("in"))
        assertNotEquals(0, error("in", "french"))
        assertNotEquals(0, error("english"))
        assertEquals(Language.ENGLISH, language())
    }

    @Test
    fun `replaces outdated scripts and keeps the language`() {
        error("in", "english")
        val script = bin.resolve("error")
        val content = script.readText()
        script.writeText("outdated")

        LanguageCommand.install(settings)

        assertEquals(content, script.readText())
        assertEquals(Language.ENGLISH, language())
    }

    @Test
    fun `other commands come first in the path`() {
        val envs = mutableMapOf("Path" to "first")

        LanguageCommand.addToPath(envs, bin)

        assertEquals(mapOf("Path" to "first${File.pathSeparator}$bin"), envs)
    }

    @Test
    fun `installs a script for Windows`() {
        assertTrue(bin.resolve("error.cmd").exists())
    }

    private fun language() = Language.read(settings.resolve("language"))

    private fun error(vararg arguments: String): Int {
        assumeFalse(SystemInfo.isWindows)
        return ProcessBuilder("sh", "-c", "error \"$@\"", "sh", *arguments)
            .apply { environment().merge("PATH", bin.toString()) { path, added -> "$path:$added" } }
            .redirectErrorStream(true)
            .redirectOutput(ProcessBuilder.Redirect.DISCARD)
            .start()
            .waitFor()
    }
}
