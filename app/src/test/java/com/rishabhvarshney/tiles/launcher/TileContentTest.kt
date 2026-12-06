package com.rishabhvarshney.tiles.launcher

import com.rishabhvarshney.tiles.data.Tile
import com.rishabhvarshney.tiles.data.TileKind
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TileContentTest {

    private fun info(kind: TileKind) = Tile.info(kind, 0)

    @Test
    fun phone_tile_waits_for_permission_then_hides_when_no_calls_were_missed() {
        assertTrue(LiveInfo().hasContent(info(TileKind.PHONE)))
        val none = LiveInfo(phone = PhoneInfo(true, MissedCallSummary(0, null)))
        assertFalse(none.hasContent(info(TileKind.PHONE)))
        val some = LiveInfo(phone = PhoneInfo(true, MissedCallSummary(2, "Sam")))
        assertTrue(some.hasContent(info(TileKind.PHONE)))
    }

    @Test
    fun phone_tile_is_hidden_while_the_first_read_is_pending() {
        assertFalse(LiveInfo(phone = PhoneInfo(true, null)).hasContent(info(TileKind.PHONE)))
    }

    @Test
    fun messages_tile_hides_when_nothing_is_unread() {
        assertTrue(LiveInfo().hasContent(info(TileKind.MESSAGES)))
        assertFalse(LiveInfo(messages = MessagesInfo(true, 0)).hasContent(info(TileKind.MESSAGES)))
        assertTrue(LiveInfo(messages = MessagesInfo(true, 3)).hasContent(info(TileKind.MESSAGES)))
    }

    @Test
    fun calendar_tile_hides_when_there_is_no_next_event() {
        assertTrue(LiveInfo().hasContent(info(TileKind.CALENDAR)))
        assertFalse(LiveInfo(calendar = CalendarInfo(true, true, null)).hasContent(info(TileKind.CALENDAR)))
        val event = NextEvent("Dentist", 0L, false)
        assertTrue(LiveInfo(calendar = CalendarInfo(true, true, event)).hasContent(info(TileKind.CALENDAR)))
    }

    @Test
    fun alarm_tile_shows_only_when_an_alarm_is_set() {
        assertFalse(LiveInfo().hasContent(info(TileKind.ALARM)))
        assertTrue(LiveInfo(nextAlarmMillis = 1L).hasContent(info(TileKind.ALARM)))
    }

    @Test
    fun unread_tile_shows_for_its_own_app_only() {
        val tile = Tile.unread("com.google.android.gm", 0)
        assertTrue(LiveInfo().hasContent(tile))
        val other = LiveInfo(notifications = NotificationInfo(true, mapOf("com.other" to 4)))
        assertFalse(other.hasContent(tile))
        val gmail = LiveInfo(notifications = NotificationInfo(true, mapOf("com.google.android.gm" to 2)))
        assertTrue(gmail.hasContent(tile))
    }

    @Test
    fun always_on_tiles_are_never_hidden() {
        listOf(TileKind.TIME, TileKind.DATE, TileKind.BATTERY, TileKind.SCREEN_TIME).forEach {
            assertTrue(LiveInfo().hasContent(info(it)))
        }
        assertTrue(LiveInfo().hasContent(Tile.app("com.example/.Main", 0)))
    }
}
