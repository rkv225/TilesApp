package com.rishabhvarshney.tiles.launcher

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings

/** Checks and requests the default home app (launcher) role. */
object HomeRole {

    /**
     * True only if we hold the HOME role AND the Home intent resolves to this app.
     * The role alone can stay held while Android falls back to its chooser, so both
     * are required (see the launcher notes in SPEC.md).
     */
    fun isDefaultHome(context: Context): Boolean {
        val roleManager = context.getSystemService(RoleManager::class.java) ?: return false
        if (!roleManager.isRoleHeld(RoleManager.ROLE_HOME)) return false
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = context.packageManager
            .resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)
        return resolved?.activityInfo?.packageName == context.packageName
    }

    /**
     * Intent for the system dialog that asks the user to pick this app as home.
     * Null when the role is unavailable or already held (the dialog would not show).
     */
    fun requestIntent(context: Context): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val roleManager = context.getSystemService(RoleManager::class.java) ?: return null
        if (!roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) return null
        if (roleManager.isRoleHeld(RoleManager.ROLE_HOME)) return null
        return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
    }

    /** Fallback: the system screen where the user picks the default home app. */
    fun homeSettingsIntent(): Intent =
        Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
