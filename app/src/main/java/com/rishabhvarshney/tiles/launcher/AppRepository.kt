package com.rishabhvarshney.tiles.launcher

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.pm.LauncherApps
import android.os.Process
import android.os.UserHandle
import android.util.Log
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Lists and launches apps through [LauncherApps]. Does not need QUERY_ALL_PACKAGES,
 * because the launcher role grants visibility to launchable apps.
 */
class AppRepository(private val context: Context) {

    private val launcherApps: LauncherApps =
        context.getSystemService(LauncherApps::class.java)

    /**
     * Blocking. Call from a background dispatcher.
     * Returns launchable apps for the current user, excluding this launcher, sorted by label.
     */
    fun loadApps(): List<AppInfo> {
        val density = context.resources.displayMetrics.densityDpi
        return launcherApps.getActivityList(null, Process.myUserHandle())
            .filter { it.componentName.packageName != context.packageName }
            .map { info ->
                val drawable = info.getIcon(density)
                AppInfo(
                    label = info.label.toString(),
                    packageName = info.componentName.packageName,
                    componentName = info.componentName,
                    user = info.user,
                    icon = drawable.toBitmap(ICON_PX, ICON_PX).asImageBitmap(),
                    monoIcon = monochromeGlyph(drawable, ICON_PX),
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    /** Emits Unit whenever an app is installed, removed, updated or (un)available. */
    fun appChanges(): Flow<Unit> = callbackFlow {
        val callback = object : LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
                trySend(Unit)
            }

            override fun onPackageAdded(packageName: String?, user: UserHandle?) {
                trySend(Unit)
            }

            override fun onPackageChanged(packageName: String?, user: UserHandle?) {
                trySend(Unit)
            }

            override fun onPackagesAvailable(
                packageNames: Array<out String>?,
                user: UserHandle?,
                replacing: Boolean,
            ) {
                trySend(Unit)
            }

            override fun onPackagesUnavailable(
                packageNames: Array<out String>?,
                user: UserHandle?,
                replacing: Boolean,
            ) {
                trySend(Unit)
            }
        }
        launcherApps.registerCallback(callback)
        awaitClose { launcherApps.unregisterCallback(callback) }
    }

    /** Starts [app]. Returns false if it could not be started. */
    fun launch(app: AppInfo): Boolean =
        try {
            launcherApps.startMainActivity(app.componentName, app.user, null, null)
            true
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "Could not start ${app.packageName}", e)
            false
        } catch (e: SecurityException) {
            Log.w(TAG, "Not allowed to start ${app.packageName}", e)
            false
        }

    private companion object {
        const val TAG = "AppRepository"
        const val ICON_PX = 128
    }
}
