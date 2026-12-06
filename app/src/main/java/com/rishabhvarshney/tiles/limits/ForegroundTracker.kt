package com.rishabhvarshney.tiles.limits

/** What happened, in the terms the time counter needs. Screen events have an empty package name. */
enum class UsageEventType { RESUMED, PAUSED, SCREEN_ON, SCREEN_OFF }

data class UsageEvent(val timeMs: Long, val packageName: String, val type: UsageEventType)

/**
 * Works out how long each app was in front with the screen on.
 *
 * Pure logic, with no Android types, so it can be unit tested with a fake clock.
 * Feed it events in time order (see [apply]) and call [tick] regularly, so time since the
 * last event is credited to the app still in front.
 */
class ForegroundTracker {

    private var lastMs = 0L
    private var current: String? = null
    private var screenOn = true

    /** The app in front right now, or null if none is known. */
    val foreground: String?
        get() = current

    /** Whether the screen is on, as of the last event. */
    val isScreenOn: Boolean
        get() = screenOn

    /**
     * Sets the state from events that happened before tracking started, such as the last
     * hour of history. Nothing is credited: that time is already in the past.
     */
    fun prime(events: List<UsageEvent>, nowMs: Long) {
        events.sortedBy { it.timeMs }.forEach { change(it) }
        lastMs = nowMs
    }

    /**
     * Applies [events] in time order. Returns the milliseconds credited to each app.
     * An event that arrives late is still applied, but nothing is credited for it.
     */
    fun apply(events: List<UsageEvent>): Map<String, Long> {
        val credited = mutableMapOf<String, Long>()
        events.sortedBy { it.timeMs }.forEach { event ->
            creditUntil(event.timeMs, credited)
            change(event)
        }
        return credited
    }

    /** Credits the time up to [nowMs] to the app in front. Call on every poll. */
    fun tick(nowMs: Long): Map<String, Long> {
        val credited = mutableMapOf<String, Long>()
        creditUntil(nowMs, credited)
        return credited
    }

    private fun creditUntil(untilMs: Long, credited: MutableMap<String, Long>) {
        val pkg = current
        if (pkg != null && screenOn && untilMs > lastMs) {
            credited.merge(pkg, untilMs - lastMs, Long::plus)
        }
        if (untilMs > lastMs) lastMs = untilMs
    }

    private fun change(event: UsageEvent) {
        when (event.type) {
            UsageEventType.RESUMED -> current = event.packageName
            // Only clear the app in front if it is the one that paused. Another app may have resumed first.
            UsageEventType.PAUSED -> if (current == event.packageName) current = null
            UsageEventType.SCREEN_ON -> screenOn = true
            UsageEventType.SCREEN_OFF -> screenOn = false
        }
    }
}
