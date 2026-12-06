package com.rishabhvarshney.tiles.limits

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.widget.Toast
import com.rishabhvarshney.tiles.R
import com.rishabhvarshney.tiles.ui.timesup.TimesUpActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Counts time in apps that have a daily limit, warns, and sends the user home at zero.
 *
 * Runs in the foreground with a small notification, so Android does not stop it. It stops
 * itself when no app has a limit, and it is started again the next time a limit is set.
 */
class LimitService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var watcher: Job? = null
    private lateinit var store: LimitStore
    private lateinit var reader: UsageReader

    override fun onCreate() {
        super.onCreate()
        store = LimitStore(this)
        reader = UsageReader(this)
        createChannel()
        val notification = buildNotification()
        // Must be called within 5 seconds of starting the service.
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (watcher == null) watcher = scope.launch { watch() }
        return START_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private suspend fun watch() {
        val start = System.currentTimeMillis()
        val essentials = Essentials.packages(this)
        val tracker = ForegroundTracker()
        // Read the last hour so we know which app is in front, but credit none of it.
        tracker.prime(reader.events(start - PRIME_LOOKBACK_MS, start), start)

        val seen = mutableSetOf<UsageEvent>()
        val unsaved = mutableMapOf<String, Long>()
        val warned = mutableSetOf<String>()
        val lastEnforced = mutableMapOf<String, Long>()
        var lastPoll = start
        var lastSave = start

        while (true) {
            val now = System.currentTimeMillis()
            val snapshot = store.snapshot.first().withoutEssentials(essentials)
            if (snapshot.limits.isEmpty() || !reader.hasAccess()) {
                if (unsaved.isNotEmpty()) store.addUsage(unsaved)
                stopSelf()
                return
            }

            // Read a little before the last poll too, since events can be reported late.
            // Anything already seen is skipped.
            val fresh = reader.events(lastPoll - OVERLAP_MS, now).filter { seen.add(it) }
            seen.removeAll { it.timeMs < now - SEEN_KEEP_MS }
            addAll(unsaved, tracker.apply(fresh))
            addAll(unsaved, tracker.tick(now))
            lastPoll = now

            // Check the app in front against its limit. Usage not yet saved still counts.
            val front = tracker.foreground
            if (front != null && front != packageName) {
                val remaining = snapshot.remainingMs(front, unsavedMs = unsaved[front] ?: 0L)
                if (remaining != null) {
                    val key = "${snapshot.day}|$front"
                    if (remaining <= 0) {
                        val last = lastEnforced[front]
                        if (last == null || now - last > ENFORCE_COOLDOWN_MS) {
                            lastEnforced[front] = now
                            enforce(front)
                        }
                    } else if (remaining <= WARNING_LEFT_MS && warned.add(key)) {
                        warn(front)
                    }
                }
            }

            if (unsaved.isNotEmpty() && now - lastSave >= SAVE_EVERY_MS) {
                store.addUsage(unsaved)
                unsaved.clear()
                lastSave = now
            }

            delay(if (tracker.isScreenOn) POLL_ON_MS else POLL_OFF_MS)
        }
    }

    /** Sends the app home and opens the Time's up screen over the launcher. */
    private fun enforce(packageName: String) {
        Log.i(TAG, "Time's up for $packageName")
        startActivity(
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        startActivity(
            Intent(this, TimesUpActivity::class.java)
                .putExtra(TimesUpActivity.EXTRA_PACKAGE, packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    private suspend fun warn(packageName: String) {
        val label = labelOf(packageName)
        withContext(Dispatchers.Main) {
            Toast.makeText(this@LimitService, "1 minute left for $label", Toast.LENGTH_LONG).show()
        }
    }

    private fun labelOf(packageName: String): String = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(packageName, 0)).toString()
    } catch (e: PackageManager.NameNotFoundException) {
        packageName
    }

    private fun addAll(into: MutableMap<String, Long>, more: Map<String, Long>) {
        more.forEach { (pkg, ms) -> into[pkg] = (into[pkg] ?: 0L) + ms }
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.limits_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification =
        Notification.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.limits_running))
            .setSmallIcon(R.drawable.ic_stat_tiles)
            .setOngoing(true)
            .build()

    companion object {
        private const val TAG = "LimitService"
        private const val CHANNEL_ID = "limits"
        private const val NOTIFICATION_ID = 1

        private const val PRIME_LOOKBACK_MS = 60 * 60 * 1000L
        private const val OVERLAP_MS = 15_000L
        private const val SEEN_KEEP_MS = 60_000L
        private const val POLL_ON_MS = 1_000L
        private const val POLL_OFF_MS = 5_000L
        private const val SAVE_EVERY_MS = 5_000L
        private const val ENFORCE_COOLDOWN_MS = 3_000L

        /** Starts the watcher. It stops itself if no app has a limit. */
        fun start(context: Context) {
            context.startForegroundService(Intent(context, LimitService::class.java))
        }
    }
}
