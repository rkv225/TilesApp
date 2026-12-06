package com.rishabhvarshney.tiles.ui

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rishabhvarshney.tiles.data.Settings
import com.rishabhvarshney.tiles.data.IconStyle
import com.rishabhvarshney.tiles.data.Tile
import com.rishabhvarshney.tiles.data.TileKind
import com.rishabhvarshney.tiles.data.TileStore
import com.rishabhvarshney.tiles.data.moved
import com.rishabhvarshney.tiles.data.tileColorCount
import android.net.Uri
import com.rishabhvarshney.tiles.launcher.AppInfo
import com.rishabhvarshney.tiles.launcher.AppRepository
import com.rishabhvarshney.tiles.launcher.BatteryRepository
import com.rishabhvarshney.tiles.launcher.CalendarInfo
import com.rishabhvarshney.tiles.launcher.CalendarRepository
import com.rishabhvarshney.tiles.launcher.CallLogRepository
import com.rishabhvarshney.tiles.launcher.ContactRepository
import com.rishabhvarshney.tiles.launcher.NotificationState
import com.rishabhvarshney.tiles.launcher.UnreadListenerService
import com.rishabhvarshney.tiles.launcher.unreadFor
import com.rishabhvarshney.tiles.launcher.HomeRole
import com.rishabhvarshney.tiles.launcher.InfoTileApps
import com.rishabhvarshney.tiles.launcher.LiveInfo
import com.rishabhvarshney.tiles.launcher.ScreenControlService
import com.rishabhvarshney.tiles.launcher.MessagesInfo
import com.rishabhvarshney.tiles.launcher.PhoneInfo
import com.rishabhvarshney.tiles.launcher.PickedPerson
import com.rishabhvarshney.tiles.limits.Essentials
import com.rishabhvarshney.tiles.limits.LimitService
import com.rishabhvarshney.tiles.limits.LimitStore
import com.rishabhvarshney.tiles.limits.LimitsSnapshot
import com.rishabhvarshney.tiles.limits.limitKey
import com.rishabhvarshney.tiles.limits.SCREEN_TIME_LOOKBACK_MS
import com.rishabhvarshney.tiles.limits.SCREEN_TIME_REFRESH_MS
import com.rishabhvarshney.tiles.limits.foregroundMsSince
import com.rishabhvarshney.tiles.limits.startOfDayMs
import com.rishabhvarshney.tiles.launcher.ScreenTimeInfo
import kotlinx.coroutines.delay
import com.rishabhvarshney.tiles.limits.UsageReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Screen { HOME, ALL_APPS, ADD_TILE, SETTINGS, APP_LIMIT, SETUP }

