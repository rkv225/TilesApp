package com.rishabhvarshney.tiles.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rishabhvarshney.tiles.launcher.HomeRole
import com.rishabhvarshney.tiles.limits.Essentials

/**
 * Everything Tiles needs from system settings, with its state, and how to get the old launcher back.
 * Opens on the first run and from Settings. Each row opens the system page where it is turned on.
 */
@Composable
fun SetupScreen(
    state: LauncherUiState,
    vm: LauncherViewModel,
    onSetDefaultHome: () -> Unit,
    onAskNotifications: () -> Unit,
) {
    val context = LocalContext.current
    val appUri = Uri.parse("package:${context.packageName}")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text = "Setup", fontSize = 32.sp, fontWeight = FontWeight.Light)
        Text(
            text = "Daily limits need the first four. Each opens a system page; come back here when done.",
            fontSize = 14.sp,
            modifier = Modifier.padding(bottom = 8.dp),
        )

        SetupRow(
            label = "Home app",
            detail = "Use Tiles as the home screen.",
            done = state.isDefaultHome,
            onClick = onSetDefaultHome,
        )
        SetupRow(
            label = "Usage access",
            detail = "Counts time in apps that have a limit.",
            done = state.usageAccess,
            onClick = { context.open(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
        )
        SetupRow(
            label = "Display over other apps",
            detail = "Shows Time's up when an app runs out of time.",
            done = state.overlayAccess,
            onClick = { context.open(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, appUri)) },
        )
        SetupRow(
            label = "Unrestricted battery",
            detail = "Stops Android from closing the timer in the background.",
            done = state.batteryUnrestricted,
            onClick = { context.open(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, appUri)) },
        )

        Section("Optional")
        if (Build.VERSION.SDK_INT >= 33) {
            SetupRow(
                label = "Notifications",
                detail = "Shows the small notification while limits are running.",
                done = state.notificationsAllowed,
                onClick = onAskNotifications,
            )
        }
        SetupRow(
            label = "Screen lock and pull-down",
            detail = "Accessibility: turn on Tiles screen lock. Lets the Lock tile lock the phone with fingerprint still working, and pulling down open notifications. If it is greyed out, open App info, tap the three dots, and choose Allow restricted settings.",
            done = state.live.lockEnabled,
            onClick = { context.open(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
        )
        SetupRow(
            label = "Notification access",
            detail = "Lets unread tiles count each app's notifications.",
            done = state.live.notifications.permissionGranted,
            onClick = { context.open(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
        )

        Section("Nothing phones")
        Text(
            text = "Nothing OS can still close apps in the background. If limits stop working, " +
                "open App info, then Battery, and choose Unrestricted.",
            fontSize = 14.sp,
        )
        LinkButton("Open App info") {
            context.open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, appUri))
        }

        Section("Getting back to your old launcher")
        Text(
            text = "Tiles never locks you in. To switch back, open Home app and pick your old launcher. " +
                "If Tiles ever crashes, Android goes back to that launcher on its own.",
            fontSize = 14.sp,
        )
        Text(
            text = "Never limited: ${Essentials.NAMES}. Settings is always one tap away in All apps.",
            fontSize = 14.sp,
        )
        LinkButton("Open Home app settings") { context.open(HomeRole.homeSettingsIntent()) }

        Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = vm::finishSetup) {
                Text("Done", fontSize = 18.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

/** One setup step: what it is for, whether it is done, and a tap to do it. */
@Composable
private fun SetupRow(label: String, detail: String, done: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, fontSize = 18.sp)
            Text(text = detail, fontSize = 13.sp)
        }
        Text(
            text = if (done) "Done" else "Tap to allow",
            fontSize = 14.sp,
            fontWeight = if (done) FontWeight.Normal else FontWeight.Bold,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

@Composable
private fun Section(title: String) {
    Text(
        text = title,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(top = 16.dp),
    )
}

@Composable
private fun LinkButton(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text(label, fontWeight = FontWeight.Medium) }
}

/** Opens a system page. Some phones leave a page out, so a missing one is ignored. */
private fun Context.open(intent: Intent) {
    try {
        startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        // Nothing to open on this phone.
    }
}
