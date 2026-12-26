package com.ahin042.exitcoderoast.message

/** Counts of the tests that actually ran. Skipped tests are not included. */
data class TestResult(val passed: Int, val failed: Int) {
    val total: Int get() = passed + failed
}
