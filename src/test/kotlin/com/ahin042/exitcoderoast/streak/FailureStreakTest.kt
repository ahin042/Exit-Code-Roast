package com.ahin042.exitcoderoast.streak

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FailureStreakTest {
    private val streak = FailureStreak()

    @Test
    fun `counts failures in a row`() {
        assertEquals(0, streak.count)
        assertEquals(listOf(1, 2, 3), List(3) { streak.recordFailure() })
        assertEquals(3, streak.count)
    }

    @Test
    fun `success without failures is not celebrated`() {
        assertFalse(streak.recordSuccess())
    }

    @Test
    fun `success after one failure is not celebrated but resets the streak`() {
        streak.recordFailure()

        assertFalse(streak.recordSuccess())
        assertEquals(1, streak.recordFailure())
    }

    @Test
    fun `success after two failures is celebrated once`() {
        repeat(2) { streak.recordFailure() }

        assertTrue(streak.recordSuccess())
        assertEquals(0, streak.count)
        assertFalse(streak.recordSuccess())
    }
}
