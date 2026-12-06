package com.rishabhvarshney.tiles.limits

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ForegroundTrackerTest {

    private fun resumed(t: Long, pkg: String) = UsageEvent(t, pkg, UsageEventType.RESUMED)
    private fun paused(t: Long, pkg: String) = UsageEvent(t, pkg, UsageEventType.PAUSED)
    private fun screenOff(t: Long) = UsageEvent(t, "", UsageEventType.SCREEN_OFF)
    private fun screenOn(t: Long) = UsageEvent(t, "", UsageEventType.SCREEN_ON)

    private fun tracker(): ForegroundTracker = ForegroundTracker().apply { prime(emptyList(), 0L) }

    @Test
    fun credits_the_app_in_front_while_the_screen_is_on() {
        val t = tracker()
        t.apply(listOf(resumed(0, "A")))
        assertEquals(5_000L, t.tick(5_000)["A"])
    }

    @Test
    fun pausing_stops_crediting() {
        val t = tracker()
        val credited = t.apply(listOf(resumed(0, "A"), paused(3_000, "A")))
        assertEquals(3_000L, credited["A"])
        assertNull(t.tick(10_000)["A"])
        assertNull(t.foreground)
    }

    @Test
    fun screen_off_stops_crediting_until_it_comes_back() {
        val t = tracker()
        t.apply(listOf(resumed(0, "A"), screenOff(2_000)))
        assertNull(t.tick(6_000)["A"])
        t.apply(listOf(screenOn(6_000)))
        assertEquals(2_000L, t.tick(8_000)["A"])
    }

    @Test
    fun switching_apps_credits_each_one_for_its_own_time() {
        val t = tracker()
        val credited = t.apply(listOf(resumed(0, "A"), resumed(4_000, "B")))
        assertEquals(4_000L, credited["A"])
        assertEquals(5_000L, t.tick(9_000)["B"])
    }

    @Test
    fun a_pause_from_the_other_app_does_not_clear_the_app_in_front() {
        val t = tracker()
        t.apply(listOf(resumed(0, "A"), resumed(1_000, "B"), paused(2_000, "A")))
        assertEquals("B", t.foreground)
    }

    @Test
    fun late_events_are_applied_in_time_order() {
        val t = tracker()
        // Delivered out of order: A was in front first, then B.
        val credited = t.apply(listOf(resumed(4_000, "B"), resumed(0, "A")))
        assertEquals(4_000L, credited["A"])
        assertEquals("B", t.foreground)
    }

    @Test
    fun priming_sets_the_app_in_front_without_crediting_history() {
        val t = ForegroundTracker()
        t.prime(listOf(resumed(-3_600_000, "A")), nowMs = 0L)
        assertEquals("A", t.foreground)
        assertEquals(5_000L, t.tick(5_000)["A"])
    }
}
