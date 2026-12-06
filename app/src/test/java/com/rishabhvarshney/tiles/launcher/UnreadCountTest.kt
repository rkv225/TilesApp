package com.rishabhvarshney.tiles.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class UnreadCountTest {

    private val groupSummary = 0x200 // Notification.FLAG_GROUP_SUMMARY
    private fun entry(pkg: String?, flags: Int = 0, ongoing: Boolean = false) = UnreadEntry(pkg, flags, ongoing)

    @Test
    fun each_notification_counts_once_per_app() {
        val counts = countUnread(listOf(entry("gmail"), entry("gmail"), entry("outlook")))
        assertEquals(mapOf("gmail" to 2, "outlook" to 1), counts)
    }

    @Test
    fun group_summaries_are_not_counted() {
        val counts = countUnread(listOf(entry("gmail", flags = groupSummary), entry("gmail")))
        assertEquals(mapOf("gmail" to 1), counts)
    }

    @Test
    fun an_app_with_only_a_summary_counts_once() {
        val counts = countUnread(listOf(entry("mail", flags = groupSummary)))
        assertEquals(mapOf("mail" to 1), counts)
    }

    @Test
    fun an_app_listed_twice_is_counted_once() {
        // The default SMS app is also a handler of the messaging intent, so it appears twice.
        assertEquals(1, unreadFor(listOf("sms", "sms", "other"), mapOf("sms" to 1)))
        assertEquals(3, unreadFor(listOf("sms", "other"), mapOf("sms" to 1, "other" to 2)))
    }

    @Test
    fun ongoing_notifications_are_not_counted() {
        assertEquals(emptyMap<String, Int>(), countUnread(listOf(entry("music", ongoing = true))))
    }

    @Test
    fun notifications_without_a_package_are_skipped() {
        assertEquals(emptyMap<String, Int>(), countUnread(listOf(entry(null))))
    }

    @Test
    fun no_notifications_means_no_counts() {
        assertEquals(emptyMap<String, Int>(), countUnread(emptyList()))
    }
}
