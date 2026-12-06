package com.rishabhvarshney.tiles.ui.tiles

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class AlarmLabelTest {
    private val zone = ZoneId.of("UTC")
    private fun ms(day: Int, hour: Int, minute: Int = 0) =
        ZonedDateTime.of(2026, 12, day, hour, minute, 0, 0, zone).toInstant().toEpochMilli()

    @Test
    fun alarm_later_today_says_today() {
        assertEquals("18:30, Today", alarmLabel(ms(5, 18, 30), ms(5, 8), zone, is24Hour = true))
    }

    @Test
    fun alarm_the_next_morning_says_tomorrow() {
        // "AM" or "am" depends on the language of the phone, so the case is ignored.
        assertEquals("7:00 am, tomorrow", alarmLabel(ms(6, 7), ms(5, 23), zone, is24Hour = false).lowercase())
    }

    @Test
    fun alarm_further_out_shows_the_date() {
        assertEquals("07:00, Mon 7 Dec", alarmLabel(ms(7, 7), ms(5, 8), zone, is24Hour = true))
    }
}
