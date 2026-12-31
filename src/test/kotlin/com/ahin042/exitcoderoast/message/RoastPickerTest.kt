package com.ahin042.exitcoderoast.message

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime
import kotlin.random.Random

class RoastPickerTest {
    private val loader = RoastLoader()
    private val random = Random(42)
    private val noon = LocalTime.NOON
    private val night = LocalTime.of(3, 0)

    @Test
    fun `mixes roasts for the situation with common ones`() {
        assertEquals(texts(RoastCategory.RUN) + texts(RoastCategory.COMMON), allPicks(Failure.Run))
        assertEquals(texts(RoastCategory.BUILD) + texts(RoastCategory.COMMON), allPicks(Failure.Build))
    }

    @Test
    fun `uses only test roasts whose condition is met`() {
        val untagged = setOf("예상한 결과가 아닙니다. 저는 예상했습니다만.", "테스트는 정상입니다. 비정상은 코드 쪽입니다.")
        val passed = "통과한 테스트도 운이었을 겁니다."

        fun testPicks(result: TestResult?) = allPicks(Failure.Test(result)) - texts(RoastCategory.COMMON)

        assertEquals(
            untagged + passed + "12개 중 3개 실패. 나머지 9개는 아직 눈치를 못 챘습니다.",
            testPicks(TestResult(passed = 9, failed = 3)),
        )
        assertEquals(
            untagged + passed + "딱 하나 실패했습니다. 하필 제일 중요한 거네요.",
            testPicks(TestResult(passed = 4, failed = 1)),
        )
        assertEquals(
            untagged + "전부 실패했습니다. 일관성 하나는 훌륭하네요.",
            testPicks(TestResult(passed = 0, failed = 2)),
        )
        assertEquals(untagged, testPicks(TestResult(passed = 0, failed = 1)))
        assertEquals(untagged, testPicks(null))
    }

    @Test
    fun `matches console roasts to the status`() {
        fun consolePicks(status: Int?) = allPicks(Failure.Console(status)) - texts(RoastCategory.COMMON)

        assertEquals(setOf("500 에러입니다. 서버 탓 같지만 당신 탓입니다."), consolePicks(500))
        assertEquals(setOf("잘못된 요청입니다. 특히 이 코드를 짠 당신의 선택이요."), consolePicks(400))
    }

    @Test
    fun `other console errors use only common roasts, even at night`() {
        for (status in listOf(null, 404, 503)) {
            assertEquals(texts(RoastCategory.COMMON), allPicks(Failure.Console(status), time = night))
        }
    }

    @Test
    fun `the third, fifth and tenth failure in a row use streak roasts`() {
        val expected = mapOf(
            3 to "코드를 안 고치고 다시 누르면 결과가 바뀌나요?",
            5 to "개발자의 멘탈을 찾을 수 없습니다.",
            10 to "키보드에서 손을 떼고 천천히 물러나세요.",
        )
        for ((streak, text) in expected) {
            assertEquals(setOf(text), allPicks(Failure.Build, streak, night, picksPerPicker = 1))
        }
    }

    @Test
    fun `other streak lengths do not use streak roasts`() {
        for (streak in listOf(1, 2, 4, 6, 9, 11, 30)) {
            assertEquals(emptySet<String>(), allPicks(Failure.Build, streak) intersect texts(RoastCategory.STREAK))
        }
    }

    @Test
    fun `console errors ignore the streak`() {
        assertEquals(emptySet<String>(), allPicks(Failure.Console(500), streak = 3) intersect texts(RoastCategory.STREAK))
    }

    @Test
    fun `a third of the picks at night use night roasts`() {
        val picks = 30_000
        val nightPicks = (1..picks).count { picker(night).pickFailure(Failure.Run, 1) in texts(RoastCategory.NIGHT) }

        assertEquals(1.0 / 3, nightPicks.toDouble() / picks, 0.02)
    }

    @Test
    fun `night lasts from midnight until just before six`() {
        fun usesNight(time: LocalTime) = allPicks(Failure.Run, time = time).containsAll(texts(RoastCategory.NIGHT))

        assertTrue(usesNight(LocalTime.MIDNIGHT))
        assertTrue(usesNight(LocalTime.of(5, 59, 59)))
        assertTrue(!usesNight(LocalTime.of(6, 0)))
        assertTrue(!usesNight(LocalTime.of(23, 59, 59)))
    }

    @Test
    fun `never repeats the previous roast`() {
        val picker = picker(night)
        val failures = listOf(Failure.Run, Failure.Build, Failure.Test(TestResult(3, 2)), Failure.Console(500), Failure.Console(null))
        var previous = ""
        repeat(5_000) {
            val text = if (random.nextInt(4) == 0) picker.pickSuccess() else picker.pickFailure(failures.random(random), 1)
            assertNotEquals(previous, text)
            previous = text
        }
    }

    @Test
    fun `counts do not hide a repeated roast`() {
        val template = Roast("{failed}개 실패", "partial")
        val other = Roast("다른 멘트")
        val picker = RoastPicker({ if (it == RoastCategory.TEST) listOf(template, other) else emptyList() }, random) { noon }

        val picks = (2..50).map { picker.pickFailure(Failure.Test(TestResult(passed = 1, failed = it)), 1) }

        assertTrue(picks.zipWithNext().all { (a, b) -> (a == other.text) != (b == other.text) })
    }

    @Test
    fun `repeats a roast when there is no other`() {
        val picker = RoastPicker({ if (it == RoastCategory.RUN) listOf(Roast("하나뿐")) else emptyList() }, random) { noon }

        repeat(2) { assertEquals("하나뿐", picker.pickFailure(Failure.Run, 1)) }
    }

    @Test
    fun `success uses success roasts`() {
        val picker = picker(night)

        assertEquals(texts(RoastCategory.SUCCESS), List(50) { picker.pickSuccess() }.toSet())
    }

    private fun load(category: RoastCategory) = loader.load(category, Language.KOREAN)

    private fun picker(time: LocalTime) = RoastPicker(::load, random) { time }

    private fun texts(category: RoastCategory) = load(category).map { it.text }.toSet()

    private fun allPicks(
        failure: Failure,
        streak: Int = 1,
        time: LocalTime = noon,
        picksPerPicker: Int = 10,
    ): Set<String> = buildSet {
        repeat(100) {
            val picker = picker(time)
            repeat(picksPerPicker) { add(picker.pickFailure(failure, streak)) }
        }
    }
}
