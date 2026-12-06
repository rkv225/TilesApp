package com.rishabhvarshney.tiles.launcher

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart

/** The next calendar event that has not ended yet. */
data class NextEvent(val title: String, val startMillis: Long, val allDay: Boolean)

/**
 * What the Calendar tile needs. [checked] is false until the first query finishes,
 * so the tile does not flash "No events" on start.
 */
data class CalendarInfo(
    val permissionGranted: Boolean = false,
    val checked: Boolean = false,
    val next: NextEvent? = null,
)

/** Reads the next event from every calendar on the phone. Needs READ_CALENDAR. */
class CalendarRepository(private val context: Context) {

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Emits when the calendar changes, and once a minute so an event that has just
     * started drops off the tile without any calendar change. Caller must hold the permission.
     */
    fun nextEvent(): Flow<NextEvent?> =
        merge(calendarChanges(), minuteTicks())
            .conflate()
            .map { queryNext() }
            .flowOn(Dispatchers.IO)

    private fun calendarChanges(): Flow<Unit> = callbackFlow {
        val resolver = context.contentResolver
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        resolver.registerContentObserver(CalendarContract.CONTENT_URI, true, observer)
        awaitClose { resolver.unregisterContentObserver(observer) }
    }.onStart { emit(Unit) }

    private fun minuteTicks(): Flow<Unit> = flow {
        while (true) {
            emit(Unit)
            delay(MINUTE_MS - System.currentTimeMillis() % MINUTE_MS)
        }
    }

    /** The earliest instance in the next 30 days that has not ended yet. */
    private fun queryNext(): NextEvent? {
        val now = System.currentTimeMillis()
        return try {
            CalendarContract.Instances.query(
                context.contentResolver,
                arrayOf(
                    CalendarContract.Instances.TITLE,
                    CalendarContract.Instances.BEGIN,
                    CalendarContract.Instances.END,
                    CalendarContract.Instances.ALL_DAY,
                ),
                now,
                now + LOOKAHEAD_MS,
            )?.use { cursor ->
                var next: NextEvent? = null
                while (cursor.moveToNext()) {
                    val end = cursor.getLong(2)
                    if (end <= now) continue // Already over.
                    val begin = cursor.getLong(1)
                    if (next == null || begin < next.startMillis) {
                        next = NextEvent(
                            title = cursor.getString(0)?.takeIf { it.isNotBlank() } ?: "(No title)",
                            startMillis = begin,
                            allDay = cursor.getInt(3) == 1,
                        )
                    }
                }
                next
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Permission to read the calendar was revoked", e)
            null
        }
    }

    private companion object {
        const val TAG = "CalendarRepository"
        const val MINUTE_MS = 60_000L
        const val LOOKAHEAD_MS = 30L * 24 * 60 * 60 * 1000 // 30 days
    }
}
