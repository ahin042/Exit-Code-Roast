package com.ahin042.exitcoderoast.message

import org.junit.Assert.assertEquals
import org.junit.Test

class RoastConditionTest {
    @Test
    fun `all tests failed`() {
        assertTags(passed = 0, failed = 2, "all")
        assertTags(passed = 0, failed = 5, "all")
    }

    @Test
    fun `exactly one of several tests failed`() {
        assertTags(passed = 1, failed = 1, "one", "passed")
        assertTags(passed = 11, failed = 1, "one", "passed")
    }

    @Test
    fun `several tests failed and some passed`() {
        assertTags(passed = 1, failed = 2, "partial", "passed")
        assertTags(passed = 9, failed = 3, "partial", "passed")
    }

    @Test
    fun `a single failed test meets no condition`() {
        assertTags(passed = 0, failed = 1)
    }

    @Test
    fun `no tests ran`() {
        assertTags(passed = 0, failed = 0)
    }

    @Test
    fun `every condition in the test file is known`() {
        val used = RoastLoader().load(RoastCategory.TEST).mapNotNull { it.condition }.toSet()

        assertEquals(RoastCondition.entries.map { it.tag }.toSet(), used)
    }

    private fun assertTags(passed: Int, failed: Int, vararg expected: String) {
        assertEquals(expected.toSet(), RoastCondition.tagsFor(TestResult(passed, failed)))
    }
}