data class LauncherUiState(
    val screen: Screen = Screen.HOME,
    val apps: List<AppInfo> = emptyList(),
    val query: String = "",
    val isDefaultHome: Boolean = false,
    val tiles: List<Tile> = emptyList(),
    val settings: Settings = Settings(),
    val live: LiveInfo = LiveInfo(),
    val limits: LimitsSnapshot = LimitsSnapshot.EMPTY,
    val usageAccess: Boolean = false,
    val overlayAccess: Boolean = false,
    /** Notifications for this app: the watcher's notification and nothing else. */
    val notificationsAllowed: Boolean = false,
    /** Exempt from battery optimisation, so the watcher is not stopped in the background. */
    val batteryUnrestricted: Boolean = false,
    /** Packages that are never limited. See [Essentials]. */
    val essentials: Set<String> = emptySet(),
    /** Candidate apps behind the Phone, Messages, Calendar and Alarm tiles. See [InfoTileApps]. */
    val infoTilePackages: Map<TileKind, List<String>> = emptyMap(),
    /** The app whose daily limit is being chosen on the App limit screen. */
    val limitTarget: String? = null,
    val editing: Boolean = false,
    val selectedTileId: String? = null,
    val message: String? = null,
) {
    /** The installed app behind each info tile, for its icon. A kind with no installed app is missing. */
    val infoTileApps: Map<TileKind, AppInfo>
        get() = infoTilePackages.mapNotNull { (kind, packages) ->
            packages.firstNotNullOfOrNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
                ?.let { kind to it }
        }.toMap()

    /** Setup steps that limits need and that are not done yet. Notification access is optional. */
    val setupLeft: Int
        get() = listOf(isDefaultHome, usageAccess, overlayAccess, batteryUnrestricted).count { !it }

    /** All Apps list, filtered by the search query. */
    val filteredApps: List<AppInfo>
        get() = if (query.isBlank()) apps
        else apps.filter { it.label.contains(query.trim(), ignoreCase = true) }

    /** Tiles to draw. App and Time left tiles are hidden while their app is not installed. */
    val visibleTiles: List<Tile>
        get() {
            val installed = apps.map { it.id }.toSet()
            return tiles.filter { tile ->
                val needsApp = tile.kind == TileKind.APP || tile.kind == TileKind.TIME_LEFT
                (!needsApp || tile.componentName in installed)
            }
        }

    /** Apps that have no app tile yet, for the Add tile screen. */
    val unpinnedApps: List<AppInfo>
        get() {
            val pinned = tiles.filter { it.kind == TileKind.APP }.mapNotNull { it.componentName }.toSet()
            return apps.filter { it.id !in pinned }
        }

    /** Limited apps that have no Time left tile yet. */
    val unpinnedLimitedApps: List<AppInfo>
        get() {
            val pinned = tiles.filter { it.kind == TileKind.TIME_LEFT }.mapNotNull { it.componentName }.toSet()
            return apps.filter { limitKey(it.id) in limits.limits && it.id !in pinned }
        }

    /** Apps that have no unread-count tile yet, for the Add tile screen. */
    val unreadCandidates: List<AppInfo>
        get() {
            val pinned = tiles.filter { it.kind == TileKind.UNREAD }.mapNotNull { it.componentName }.toSet()
            return apps.filter { it.packageName !in pinned }
        }

    /** Info tiles that are not on the board yet. */
    val missingInfoKinds: List<TileKind>
        get() {
            val present = tiles.map { it.kind }.toSet()
            return listOf(
                TileKind.TIME, TileKind.DATE, TileKind.ALARM, TileKind.PHONE,
                TileKind.MESSAGES, TileKind.CALENDAR, TileKind.BATTERY, TileKind.SCREEN_TIME, TileKind.LOCK,
            ).filter { it !in present }
        }
}

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)
    private val store = TileStore(application)
    private val callLog = CallLogRepository(application)
    private val calendar = CalendarRepository(application)
    private val battery = BatteryRepository(application)
    private val contacts = ContactRepository(application)
    private val limitStore = LimitStore(application)
    private val usageReader = UsageReader(application)

    private var missedJob: Job? = null
    private var calendarJob: Job? = null

    private val _state = MutableStateFlow(LauncherUiState())
    val state: StateFlow<LauncherUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            battery.level().collect { level -> _state.update { it.copy(live = it.live.copy(battery = level)) } }
        }
        viewModelScope.launch {
            val essentials = withContext(Dispatchers.Default) { Essentials.packages(getApplication()) }
            val infoTilePackages = withContext(Dispatchers.Default) { InfoTileApps.packages(getApplication()) }
            _state.update { it.copy(essentials = essentials, infoTilePackages = infoTilePackages) }
            refreshMessages()
            limitStore.snapshot.collect { snapshot ->
                _state.update { it.copy(limits = snapshot.withoutEssentials(it.essentials)) }
            }
        }
        viewModelScope.launch {
            // On the first run, setup opens before the board.
            val first = store.settings.first()
            _state.update {
                it.copy(settings = first, screen = if (first.setupDone) it.screen else Screen.SETUP)
            }
            store.settings.collect { saved -> _state.update { it.copy(settings = saved) } }
        }
        viewModelScope.launch {
            while (true) {
                refreshScreenTime()
                refreshLimits()
                refreshAlarm()
                delay(SCREEN_TIME_REFRESH_MS)
            }
        }
        viewModelScope.launch {
            NotificationState.info.collect { info ->
                _state.update { it.copy(live = it.live.copy(notifications = info)) }
                refreshMessages()
            }
        }
        viewModelScope.launch {
            val saved = store.tiles.first()
            _state.update { it.copy(tiles = saved) }
        }
        viewModelScope.launch {
            repository.appChanges().onStart { emit(Unit) }.collect {
                val apps = withContext(Dispatchers.Default) { repository.loadApps() }
                _state.update { it.copy(apps = apps) }
            }
        }
        refreshTiles()
    }

    // ---- Default home role ---------------------------------------------------------------

    /** Re-checks the home-app role. Call on every resume, since the user can change it in Settings. */
    fun refreshDefaultHome() {
        _state.update { it.copy(isDefaultHome = HomeRole.isDefaultHome(getApplication())) }
    }

    // ---- Permission-based info tiles -----------------------------------------------------

    /**
     * Re-checks every permission-based tile. Call on resume, and after the user answers a
     * permission prompt. A tile whose permission was never granted stays on "Tap to allow".
     */
    fun refreshTiles() {
        refreshPhone()
        refreshMessages()
        refreshCalendar()
        refreshPermissions()
        refreshAlarm()
        watchIfNeeded()
        viewModelScope.launch { refreshScreenTime() }
    }

    /** The next alarm, so the Alarm tile can hide when none is set. Read on resume and every minute. */
    private fun refreshAlarm() {
        val next = getApplication<Application>().getSystemService(AlarmManager::class.java)
            ?.nextAlarmClock?.triggerTime
        _state.update { it.copy(live = it.live.copy(nextAlarmMillis = next)) }
    }

    /**
     * Total screen time today, from the usage log. Without usage access the tile shows "Tap to allow".
     * Runs on resume and once a minute while the launcher is open.
     */
    private suspend fun refreshScreenTime() {
        if (!usageReader.hasAccess()) {
            _state.update { it.copy(live = it.live.copy(screenTime = ScreenTimeInfo())) }
            return
        }
        val total = withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val dayStart = startOfDayMs(now)
            val events = usageReader.events(dayStart - SCREEN_TIME_LOOKBACK_MS, now)
            foregroundMsSince(
                dayStartMs = dayStart,
                nowMs = now,
                before = events.filter { it.timeMs < dayStart },
                since = events.filter { it.timeMs >= dayStart },
            )
        }
        _state.update { it.copy(live = it.live.copy(screenTime = ScreenTimeInfo(permissionGranted = true, totalMs = total))) }
    }

    /**
     * Re-reads today's limits. The store only emits when usage is written, so without this the
     * tiles would show yesterday's usage after midnight until the watcher next saves.
     */
    private suspend fun refreshLimits() {
        if (_state.value.essentials.isEmpty()) return
        val snapshot = limitStore.snapshot.first()
        _state.update { it.copy(limits = snapshot.withoutEssentials(it.essentials)) }
    }

    /** The permissions setup asks for, as the user last left them in system settings. */
    private fun refreshPermissions() {
        val app = getApplication<Application>()
        UnreadListenerService.rebindIfNeeded(app)
        val notifications = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        _state.update {
            it.copy(
                usageAccess = usageReader.hasAccess(),
                overlayAccess = android.provider.Settings.canDrawOverlays(app),
                live = it.live.copy(lockEnabled = ScreenControlService.isEnabled()),
                notificationsAllowed = notifications,
                batteryUnrestricted = app.getSystemService(PowerManager::class.java)
                    .isIgnoringBatteryOptimizations(app.packageName),
            )
        }
    }

    /** Starts the watcher when some app has a limit and usage access is granted. It stops itself otherwise. */
    private fun watchIfNeeded() {
        val state = _state.value
        if (state.limits.limits.isNotEmpty() && state.usageAccess) {
            LimitService.start(getApplication())
        }
    }

    // ---- Daily limits --------------------------------------------------------------------

    /** Opens the App limit screen for the app behind [tileId]. */
    fun openAppLimit(tileId: String) {
        val packageName = _state.value.tiles.firstOrNull { it.id == tileId }?.componentName?.let(::limitKey) ?: return
        _state.update { it.copy(screen = Screen.APP_LIMIT, limitTarget = packageName, query = "", message = null) }
    }

    /** Sets the daily limit for an app in minutes, or removes it with null, and returns to the board. */
    fun setLimit(packageName: String, minutes: Int?) {
        if (packageName in _state.value.essentials) return
        viewModelScope.launch {
            limitStore.setLimit(packageName, minutes)
            if (limitStore.snapshot.first().limits.isNotEmpty()) watchIfNeeded()
        }
        showBoard()
    }

    fun setExtendMinutes(minutes: Int) {
        viewModelScope.launch { limitStore.setExtendMinutes(minutes) }
    }

    /** Pins a Time left tile for a limited app. */
    fun addTimeLeft(app: AppInfo) {
        if (!canAddTile()) return
        val color = _state.value.tiles.size % tileColorCount()
        updateTiles { it + Tile.timeLeft(app.id, color) }
        showBoard()
    }

    /** Adds a tile that shows the unread count for [app]'s notifications. */
    fun addUnread(app: AppInfo) {
        if (!canAddTile()) return
        val color = _state.value.tiles.size % tileColorCount()
        updateTiles { it + Tile.unread(app.packageName, color) }
        showBoard()
    }

    private fun refreshPhone() {
        val granted = callLog.hasPermission()
        if (!granted) {
            missedJob?.cancel()
            missedJob = null
            _state.update { it.copy(live = it.live.copy(phone = PhoneInfo())) }
            return
        }
        _state.update { it.copy(live = it.live.copy(phone = it.live.phone.copy(permissionGranted = true))) }
        if (missedJob == null) {
            missedJob = viewModelScope.launch {
                callLog.missedCalls().collect { summary ->
                    _state.update { it.copy(live = it.live.copy(phone = it.live.phone.copy(missed = summary))) }
                }
            }
        }
    }

    /**
     * Unread texts: the notifications of the phone's messaging apps (the default SMS app, and any
     * app that handles the messaging intent). Computed from the notification counts, so it updates
     * as soon as the messaging app posts or clears a notification.
     */
    private fun refreshMessages() {
        _state.update { s ->
            val packages = s.infoTilePackages[TileKind.MESSAGES].orEmpty()
            val counts = s.live.notifications.counts
            val unread = unreadFor(packages, counts)
            s.copy(
                live = s.live.copy(
                    messages = MessagesInfo(
                        permissionGranted = s.live.notifications.permissionGranted,
                        unread = unread,
                    ),
                ),
            )
        }
    }

    private fun refreshCalendar() {
        if (!calendar.hasPermission()) {
            calendarJob?.cancel()
            calendarJob = null
            _state.update { it.copy(live = it.live.copy(calendar = CalendarInfo())) }
            return
        }
        _state.update { it.copy(live = it.live.copy(calendar = it.live.calendar.copy(permissionGranted = true))) }
        if (calendarJob == null) {
            calendarJob = viewModelScope.launch {
                calendar.nextEvent().collect { next ->
                    _state.update {
                        it.copy(live = it.live.copy(calendar = CalendarInfo(true, checked = true, next = next)))
                    }
                }
            }
        }
    }

    // ---- Navigation ----------------------------------------------------------------------

    fun openAllApps() = _state.update { it.copy(screen = Screen.ALL_APPS, query = "") }

    fun openAddTile() = _state.update { it.copy(screen = Screen.ADD_TILE, message = null) }

    fun openSettings() = _state.update { it.copy(screen = Screen.SETTINGS) }

    fun openSetup() = _state.update { it.copy(screen = Screen.SETUP) }

    /** Leaves setup for good. It can be opened again from Settings. */
    fun finishSetup() {
        saveSettings { it.copy(setupDone = true) }
        showBoard()
    }

    /** Back to the tile board. Keeps edit mode, so returning from Add or Settings stays in edit. */
    fun showBoard() = _state.update {
        it.copy(screen = Screen.HOME, query = "", message = null)
    }

    /**
     * Pressing Home, or launching an app, leaves edit mode too.
     * First-run setup stays open, because Android sends Home again right after starting the launcher.
     * Back and Done still leave it.
     */
    fun goHome() {
        exitEditing()
        val state = _state.value
        if (state.screen == Screen.SETUP && !state.settings.setupDone) return
        showBoard()
    }

    fun onQueryChange(query: String) = _state.update { it.copy(query = query) }

    /** Starts [app] and returns to the board. */
    fun launch(app: AppInfo) {
        if (!repository.launch(app)) {
            Toast.makeText(getApplication(), "Could not open ${app.label}", Toast.LENGTH_SHORT).show()
        }
        goHome()
    }

    // ---- Edit mode -----------------------------------------------------------------------

    fun startEditing(tileId: String) =
        _state.update { it.copy(editing = true, selectedTileId = tileId) }

    /** Edit mode with nothing selected. Long-pressing blank space does this, so an empty board can still be edited. */
    fun startEditingBoard() = _state.update { it.copy(editing = true, selectedTileId = null) }

    fun exitEditing() = _state.update { it.copy(editing = false, selectedTileId = null) }

    /** Tapping a tile in edit mode selects it. Tapping the selected tile again clears the selection. */
    fun toggleSelection(tileId: String) = _state.update {
        it.copy(selectedTileId = if (it.selectedTileId == tileId) null else tileId)
    }

    fun cycleSize(tileId: String) = updateTiles { list ->
        list.map { tile ->
            if (tile.id == tileId) tile.copy(size = tile.size.next(tile.allowedSizes)) else tile
        }
    }

    fun cycleColor(tileId: String) = updateTiles { list ->
        list.map { tile ->
            if (tile.id == tileId) {
                tile.copy(colorIndex = (tile.colorIndex + 1) % tileColorCount())
            } else tile
        }
    }

    fun removeTile(tileId: String) {
        _state.update { it.copy(selectedTileId = null) }
        updateTiles { list -> list.filterNot { it.id == tileId } }
    }

    /** Moves [fromId] to the position of [toId] in the full tile list. */
    fun moveTile(fromId: String, toId: String) = updateTiles { list ->
        val from = list.indexOfFirst { it.id == fromId }
        val to = list.indexOfFirst { it.id == toId }
        if (from < 0 || to < 0 || from == to) list else list.moved(from, to)
    }

    // ---- Adding tiles --------------------------------------------------------------------

    fun addApp(app: AppInfo) {
        if (!canAddTile()) return
        val color = _state.value.tiles.size % tileColorCount()
        updateTiles { it + Tile.app(app.id, color) }
        showBoard()
    }

    fun addInfo(kind: TileKind) {
        if (!canAddTile()) return
        val color = _state.value.tiles.size % tileColorCount()
        updateTiles { it + Tile.info(kind, color) }
        showBoard()
    }

    /** Reads the contact returned by the system picker and pins it. */
    fun addPickedPerson(uri: Uri) {
        viewModelScope.launch {
            val person = contacts.readPicked(uri)
            if (person == null) {
                _state.update { it.copy(message = "That contact has no phone number.") }
            } else {
                addPerson(person)
            }
        }
    }

    private fun addPerson(person: PickedPerson) {
        val id = Tile.person(person.name, person.number, 0).id
        if (_state.value.tiles.any { it.id == id }) {
            _state.update { it.copy(message = "${person.name} is already on the board.") }
            return
        }
        if (!canAddTile()) return
        val color = _state.value.tiles.size % tileColorCount()
        updateTiles { it + Tile.person(person.name, person.number, color) }
        showBoard()
    }

    /** False and sets a message when the tile limit is reached. */
    private fun canAddTile(): Boolean {
        val state = _state.value
        if (state.tiles.size < state.settings.tileLimit) return true
        _state.update {
            it.copy(
                message = "Tile limit is ${state.settings.tileLimit}. " +
                    "Remove a tile or raise the limit in Settings.",
            )
        }
        return false
    }

    // ---- Settings ------------------------------------------------------------------------

    fun setDarkTheme(enabled: Boolean) = saveSettings { it.copy(darkTheme = enabled) }

    fun setGrayscale(enabled: Boolean) = saveSettings { it.copy(grayscale = enabled) }

    fun setTileLimit(limit: Int) = saveSettings {
        it.copy(tileLimit = limit.coerceIn(Settings.MIN_TILE_LIMIT, Settings.MAX_TILE_LIMIT))
    }

    fun setColumns(columns: Int) = saveSettings {
        it.copy(columns = columns.coerceIn(Settings.MIN_COLUMNS, Settings.MAX_COLUMNS))
    }

    fun setIconStyle(style: IconStyle) = saveSettings { it.copy(iconStyle = style) }

    fun setTextPercent(percent: Int) = saveSettings {
        it.copy(textPercent = percent.coerceIn(Settings.MIN_TEXT_PERCENT, Settings.MAX_TEXT_PERCENT))
    }

    private fun saveSettings(change: (Settings) -> Settings) {
        val updated = change(_state.value.settings)
        _state.update { it.copy(settings = updated) }
        viewModelScope.launch { store.saveSettings(updated) }
    }

    // ---- Helpers -------------------------------------------------------------------------

    /** Applies [change] to the tile list, updates state, and saves it. */
    private fun updateTiles(change: (List<Tile>) -> List<Tile>) {
        val updated = change(_state.value.tiles)
        _state.update { it.copy(tiles = updated) }
        viewModelScope.launch { store.saveTiles(updated) }
    }

    fun dismissMessage() = _state.update { it.copy(message = null) }
}
