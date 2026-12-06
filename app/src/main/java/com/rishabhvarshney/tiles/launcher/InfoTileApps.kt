package com.rishabhvarshney.tiles.launcher

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.provider.Telephony
import android.telecom.TelecomManager
import com.rishabhvarshney.tiles.data.TileKind

/**
 * The phone's own app behind each info tile: Phone, Messages, Calendar and Alarm (the clock app).
 * The tile borrows its icon and opens it. Package names differ between phones, so each is found by
 * the job it does. A kind can have several candidates; the first one that is installed is used.
 */
object InfoTileApps {

    /** Titles shown on the tiles, in place of the apps' own names. */
    fun title(kind: TileKind): String? = when (kind) {
        TileKind.PHONE -> "Phone"
        TileKind.MESSAGES -> "Messages"
        TileKind.CALENDAR -> "Calendar"
        TileKind.ALARM -> "Alarm"
        else -> null
    }

    fun packages(context: Context): Map<TileKind, List<String>> {
        val pm = context.packageManager
        fun handlers(intent: Intent) =
            pm.queryIntentActivities(intent, 0).map { it.activityInfo.packageName }

        val dialer = context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage
        val sms = Telephony.Sms.getDefaultSmsPackage(context)
        return mapOf(
            TileKind.PHONE to listOfNotNull(dialer) + handlers(Intent(Intent.ACTION_DIAL)),
            TileKind.MESSAGES to listOfNotNull(sms) +
                handlers(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING)),
            TileKind.CALENDAR to
                handlers(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)),
            TileKind.ALARM to handlers(Intent(AlarmClock.ACTION_SHOW_ALARMS)),
        )
    }
}
