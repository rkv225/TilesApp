package com.rishabhvarshney.tiles.limits

/** One minute in millis. */
const val MS_PER_MINUTE = 60_000L

/** Warn once when this much time is left. */
const val WARNING_LEFT_MS = 60_000L

/**
 * Limits are keyed by package name, which is what usage events report. A tile stores a flattened
 * component name ("pkg/.Activity"), so this takes the package part.
 */
fun limitKey(componentName: String): String = componentName.substringBefore('/')

/** Time an app may be used in a day: its limit plus any extensions taken today. */
fun allowanceMs(limitMinutes: Int, extraMinutes: Int): Long =
    (limitMinutes + extraMinutes) * MS_PER_MINUTE

/** One time the user borrowed extra minutes for an app. Kept as a history. */
data class Extension(val packageName: String, val timeMs: Long, val minutes: Int)

/**
 * Everything the limit logic needs, as it stands right now.
 *
 * [day] is the local date the usage belongs to. [usedMs] and [extraMinutes] are only for that
 * day: they reset at midnight, while [limits] and [extensions] carry on.
 */
data class LimitsSnapshot(
    val day: String,
    val limits: Map<String, Int>,
    val usedMs: Map<String, Long>,
    val extraMinutes: Map<String, Int>,
    val extensions: List<Extension>,
    val extendMinutes: Int,
) {
    /** Today's allowance for [packageName], or null if it has no limit. */
    fun allowanceMs(packageName: String): Long? =
        limits[packageName]?.let { com.rishabhvarshney.tiles.limits.allowanceMs(it, extraMinutes[packageName] ?: 0) }

    /**
     * Time left today for [packageName], or null if it has no limit.
     * [unsavedMs] is usage that the service has counted but not yet written to the store.
     */
    fun remainingMs(packageName: String, unsavedMs: Long = 0L): Long? =
        allowanceMs(packageName)?.let { it - (usedMs[packageName] ?: 0L) - unsavedMs }

    /** This snapshot with no limits on [essentials]. A limit saved before an app became essential is ignored. */
    fun withoutEssentials(essentials: Set<String>): LimitsSnapshot =
        if (limits.keys.none { it in essentials }) this else copy(limits = limits - essentials)

    companion object {
        val EMPTY = LimitsSnapshot(
            day = "",
            limits = emptyMap(),
            usedMs = emptyMap(),
            extraMinutes = emptyMap(),
            extensions = emptyList(),
            extendMinutes = DEFAULT_EXTEND_MINUTES,
        )
        const val DEFAULT_EXTEND_MINUTES = 10
        val EXTEND_CHOICES = listOf(5, 10, 15, 20, 30)
        /** Presets for the daily limit. Null means no limit. */
        val LIMIT_CHOICES: List<Int?> = listOf(null, 1, 5, 10, 15, 20, 30, 45, 60, 90, 120)
    }
}
