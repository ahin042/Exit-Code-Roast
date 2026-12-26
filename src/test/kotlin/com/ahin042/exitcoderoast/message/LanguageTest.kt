package com.ahin042.exitcoderoast.message

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlin.io.path.writeText

class LanguageTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val loader = RoastLoader()
    private val hangul = Regex("[가-힣]")

    @Test
    fun `reads the chosen language`() {
        assertEquals(Language.ENGLISH, read("en"))
        assertEquals(Language.ENGLISH, read("en \r\n"))
        assertEquals(Language.KOREAN, read("ko\n"))
    }

    @Test
    fun `falls back to Korean`() {
        assertEquals(Language.KOREAN, Language.read(folder.root.toPath().resolve("missing")))
        assertEquals(Language.KOREAN, read(""))
        assertEquals(Language.KOREAN, read("fr"))
    }

    @Test
    fun `both languages have the same kinds of roasts`() {
        for (category in RoastCategory.entries) {
            fun conditions(language: Language) = loader.load(category, language).map { it.condition }

            assertEquals(category.name, conditions(Language.KOREAN), conditions(Language.ENGLISH))
        }
    }

    @Test
    fun `English roasts are in English`() {
        val roasts = RoastCategory.entries.flatMap { loader.load(it, Language.ENGLISH) }

        assertTrue(roasts.none { hangul.containsMatchIn(it.text) })
    }

    @Test
    fun `English roasts use the same counts`() {
        fun placeholders(language: Language) =
            loader.load(RoastCategory.TEST, language).map { roast -> Regex("""\{\w+}""").findAll(roast.text).map { it.value }.toSet() }

        assertEquals(placeholders(Language.KOREAN), placeholders(Language.ENGLISH))
    }

    @Test
    fun `texts follow the language`() {
        val korean = Texts.of(Language.KOREAN)
        val english = Texts.of(Language.ENGLISH)

        assertEquals("빌드 실패 · 3연속", korean.inARow(korean.buildFailed, 3))
        assertEquals("Build failed · 3 in a row", english.inARow(english.buildFailed, 3))
        assertEquals("28번째 줄", korean.line(28))
        assertEquals("line 28", english.line(28))
        assertFalse(hangul.containsMatchIn(english.exitCode("1") + english.andMore("UserServiceTest", 1)))
    }

    private fun read(content: String): Language {
        val file = folder.newFile().toPath()
        file.writeText(content)
        return Language.read(file)
    }
}
