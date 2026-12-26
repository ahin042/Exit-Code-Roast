package com.ahin042.exitcoderoast.notify

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

class CooldownTest {
    private val time = TestTimeSource()
    private val cooldown = Cooldown(10.seconds, time)

    @Test
    fun `the first event passes`() {
        assertTrue(cooldown.tryAcquire())
    }

    @Test
    fun `blocks events until the interval has passed`() {
        cooldown.tryAcquire()

        assertFalse(cooldown.tryAcquire())
        time += 9_999.milliseconds
        assertFalse(cooldown.tryAcquire())
        time += 1.milliseconds
        assertTrue(cooldown.tryAcquire())
        assertFalse(cooldown.tryAcquire())
    }

    @Test
    fun `blocked events do not extend the interval`() {
        cooldown.tryAcquire()
        time += 6.seconds
        assertFalse(cooldown.tryAcquire())
        time += 4.seconds

        assertTrue(cooldown.tryAcquire())
    }
}
