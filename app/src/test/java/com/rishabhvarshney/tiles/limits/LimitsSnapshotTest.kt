package com.rishabhvarshney.tiles.limits

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class LimitsSnapshotTest {

    private val snapshot = LimitsSnapshot(
        day = "2026-12-05",
        limits = mapOf("A" to 10),
        usedMs = mapOf("A" to 4 * MS_PER_MINUTE),
        extraMinutes = mapOf("A" to 10),
        extensions = emptyList(),
        extendMinutes = 10,
    )

    @Test
    fun allowance_is_the_limit_plus_today_extensions() {
        assertEquals(20 * MS_PER_MINUTE, snapshot.allowanceMs("A"))
    }

    @Test
    fun remaining_is_allowance_minus_used() {
        assertEquals(16 * MS_PER_MINUTE, snapshot.remainingMs("A"))
    }

    @Test
    fun unsaved_usage_counts_against_remaining() {
        assertEquals(15 * MS_PER_MINUTE, snapshot.remainingMs("A", unsavedMs = MS_PER_MINUTE))
    }

    @Test
    fun limit_key_is_the_package_of_a_flattened_component_name() {
        assertEquals("com.android.settings", limitKey("com.android.settings/.Settings"))
        assertEquals("com.example", limitKey("com.example"))
    }

    @Test
    fun an_app_without_a_limit_has_no_allowance() {
        assertNull(snapshot.allowanceMs("B"))
        assertNull(snapshot.remainingMs("B"))
    }

    @Test
    fun an_essential_app_has_no_limit_even_if_one_was_saved() {
        val filtered = snapshot.copy(limits = mapOf("A" to 10, "Settings" to 5))
            .withoutEssentials(setOf("Settings", "Phone"))
        assertEquals(mapOf("A" to 10), filtered.limits)
        assertNull(filtered.remainingMs("Settings"))
        assertEquals(16 * MS_PER_MINUTE, filtered.remainingMs("A"))
    }

    @Test
    fun no_essential_limits_leaves_the_snapshot_unchanged() {
        assertSame(snapshot, snapshot.withoutEssentials(setOf("Settings")))
    }
}
