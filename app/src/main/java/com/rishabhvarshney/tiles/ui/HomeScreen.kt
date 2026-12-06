package com.rishabhvarshney.tiles.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rishabhvarshney.tiles.data.Tile
import com.rishabhvarshney.tiles.data.TileKind
import com.rishabhvarshney.tiles.data.layoutTiles
import com.rishabhvarshney.tiles.data.rowHeightDp
import com.rishabhvarshney.tiles.ui.tiles.TileBoard
import com.rishabhvarshney.tiles.ui.tiles.rememberMinuteClock

private const val PADDING_DP = 16f
private const val GAP_DP = 4f
private const val SWIPE_THRESHOLD_PX = 200f
private const val PULL_THRESHOLD_PX = 150f

/**
 * Sees the downward drag the board could not use, because it is at the top or too short to scroll,
 * and calls [onPull] once per gesture when it is long enough.
 */
private class PullDownConnection(
    private val enabled: Boolean,
    private val onPull: () -> Unit,
) : NestedScrollConnection {
    private var pulled = 0f
    private var fired = false

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (!enabled || source != NestedScrollSource.UserInput) return Offset.Zero
        if (available.y > 0f) pulled += available.y else if (available.y < 0f) pulled = 0f
        if (!fired && pulled > PULL_THRESHOLD_PX) {
            fired = true
            onPull()
        }
        return Offset.Zero
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        pulled = 0f
        fired = false
        return Velocity.Zero
    }
}

/**
 * The home screen: a tile grid with a small toolbar above and below.
 * Swipe left to open All Apps. Edit mode turns off scrolling and swiping so drags are reliable.
 */
@Composable
fun HomeScreen(
    state: LauncherUiState,
    vm: LauncherViewModel,
    onSetDefaultHome: () -> Unit,
    onTileTap: (Tile) -> Unit,
    onPullDown: () -> Unit,
) {
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.toFloat()
    val columns = state.settings.columns
    val cellDp = (screenWidthDp - 2 * PADDING_DP - (columns - 1) * GAP_DP) / columns
    val now = rememberMinuteClock()
    val layout = remember(state.visibleTiles, columns) { layoutTiles(state.visibleTiles, columns) }
    val appsById = remember(state.apps) { state.apps.associateBy { it.id } }
    val infoApps = remember(state.apps, state.infoTilePackages) { state.infoTileApps }
    val editing = state.editing
    val selectedId = state.selectedTileId

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = PADDING_DP.dp, vertical = 8.dp),
    ) {
        TopBar(
            editing = editing,
            isDefaultHome = state.isDefaultHome,
            onSetDefaultHome = onSetDefaultHome,
            onDone = vm::exitEditing,
            onAdd = vm::openAddTile,
            onSettings = vm::openSettings,
        )

        // The space left for the board. A short board stretches its rows to fill it.
        // Dragging down when the board is already at the top (or too short to scroll) opens notifications.
        val pullDown = remember(editing) { PullDownConnection(enabled = !editing, onPull = onPullDown) }
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth().nestedScroll(pullDown)) {
            val rowDp = rowHeightDp(cellDp, GAP_DP, layout.rowCount, maxHeight.value)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState(), enabled = !editing)
                    // Long-press on blank space starts editing, so an empty board can still add tiles.
                    // A tile takes its own long-press first, so this only sees the empty parts.
                    .pointerInput(editing) {
                        if (!editing) detectTapGestures(onLongPress = { vm.startEditingBoard() })
                    }
                    .pointerInput(editing) {
                        if (!editing) {
                            var totalDrag = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { totalDrag = 0f },
                                onDragEnd = { if (totalDrag < -SWIPE_THRESHOLD_PX) vm.openAllApps() },
                                onHorizontalDrag = { _, dragAmount -> totalDrag += dragAmount },
                            )
                        }
                    },
            ) {
                TileBoard(
                    layout = layout,
                    apps = appsById,
                    infoApps = infoApps,
                    settings = state.settings,
                    editing = editing,
                    selectedId = selectedId,
                    now = now,
                    live = state.live,
                    limits = state.limits,
                    cell = cellDp.dp,
                    cellHeight = rowDp.dp,
                    gap = GAP_DP.dp,
                    onLaunch = vm::launch,
                    onTileTap = onTileTap,
                    onStartEditing = vm::startEditing,
                    onToggleSelection = vm::toggleSelection,
                    onMove = vm::moveTile,
                )
            }
        }

        BottomBar(
            editing = editing,
            hasSelection = selectedId != null,
            selectedIsApp = state.tiles.firstOrNull { it.id == selectedId }?.kind == TileKind.APP,
            onSize = { selectedId?.let(vm::cycleSize) },
            onColor = { selectedId?.let(vm::cycleColor) },
            onLimit = { selectedId?.let(vm::openAppLimit) },
            onRemove = { selectedId?.let(vm::removeTile) },
        )
    }
}

@Composable
private fun TopBar(
    editing: Boolean,
    isDefaultHome: Boolean,
    onSetDefaultHome: () -> Unit,
    onDone: () -> Unit,
    onAdd: () -> Unit,
    onSettings: () -> Unit,
) {
    if (editing) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(onClick = onDone) { Text("Done", fontWeight = FontWeight.Medium) }
            Row {
                TextButton(onClick = onAdd) { Text("Add", fontWeight = FontWeight.Medium) }
                TextButton(onClick = onSettings) { Text("Settings", fontWeight = FontWeight.Medium) }
            }
        }
    } else if (!isDefaultHome) {
        Text(
            text = "Set Tiles as your home app",
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onSetDefaultHome)
                .padding(vertical = 12.dp),
        )
    }
}

@Composable
private fun BottomBar(
    editing: Boolean,
    hasSelection: Boolean,
    selectedIsApp: Boolean,
    onSize: () -> Unit,
    onColor: () -> Unit,
    onLimit: () -> Unit,
    onRemove: () -> Unit,
) {
    when {
        editing && hasSelection -> Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            TextButton(onClick = onSize) { Text("Size") }
            TextButton(onClick = onColor) { Text("Colour") }
            // Only apps have a daily limit. Info tiles do not.
            if (selectedIsApp) TextButton(onClick = onLimit) { Text("Limit") }
            TextButton(onClick = onRemove) { Text("Remove") }
        }

        editing -> Text(
            text = "Tap a tile to select it. Drag to move. Tap Done when finished.",
            fontSize = 13.sp,
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        )

        else -> Text(
            text = "Swipe left for apps. Long-press to edit.",
            fontSize = 13.sp,
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        )
    }
}
