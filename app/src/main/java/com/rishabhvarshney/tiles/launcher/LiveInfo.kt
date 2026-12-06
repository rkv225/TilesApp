package com.rishabhvarshney.tiles.launcher

import com.rishabhvarshney.tiles.data.Tile
import com.rishabhvarshney.tiles.data.TileKind

/** Everything the info tiles show that changes while the launcher is open. */
/**
 * Unread texts, counted from the messaging app's notifications (the same way as unread tiles), so
 * the count matches what the app shows. [permissionGranted] is notification access. Nothing is read
 * from the SMS store, so Tiles needs no SMS permission.
 */
data class MessagesInfo(
    val permissionGranted: Boolean = false,
    val unread: Int = 0,
)

data class LiveInfo(
    val phone: PhoneInfo = PhoneInfo(),
    val messages: MessagesInfo = MessagesInfo(),
    val calendar: CalendarInfo = CalendarInfo(),
    val battery: BatteryInfo? = null,
    val screenTime: ScreenTimeInfo = ScreenTimeInfo(),
    val notifications: NotificationInfo = NotificationInfo(),
    /** When the next alarm rings, in millis, or null if none is set. */
    val nextAlarmMillis: Long? = null,
    /** Whether the accessibility service is on. The Screen lock tile needs it. */
    val lockEnabled: Boolean = false,
)

/**
 * Whether [tile] has news to show right now. A news tile (Phone, Messages, Calendar, Alarm, unread
 * count) is always on the board with its app's icon and a title. Only when this is true does it add
 * the detail: missed calls, unread texts, the next event, the next alarm, an unread count. With
 * nothing to report it shows no "None" or "No events", just the icon and title. A tile still
 * waiting for its permission counts as having news, so it can show "Tap to allow".
 */
fun LiveInfo.hasContent(tile: Tile): Boolean = when (tile.kind) {
    TileKind.PHONE -> !phone.permissionGranted || (phone.missed?.count ?: 0) > 0
    TileKind.MESSAGES -> !messages.permissionGranted || messages.unread > 0
    TileKind.CALENDAR -> !calendar.permissionGranted || calendar.next != null
    TileKind.ALARM -> nextAlarmMillis != null
    TileKind.UNREAD -> !notifications.permissionGranted ||
        (tile.componentName?.let { notifications.counts[it] } ?: 0) > 0
    else -> true
}

/**
 * Unread counts per app package, from notifications. [permissionGranted] means notification
 * access is on for Tiles. An app missing from [counts] has no unread items.
 */
data class NotificationInfo(
    val permissionGranted: Boolean = false,
    val counts: Map<String, Int> = emptyMap(),
)

/** Total time on the phone today, across all apps. [totalMs] is null until it has been read. */
data class ScreenTimeInfo(
    val permissionGranted: Boolean = false,
    val totalMs: Long? = null,
)
