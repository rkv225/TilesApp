package com.rishabhvarshney.tiles.limits

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.provider.Telephony
import android.telecom.TelecomManager

/**
 * Apps that are never limited: Phone, Messages, Camera, Clock, Maps, Contacts, Calculator and Settings.
 *
 * Package names differ between phones, so each one is found by asking which apps handle that job.
 * Every handler counts, so a second camera app is essential too. The manifest's <queries> block
 * makes these apps visible to the lookup.
 */
object Essentials {

    const val NAMES = "Phone, Messages, Camera, Clock, Maps, Contacts, Calculator and Settings"

    fun packages(context: Context): Set<String> {
        val pm = context.packageManager
        val found = mutableSetOf(context.packageName)
        context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage?.let(found::add)
        Telephony.Sms.getDefaultSmsPackage(context)?.let(found::add)
        listOf(
            Intent(Intent.ACTION_DIAL),
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
            Intent(AlarmClock.ACTION_SHOW_ALARMS),
            Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0")),
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CONTACTS),
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR),
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING),
            Intent(Settings.ACTION_SETTINGS),
        ).forEach { intent -> found += handlers(pm, intent) }
        return found
    }

    /** No MATCH_DEFAULT_ONLY: category apps such as calculators often omit the DEFAULT category. */
    private fun handlers(pm: PackageManager, intent: Intent): List<String> =
        pm.queryIntentActivities(intent, 0).map { it.activityInfo.packageName }
}
