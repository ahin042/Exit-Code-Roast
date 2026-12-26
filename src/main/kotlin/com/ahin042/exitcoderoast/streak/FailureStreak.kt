package com.ahin042.exitcoderoast.streak

import java.util.concurrent.atomic.AtomicInteger

/** Counts failures in a row. Safe to use from any thread. */
class FailureStreak {
    private val failures = AtomicInteger()

    val count: Int get() = failures.get()

    /** Returns the number of failures in a row, including this one. */
    fun recordFailure(): Int = failures.incrementAndGet()

    /** Resets the streak and returns true when it was long enough to celebrate its end. */
    fun recordSuccess(): Boolean = failures.getAndSet(0) >= MIN_FAILURES_TO_CELEBRATE

    private companion object {
        const val MIN_FAILURES_TO_CELEBRATE = 2
    }
}
