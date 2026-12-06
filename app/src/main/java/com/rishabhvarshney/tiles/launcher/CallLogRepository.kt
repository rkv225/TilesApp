package com.rishabhvarshney.tiles.launcher

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.CallLog
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

/** Unseen missed calls: how many, and who the most recent one was from. */
data class MissedCallSummary(val count: Int, val lastCaller: String?)

/** What the Phone tile needs: whether the call log may be read, and the latest summary. */
data class PhoneInfo(
    val permissionGranted: Boolean = false,
    val missed: MissedCallSummary? = null,
)

/**
 * Reads unseen missed calls from the call log. Needs READ_CALL_LOG, which the user grants
 * from the Phone tile. Nothing leaves the device.
 */
class CallLogRepository(private val context: Context) {

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) ==
            PackageManager.PERMISSION_GRANTED

    /** Emits a summary now, and again whenever the call log changes. Caller must hold the permission. */
    fun missedCalls(): Flow<MissedCallSummary> = callbackFlow {
        val resolver = context.contentResolver
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        resolver.registerContentObserver(CallLog.Calls.CONTENT_URI, true, observer)
        awaitClose { resolver.unregisterContentObserver(observer) }
    }
        .onStart { emit(Unit) }
        .conflate()
        .map { queryMissed() }
        .flowOn(Dispatchers.IO)

    private fun queryMissed(): MissedCallSummary = try {
        context.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            arrayOf(CallLog.Calls.CACHED_NAME, CallLog.Calls.NUMBER),
            "${CallLog.Calls.TYPE} = ? AND ${CallLog.Calls.IS_READ} = 0",
            arrayOf(CallLog.Calls.MISSED_TYPE.toString()),
            "${CallLog.Calls.DATE} DESC",
        )?.use { cursor ->
            val count = cursor.count
            val last = if (cursor.moveToFirst()) {
                cursor.getString(0)?.takeIf { it.isNotBlank() } ?: cursor.getString(1)
            } else {
                null
            }
            MissedCallSummary(count, last)
        } ?: MissedCallSummary(0, null)
    } catch (e: SecurityException) {
        Log.w(TAG, "Permission to read the call log was revoked", e)
        MissedCallSummary(0, null)
    }

    private companion object {
        const val TAG = "CallLogRepository"
    }
}
