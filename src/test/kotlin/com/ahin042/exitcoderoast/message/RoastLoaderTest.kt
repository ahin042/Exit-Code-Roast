package com.ahin042.exitcoderoast.message

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class RoastLoaderTest {
    private val loader = RoastLoader()

    @Test
    fun `every category has roasts`() {
        val counts = RoastCategory.entries.associateWith { loader.load(it).size }

        assertEquals(
            mapOf(
                RoastCategory.RUN to 3,
                RoastCategory.BUILD to 4,
                RoastCategory.TEST to 6,
                RoastCategory.CONSOLE to 2,
                RoastCategory.COMMON to 3,
                RoastCategory.STREAK to 3,
                RoastCategory.NIGHT to 1,
                RoastCategory.SUCCESS to 2,
            ),
            counts,
        )
    }

    @Test
    fun `reads Korean text as UTF-8`() {
        assertEquals(listOf(Roast("퇴근 시간을 찾을 수 없습니다.")), loader.load(RoastCategory.NIGHT, Language.KOREAN))
        assertTrue(Roast("복사·붙여넣기를 했는데도 틀리는 건 일종의 재능입니다.") in loader.load(RoastCategory.BUILD, Language.KOREAN))
    }

    @Test
    fun `reads conditions from the bundled files`() {
        fun conditions(category: RoastCategory) = loader.load(category).map { it.condition }

        assertEquals(listOf("partial", "all", "one", "passed", null, null), conditions(RoastCategory.TEST))
        assertEquals(listOf("500", "400"), conditions(RoastCategory.CONSOLE))
        assertEquals(listOf("3", "5", "10"), conditions(RoastCategory.STREAK))
    }

    @Test
    fun `only test, console and streak files use conditions`() {
        val tagged = RoastCategory.entries.filter { category -> loader.load(category).any { it.condition != null } }

        assertEquals(listOf(RoastCategory.TEST, RoastCategory.CONSOLE, RoastCategory.STREAK), tagged)
    }

    @Test
    fun `separates the condition from the text`() {
        assertEquals(
            listOf(Roast("{total}개 중 {failed}개 실패.", "partial"), Roast("조건 없음")),
            parse("[partial] {total}개 중 {failed}개 실패.", "조건 없음"),
        )
    }

    @Test
    fun `ignores blank lines and lines with only a condition`() {
        assertEquals(listOf(Roast("멘트")), parse("", "   ", "[500]", "  멘트  "))
    }

    @Test
    fun `ignores a byte order mark`() {
        assertEquals(listOf(Roast("멘트", "500")), parse("\uFEFF[500] 멘트"))
    }

    @Test
    fun `keeps brackets that are not a condition`() {
        assertEquals(listOf(Roast("[속보] 또 실패"), Roast("또 [500] 실패")), parse("[속보] 또 실패", "또 [500] 실패"))
    }

    @Test
    fun `reads each file once`() {
        assertSame(loader.load(RoastCategory.RUN), loader.load(RoastCategory.RUN))
    }

    private fun parse(vararg lines: String) = RoastLoader.parse(lines.asSequence())
}
