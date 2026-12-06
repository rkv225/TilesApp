package com.rishabhvarshney.tiles.limits

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process

/**
 * Reads foreground and screen events from the system's usage log.
 *
 * Needs "usage access", which the user grants in system settings. Without it the system
 * returns no events rather than an error, so [hasAccess] must be checked first.
 */
class UsageReader(private val context: Context) {

    private val usageStats = context.getSystemService(UsageStatsManager::class.java)
    private val appOps = context.getSystemService(AppOpsManager::class.java)

    @Suppress("DEPRECATION")
    fun hasAccess(): Boolean {
        val mode = if (Build.VERSION.SDK_INT >= 34) {
            appOps.unsafeCheckOpRawNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /** Events between [fromMs] and [toMs], in the order the system reports them. */
    fun events(fromMs: Long, toMs: Long): List<UsageEvent> {
        val out = mutableListOf<UsageEvent>()
        val raw = usageStats.queryEvents(fromMs, toMs) ?: return out
        val event = UsageEvents.Event()
        while (raw.hasNextEvent()) {
            raw.getNextEvent(event)
            val type = when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> UsageEventType.RESUMED
                UsageEvents.Event.ACTIVITY_PAUSED -> UsageEventType.PAUSED
                UsageEvents.Event.SCREEN_INTERACTIVE -> UsageEventType.SCREEN_ON
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> UsageEventType.SCREEN_OFF
                else -> null
            } ?: continue
            out += UsageEvent(event.timeStamp, event.packageName.orEmpty(), type)
        }
        return out
    }
}
