package com.rishabhvarshney.tiles

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.rishabhvarshney.tiles.data.Tile
import com.rishabhvarshney.tiles.data.TileKind
import com.rishabhvarshney.tiles.launcher.HomeRole
import com.rishabhvarshney.tiles.launcher.LiveInfo
import com.rishabhvarshney.tiles.launcher.ScreenControlService
import com.rishabhvarshney.tiles.ui.AddTileScreen
import com.rishabhvarshney.tiles.ui.AllAppsScreen
import com.rishabhvarshney.tiles.ui.AppLimitScreen
import com.rishabhvarshney.tiles.ui.HomeScreen
import com.rishabhvarshney.tiles.ui.LauncherUiState
import com.rishabhvarshney.tiles.ui.LauncherViewModel
import com.rishabhvarshney.tiles.ui.Screen
import com.rishabhvarshney.tiles.ui.SettingsScreen
import com.rishabhvarshney.tiles.ui.SetupScreen
import com.rishabhvarshney.tiles.ui.theme.TilesTheme

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    /** The runtime permission being asked for, and whether Android wanted a rationale before asking. */
    private var askedPermission: String? = null
    private var rationaleBefore = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val state by viewModel.state.collectAsState()

            TilesTheme(darkTheme = state.settings.darkTheme) {
                SystemBarIcons(dark = state.settings.darkTheme)

                // The user can change the home app in Settings, and can revoke a permission
                // in system settings, so re-check everything on every resume.
                LifecycleResumeEffect(Unit) {
                    viewModel.refreshDefaultHome()
                    viewModel.refreshTiles()
                    onPauseOrDispose {}
                }

                // Opens the system "Set default home app" dialog, or Settings as a fallback.
                val requestHome = rememberLauncherForActivityResult(
                    ActivityResultContracts.StartActivityForResult(),
                ) { viewModel.refreshDefaultHome() }

                // Asked only when the user taps a tile that needs the permission, never at launch.
                val requestPermission = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission(),
                ) { granted ->
                    onPermissionResult(granted)
                    viewModel.refreshTiles()
                }
                val askFor: (String) -> Unit = { permission ->
                    askedPermission = permission
                    rationaleBefore = shouldShowRequestPermissionRationale(permission)
                    requestPermission.launch(permission)
                }

                // The system contacts picker. It returns the picked phone row.
                val pickPerson = rememberLauncherForActivityResult(
                    ActivityResultContracts.StartActivityForResult(),
                ) { result ->
                    if (result.resultCode == Activity.RESULT_OK) {
                        result.data?.data?.let(viewModel::addPickedPerson)
                    }
                }

                // Back leaves a sub-screen first, then leaves edit mode, and otherwise does nothing.
                BackHandler(enabled = state.screen != Screen.HOME) { viewModel.showBoard() }
                BackHandler(enabled = state.screen == Screen.HOME && state.editing) {
                    viewModel.exitEditing()
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                ) {
                    CurrentScreen(
                        state = state,
                        viewModel = viewModel,
                        onSetDefaultHome = {
                            val intent = HomeRole.requestIntent(this@MainActivity)
                                ?: HomeRole.homeSettingsIntent()
                            requestHome.launch(intent)
                        },
                        onTileTap = { tile -> handleTileTap(tile, state.live, askFor) },
                        onAskNotifications = { askFor(Manifest.permission.POST_NOTIFICATIONS) },
                        onPullDown = { ScreenControlService.openNotifications(this@MainActivity) },
                        onPickPerson = {
                            pickPerson.launch(
                                Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI),
                            )
                        },
                    )
                }
            }
        }
    }

    /**
     * What tapping an info tile does. A tile that needs a permission asks for it first;
     * once granted, the tap opens the matching app.
     */
    private fun handleTileTap(tile: Tile, live: LiveInfo, askFor: (String) -> Unit) {
        when (tile.kind) {
            TileKind.PHONE -> if (live.phone.permissionGranted) {
                startSafely(Intent(Intent.ACTION_DIAL))
            } else {
                askFor(Manifest.permission.READ_CALL_LOG)
            }

            // Opens the default messages app. Sent and read state are its job, not ours.
            // Without notification access the tile says "Tap to allow", which opens the system page for it.
            TileKind.MESSAGES -> if (live.messages.permissionGranted) {
                startSafely(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING))
            } else {
                startSafely(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }

            TileKind.CALENDAR -> if (live.calendar.permissionGranted) {
                val now = System.currentTimeMillis()
                val uri = CalendarContract.CONTENT_URI.buildUpon()
                    .appendPath("time")
                    .appendPath(now.toString())
                    .build()
                startSafely(Intent(Intent.ACTION_VIEW).setData(uri))
            } else {
                askFor(Manifest.permission.READ_CALENDAR)
            }

            // Opens the dialer with the number filled in. The user presses call.
            TileKind.PERSON -> tile.number?.let { number ->
                startSafely(Intent(Intent.ACTION_DIAL, android.net.Uri.fromParts("tel", number, null)))
            }

            TileKind.BATTERY -> startSafely(Intent(Intent.ACTION_POWER_USAGE_SUMMARY))

            // Without notification access the tile says "Tap to allow", which opens the system page for it.
            // With it, a tap opens the app, which TileBoard handles.
            TileKind.UNREAD -> if (!live.notifications.permissionGranted) {
                startSafely(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }

            // Without usage access the tile says "Tap to allow", which opens the system page for it.
            // Needs usage access for the number; once granted, the tile opens Digital Wellbeing.
            TileKind.SCREEN_TIME -> if (!live.screenTime.permissionGranted) {
                startSafely(Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS))
            } else {
                openDigitalWellbeing()
            }

            // Locks the screen. While the accessibility service is off, the tap opens its settings page.
            TileKind.LOCK -> if (!ScreenControlService.lockScreen()) {
                startSafely(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }

            // The Time tile also shows the next alarm, so both open the clock app on its alarms.
            TileKind.TIME, TileKind.ALARM -> startSafely(Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS))

            TileKind.APP, TileKind.TIME_LEFT, TileKind.DATE -> Unit
        }
    }

    /**
     * After two denials Android stops showing the dialog and denies at once, which would leave the tile
     * stuck on "Tap to allow". Denied with no rationale before or after means no dialog was shown,
     * so App info opens instead, where the permission can still be turned on.
     */
    private fun onPermissionResult(granted: Boolean) {
        val permission = askedPermission ?: return
        askedPermission = null
        if (!granted && !rationaleBefore && !shouldShowRequestPermissionRationale(permission)) {
            startSafely(
                Intent(
                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.fromParts("package", packageName, null),
                ),
            )
        }
    }

    /** Starts [intent] if some app can handle it. Otherwise logs and does nothing. */
    /**
     * Opens Digital Wellbeing. Its home screen is the main entry, and many phones hide its launcher
     * icon (it is reached through Settings), so try that first and the launcher icon second.
     */
    private fun openDigitalWellbeing() {
        val main = Intent().setClassName(WELLBEING_PACKAGE, "$WELLBEING_PACKAGE.settings.TopLevelSettingsActivity")
        val launcher = packageManager.getLaunchIntentForPackage(WELLBEING_PACKAGE)
        val opened = listOfNotNull(main, launcher).any {
            try {
                startActivity(it)
                true
            } catch (e: Exception) {
                Log.w(TAG, "Could not open Digital Wellbeing with $it", e)
                false
            }
        }
        if (!opened) Toast.makeText(this, "Digital Wellbeing is not installed", Toast.LENGTH_SHORT).show()
    }

    private fun startSafely(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "No app can open ${intent.action}", e)
        }
    }

    /** Pressing Home while this launcher is already in front arrives here. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        viewModel.goHome()
    }

    private companion object {
        const val TAG = "MainActivity"
        private const val WELLBEING_PACKAGE = "com.google.android.apps.wellbeing"
    }
}

@Composable
private fun CurrentScreen(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
    onSetDefaultHome: () -> Unit,
    onTileTap: (Tile) -> Unit,
    onAskNotifications: () -> Unit,
    onPullDown: () -> Unit,
    onPickPerson: () -> Unit,
) {
    when (state.screen) {
        Screen.HOME -> HomeScreen(
            state = state,
            vm = viewModel,
            onSetDefaultHome = onSetDefaultHome,
            onTileTap = onTileTap,
            onPullDown = onPullDown,
        )
        Screen.ALL_APPS -> AllAppsScreen(
            apps = state.filteredApps,
            onQueryChange = viewModel::onQueryChange,
            onLaunch = viewModel::launch,
            onBack = viewModel::showBoard,
        )
        Screen.ADD_TILE -> AddTileScreen(state = state, vm = viewModel, onPickPerson = onPickPerson)
        Screen.SETTINGS -> SettingsScreen(state = state, vm = viewModel)
        Screen.APP_LIMIT -> AppLimitScreen(state = state, vm = viewModel)
        Screen.SETUP -> SetupScreen(
            state = state,
            vm = viewModel,
            onSetDefaultHome = onSetDefaultHome,
            onAskNotifications = onAskNotifications,
        )
    }
}

/** Dark status and navigation icons on a light theme, light icons on a dark theme. */
@Composable
private fun SystemBarIcons(dark: Boolean) {
    val view = LocalView.current
    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
}
