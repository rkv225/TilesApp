package com.rishabhvarshney.tiles.limits

import java.time.Instant
import java.time.ZoneId

/** How often the screen-time tile refreshes while the launcher is open. */
const val SCREEN_TIME_REFRESH_MS = 60_000L

/** How far back to look for the app that was in front at midnight. */
const val SCREEN_TIME_LOOKBACK_MS = 24 * 60 * MS_PER_MINUTE

/** Local midnight at the start of the day that [nowMs] falls in. */
fun startOfDayMs(nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
    Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()

/**
 * Total time with the screen on and an app in front, across all apps, from [dayStartMs] to [nowMs].
 *
 * [before] is history from before the day started. It is only used to find the app that was in
 * front at midnight, and nothing is credited for it. [since] holds the events from [dayStartMs] on.
 */
fun foregroundMsSince(
    dayStartMs: Long,
    nowMs: Long,
    before: List<UsageEvent>,
    since: List<UsageEvent>,
): Long {
    val tracker = ForegroundTracker()
    tracker.prime(before, dayStartMs)
    return tracker.apply(since).values.sum() + tracker.tick(nowMs).values.sum()
}
