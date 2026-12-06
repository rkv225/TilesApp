package com.rishabhvarshney.tiles.ui.tiles

import android.app.AlarmManager
import android.content.Context
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rishabhvarshney.tiles.data.TileKind
import com.rishabhvarshney.tiles.launcher.BatteryInfo
import com.rishabhvarshney.tiles.launcher.CalendarInfo
import com.rishabhvarshney.tiles.launcher.LiveInfo
import com.rishabhvarshney.tiles.launcher.MessagesInfo
import com.rishabhvarshney.tiles.launcher.NextEvent
import com.rishabhvarshney.tiles.launcher.PhoneInfo
import com.rishabhvarshney.tiles.launcher.ScreenTimeInfo
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Current time in millis. Updates once a minute, at the minute boundary.
 * Nothing animates: the tile simply shows the new value.
 */
@Composable
fun rememberMinuteClock(): Long {
    val now by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(MINUTE_MS - (System.currentTimeMillis() % MINUTE_MS))
        }
    }
    return now
}

/**
 * Content of an info tile.
 * [wide] is false for a 1x1 tile, which gets shorter text so nothing wraps mid-word.
 * [live] holds the values for the tiles that change while the launcher is open.
 */
@Composable
fun InfoTileContent(
    kind: TileKind,
    now: Long,
    wide: Boolean,
    live: LiveInfo = LiveInfo(),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val zone = ZoneId.systemDefault()
    val zoned = remember(now) { Instant.ofEpochMilli(now).atZone(zone) }

    when (kind) {
        TileKind.TIME -> Column(modifier = modifier.fillMaxSize()) {
            Text(
                text = formatTime(zoned, is24Hour),
                fontSize = 34.sp,
                fontWeight = FontWeight.Light,
                color = Color.White,
                maxLines = 1,
            )
            // The next alarm shows under the time, and only when one is set.
            live.nextAlarmMillis?.let { alarm ->
                Text(
                    text = "Alarm " + alarmLabel(alarm, now, zone, is24Hour),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        TileKind.DATE -> Column(modifier = modifier.fillMaxSize()) {
            Text(
                text = zoned.format(DateTimeFormatter.ofPattern(if (wide) "EEEE" else "EEE")),
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                maxLines = 1,
            )
            Text(
                text = zoned.format(DateTimeFormatter.ofPattern(if (wide) "d MMMM" else "d MMM")),
                fontSize = 14.sp,
                fontWeight = FontWeight.Light,
                color = Color.White,
                maxLines = 1,
            )
        }

        TileKind.ALARM -> {
            val alarm = remember(now) { nextAlarmMillis(context) }
            Column(modifier = modifier.fillMaxSize()) {
                Text(
                    text = "Next alarm",
                    fontSize = 12.sp,
                    maxLines = 1,
                    fontWeight = FontWeight.Light,
                    color = Color.White,
                )
                if (alarm == null) {
                    Text(
                        text = "None",
                        fontSize = 18.sp,
                        maxLines = 1,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                    )
                } else {
                    val alarmTime = Instant.ofEpochMilli(alarm).atZone(zone)
                    Text(
                        text = formatTime(alarmTime, is24Hour),
                        fontSize = 18.sp,
                        maxLines = 1,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                    )
                    Text(
                        text = dayLabel(alarmTime.toLocalDate(), zoned.toLocalDate()),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Light,
                        color = Color.White,
                    )
                }
            }
        }

        TileKind.PHONE -> PhoneTileContent(live.phone, wide, modifier)

        TileKind.MESSAGES -> MessagesTileContent(live.messages, wide, modifier)

        TileKind.CALENDAR -> CalendarTileContent(live.calendar, now, wide, is24Hour, zone, modifier)

        TileKind.BATTERY -> BatteryTileContent(live.battery, wide, modifier)

        TileKind.SCREEN_TIME -> ScreenTimeTileContent(live.screenTime, wide, modifier)

        TileKind.APP, TileKind.PERSON, TileKind.TIME_LEFT, TileKind.UNREAD, TileKind.LOCK -> Unit // Drawn by TileBoard, not here.
    }
}

/** Total time on the phone today, all apps together. Needs usage access. */
@Composable
private fun ScreenTimeTileContent(info: ScreenTimeInfo, wide: Boolean, modifier: Modifier) {
    val total = info.totalMs
    Column(modifier = modifier.fillMaxSize()) {
        CountLabel(if (wide) "Screen time today" else "Screen time")
        when {
            !info.permissionGranted -> TapToAllow()
            total == null -> Unit
            else -> Text(
                text = formatDuration(total),
                fontSize = if (wide) 26.sp else 16.sp,
                fontWeight = FontWeight.Light,
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

/**
 * Unread items for one app, from its notifications, such as Gmail or Outlook. The count is per
 * app, like the Messages tile. Needs notification access.
 */
@Composable
fun UnreadTileContent(appName: String, count: Int, permissionGranted: Boolean, wide: Boolean) {
    Column(modifier = Modifier.fillMaxSize()) {
        // The app name is the title, bold like the name on an app tile. "unread" goes beside the count.
        Text(
            text = appName,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        when {
            !permissionGranted -> TapToAllow()
            count == 0 -> Text(
                text = if (wide) "No unread" else "None",
                fontSize = 18.sp,
                fontWeight = FontWeight.Light,
                color = Color.White,
                maxLines = 1,
            )
            else -> CountRow(count, detail = "unread".takeIf { wide })
        }
    }
}

/** "37 min" under an hour, then "2h 14m". */
private fun formatDuration(ms: Long): String {
    val minutes = ms / MINUTE_MS
    return if (minutes < 60) "$minutes min" else "${minutes / 60}h ${minutes % 60}m"
}

/** Missed calls: a count, and on a wide tile the latest caller beside it. */
@Composable
private fun PhoneTileContent(phone: PhoneInfo, wide: Boolean, modifier: Modifier) {
    val missed = phone.missed
    Column(modifier = modifier.fillMaxSize()) {
        CountLabel(if (wide) "Missed calls" else "Missed")
        when {
            !phone.permissionGranted -> TapToAllow()
            missed == null -> Unit
            missed.count == 0 -> NoneText()
            else -> CountRow(missed.count, detail = missed.lastCaller.takeIf { wide })
        }
    }
}

/** Unread texts from the messaging app's notifications: a count. Never the message text. */
@Composable
private fun MessagesTileContent(info: MessagesInfo, wide: Boolean, modifier: Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        CountLabel(if (wide) "Unread messages" else "Messages")
        when {
            !info.permissionGranted -> TapToAllow()
            info.unread == 0 -> Unit
            else -> CountRow(info.unread, detail = "unread".takeIf { wide })
        }
    }
}

/** Charge percentage. A wide tile also says whether the phone is charging. */
@Composable
private fun BatteryTileContent(battery: BatteryInfo?, wide: Boolean, modifier: Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        CountLabel("Battery")
        if (battery != null) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "${battery.percent}%",
                    fontSize = if (wide) 36.sp else 20.sp,
                    fontWeight = FontWeight.Light,
                    color = Color.White,
                    maxLines = 1,
                )
                if (wide) {
                    Text(
                        text = if (battery.charging) "Charging" else "On battery",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Light,
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.weight(1f).padding(start = 8.dp, bottom = 6.dp),
                    )
                }
            }
        }
    }
}

/**
 * The next event: its title, then when it starts. Asks for calendar access first.
 * Small tiles drop the day and show the title only.
 */
@Composable
private fun CalendarTileContent(
    info: CalendarInfo,
    now: Long,
    wide: Boolean,
    is24Hour: Boolean,
    zone: ZoneId,
    modifier: Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        CountLabel(if (wide) "Next event" else "Next")
        when {
            !info.permissionGranted -> TapToAllow()
            !info.checked -> Unit
            info.next == null -> Text(
                text = "No events",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                maxLines = 1,
            )
            else -> info.next.let { next ->
                Text(
                    text = next.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = eventWhen(next, now, zone, is24Hour),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Light,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** When an event starts, in words: "Today 5:30 PM", "Tomorrow 9:00 AM", or "All day · Today". */
private fun eventWhen(event: NextEvent, now: Long, zone: ZoneId, is24Hour: Boolean): String {
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    return if (event.allDay) {
        // All-day events are stored as UTC midnight, so read the date in UTC.
        val day = Instant.ofEpochMilli(event.startMillis).atZone(ZoneOffset.UTC).toLocalDate()
        "All day · ${dayLabel(day, today)}"
    } else {
        val start = Instant.ofEpochMilli(event.startMillis).atZone(zone)
        "${dayLabel(start.toLocalDate(), today)} ${formatTime(start, is24Hour)}"
    }
}

/** A person tile: the contact's name, large on a wide tile and smaller on a square one. */
@Composable
fun PersonTileContent(name: String, wide: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Bottom,
    ) {
        Text(
            text = name,
            fontSize = if (wide) 18.sp else 14.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Time left today for one app: its name, then the minutes left.
 * [remainingMs] is null for an app with no limit.
 */
@Composable
fun TimeLeftContent(appName: String, remainingMs: Long?, wide: Boolean) {
    Column(modifier = Modifier.fillMaxSize()) {
        CountLabel(if (wide) "Time left" else appName)
        if (wide) {
            Text(
                text = appName,
                fontSize = 13.sp,
                fontWeight = FontWeight.Light,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val value = when {
            remainingMs == null -> "No limit"
            remainingMs <= 0L -> "Used up"
            else -> "${(remainingMs + MINUTE_MS - 1) / MINUTE_MS} min"
        }
        Text(
            text = value,
            fontSize = if (wide) 26.sp else 16.sp,
            fontWeight = FontWeight.Light,
            color = Color.White,
            maxLines = 1,
        )
    }
}

@Composable
private fun CountLabel(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        maxLines = 1,
        fontWeight = FontWeight.Light,
        color = Color.White,
    )
}

/** Shown until the user allows the tile's permission. */
@Composable
private fun TapToAllow() {
    Text(
        text = "Tap to allow",
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        color = Color.White,
        maxLines = 2,
    )
}

@Composable
private fun NoneText() {
    Text(
        text = "None",
        fontSize = 18.sp,
        fontWeight = FontWeight.Medium,
        color = Color.White,
        maxLines = 1,
    )
}

/** A big count with an optional detail beside it, bottom-aligned. */
@Composable
private fun CountRow(count: Int, detail: String?) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            text = count.toString(),
            fontSize = 36.sp,
            fontWeight = FontWeight.Light,
            color = Color.White,
            maxLines = 1,
        )
        if (detail != null) {
            Text(
                text = detail,
                fontSize = 13.sp,
                fontWeight = FontWeight.Light,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 8.dp, bottom = 6.dp),
            )
        }
    }
}

/** Trigger time of the next alarm set on the phone, or null if none. */
private fun nextAlarmMillis(context: Context): Long? =
    context.getSystemService(AlarmManager::class.java)?.nextAlarmClock?.triggerTime

/** "7:30 AM, Tomorrow": when the next alarm rings, relative to [nowMillis]. */
internal fun alarmLabel(alarmMillis: Long, nowMillis: Long, zone: ZoneId, is24Hour: Boolean): String {
    val alarm = Instant.ofEpochMilli(alarmMillis).atZone(zone)
    val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    return formatTime(alarm, is24Hour) + ", " + dayLabel(alarm.toLocalDate(), today)
}

private fun formatTime(time: ZonedDateTime, is24Hour: Boolean): String =
    time.format(DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a"))

private fun dayLabel(day: LocalDate, today: LocalDate): String = when (day) {
    today -> "Today"
    today.plusDays(1) -> "Tomorrow"
    else -> day.format(DateTimeFormatter.ofPattern("EEE d MMM"))
}

private const val MINUTE_MS = 60_000L
