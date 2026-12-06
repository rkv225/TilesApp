package com.rishabhvarshney.tiles.limits

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId

class ScreenTimeTest {

    private val min = MS_PER_MINUTE

    @Test
    fun adds_up_time_across_apps_and_skips_screen_off() {
        val since = listOf(
            UsageEvent(0, "A", UsageEventType.RESUMED),
            UsageEvent(5 * min, "", UsageEventType.SCREEN_OFF),
            UsageEvent(6 * min, "", UsageEventType.SCREEN_ON),
            UsageEvent(8 * min, "A", UsageEventType.PAUSED),
        )
        // A is in front for 5 min, then again for 2 min after the screen comes back on.
        assertEquals(7 * min, foregroundMsSince(0, 20 * min, before = emptyList(), since = since))
    }

    @Test
    fun switching_apps_credits_each_app_until_the_next_one_opens() {
        val since = listOf(
            UsageEvent(0, "A", UsageEventType.RESUMED),
            UsageEvent(10 * min, "B", UsageEventType.RESUMED),
        )
        assertEquals(15 * min, foregroundMsSince(0, 15 * min, emptyList(), since))
    }

    @Test
    fun an_app_already_in_front_at_midnight_counts_from_midnight() {
        val before = listOf(UsageEvent(-60 * min, "A", UsageEventType.RESUMED))
        assertEquals(30 * min, foregroundMsSince(0, 30 * min, before, emptyList()))
    }

    @Test
    fun start_of_day_is_local_midnight() {
        // 2001-09-09 01:46:40 UTC is 1_000_000_000_123 ms. Midnight that day is 999_993_600_000 ms.
        assertEquals(999_993_600_000L, startOfDayMs(1_000_000_000_123L, ZoneId.of("UTC")))
    }
}
