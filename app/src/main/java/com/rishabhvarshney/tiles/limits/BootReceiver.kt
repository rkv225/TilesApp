package com.rishabhvarshney.tiles.limits

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Starts the watcher after a reboot or an app update, so limits work before the home screen is shown.
 * It starts only when some app has a limit and usage access is granted, so there is no notification otherwise.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val essentials = Essentials.packages(app)
                val hasLimits = LimitStore(app).snapshot.first().withoutEssentials(essentials).limits.isNotEmpty()
                val start = hasLimits && UsageReader(app).hasAccess()
                Log.i(TAG, "${intent.action}: start watcher = $start")
                if (start) LimitService.start(app)
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        const val TAG = "TilesBoot"
    }
}
