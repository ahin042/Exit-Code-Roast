package com.ahin042.exitcoderoast.notify

import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/** Lets one event through per [interval]. Safe to use from any thread. */
class Cooldown(
    private val interval: Duration,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) {
    private var lastAcquired: TimeMark? = null

    /** Returns true and starts a new interval, or returns false while the current one is running. */
    @Synchronized
    fun tryAcquire(): Boolean {
        if (lastAcquired?.let { it.elapsedNow() < interval } == true) return false
        lastAcquired = timeSource.markNow()
        return true
    }
}
