package com.rishabhvarshney.tiles.launcher

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent

/**
 * Presses two system actions for the launcher: Lock screen, and Notifications.
 *
 * Android only lets an app lock the screen like the power button through an accessibility service.
 * The other way, a device admin, forces the PIN and turns off fingerprint unlock. This service asks
 * for no event types and no window content, so it never sees what is on the screen.
 * Turned on by the user under Settings, Accessibility.
 */
class ScreenControlService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    companion object {
        private const val TAG = "ScreenControl"

        @Volatile
        private var instance: ScreenControlService? = null

        /** True while the user has the service turned on. */
        fun isEnabled(): Boolean = instance != null

        /** Locks the screen like the power button, so fingerprint still works. False if the service is off. */
        fun lockScreen(): Boolean =
            instance?.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) == true

        /**
         * Pulls the notification shade down. Uses the service when it is on. Otherwise it tries the
         * status bar service, which works with a normal permission on some Android versions.
         */
        fun openNotifications(context: Context) {
            if (instance?.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS) == true) return
            try {
                val statusBar = context.getSystemService("statusbar")
                Class.forName("android.app.StatusBarManager")
                    .getMethod("expandNotificationsPanel")
                    .invoke(statusBar)
            } catch (e: Exception) {
                Log.w(TAG, "Could not open notifications without the service", e)
            }
        }
    }
}
