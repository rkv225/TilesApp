package com.rishabhvarshney.tiles.launcher

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Gmail's package name. Used to suggest the Gmail tile and to migrate old Gmail tiles. */
const val GMAIL_PACKAGE = "com.google.android.gm"

/**
 * The unread counts, shared with the launcher. The listener service runs in this app's
 * process, so a plain in-memory flow is enough.
 */
object NotificationState {
    private val _info = MutableStateFlow(NotificationInfo())
    val info: StateFlow<NotificationInfo> = _info.asStateFlow()

    internal fun publish(value: NotificationInfo) {
        _info.value = value
    }
}

/** The fields of one notification that the count needs. */
data class UnreadEntry(val packageName: String?, val flags: Int, val ongoing: Boolean)

/**
 * Unread items per app. An item is one notification that is not a group summary and not
 * ongoing. Most apps post one notification per message or conversation, so this is roughly
 * the number of unread items. An app that posts only a group summary and nothing under it
 * counts as 1, so it is not lost. It is not exact: apps that post no notifications, or that
 * silence them, count as zero, and a notification the user swiped away no longer counts.
 */
internal fun countUnread(entries: List<UnreadEntry>): Map<String, Int> {
    val shown = entries.filter { !it.ongoing && it.packageName != null }
    val (summaries, items) = shown.partition { (it.flags and Notification.FLAG_GROUP_SUMMARY) != 0 }
    val counts = items.groupingBy { it.packageName!! }.eachCount().toMutableMap()
    summaries.forEach { counts.putIfAbsent(it.packageName!!, 1) }
    return counts
}

/**
 * Unread count for a group of apps, such as every messaging app. Each app counts once, even if
 * it is listed twice (the default SMS app is also a handler of the messaging intent).
 */
internal fun unreadFor(packages: Collection<String>, counts: Map<String, Int>): Int =
    packages.toSet().sumOf { counts[it] ?: 0 }

/**
 * Counts unread notifications for every app. The user turns this on under notification access
 * in system settings, and only the system can bind it (see the manifest). Nothing is stored
 * or sent.
 */
class UnreadListenerService : NotificationListenerService() {

    override fun onListenerConnected() = publish()

    override fun onNotificationPosted(sbn: StatusBarNotification?) = publish()

    override fun onNotificationRemoved(sbn: StatusBarNotification?) = publish()

    override fun onListenerDisconnected() = NotificationState.publish(NotificationInfo())

    private fun publish() {
        val active = try {
            activeNotifications.orEmpty()
        } catch (e: SecurityException) {
            // Access was revoked while connected. The tiles go back to "Tap to allow".
            NotificationState.publish(NotificationInfo())
            return
        }
        val entries = active.map { UnreadEntry(it.packageName, it.notification.flags, it.isOngoing) }
        NotificationState.publish(NotificationInfo(permissionGranted = true, counts = countUnread(entries)))
    }

    companion object {
        /**
         * Android normally binds the service by itself once access is on. Some phones drop the
         * binding after an update or when the app is stopped, and the tiles then say "Tap to
         * allow" even though access is on. Asking for a rebind fixes that.
         */
        fun rebindIfNeeded(context: Context) {
            val enabled = NotificationManagerCompat.getEnabledListenerPackages(context)
                .contains(context.packageName)
            if (enabled && !NotificationState.info.value.permissionGranted) {
                requestRebind(ComponentName(context, UnreadListenerService::class.java))
            }
        }
    }
}
