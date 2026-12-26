package com.ahin042.exitcoderoast.message

/** Conditions that a line of test.txt can require. */
enum class RoastCondition(val tag: String, private val predicate: (TestResult) -> Boolean) {
    PARTIAL("partial", { it.failed >= 2 && it.passed >= 1 }),
    ALL("all", { it.total >= 2 && it.failed == it.total }),
    ONE("one", { it.total >= 2 && it.failed == 1 }),
    PASSED("passed", { it.passed >= 1 });

    fun matches(result: TestResult): Boolean = predicate(result)

    companion object {
        /** Tags of all conditions that [result] satisfies. */
        fun tagsFor(result: TestResult): Set<String> =
            entries.filter { it.matches(result) }.mapTo(mutableSetOf()) { it.tag }
    }
}
