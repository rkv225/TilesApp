package com.rishabhvarshney.tiles.ui.tiles

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.rishabhvarshney.tiles.data.IconStyle
import com.rishabhvarshney.tiles.data.Placement
import com.rishabhvarshney.tiles.data.Settings
import com.rishabhvarshney.tiles.data.Tile
import com.rishabhvarshney.tiles.data.TileKind
import com.rishabhvarshney.tiles.data.TileLayout
import com.rishabhvarshney.tiles.data.TileSize
import com.rishabhvarshney.tiles.launcher.AppInfo
import com.rishabhvarshney.tiles.R
import com.rishabhvarshney.tiles.launcher.InfoTileApps
import com.rishabhvarshney.tiles.launcher.LiveInfo
import com.rishabhvarshney.tiles.launcher.hasContent
import com.rishabhvarshney.tiles.limits.LimitsSnapshot
import com.rishabhvarshney.tiles.limits.limitKey
import com.rishabhvarshney.tiles.ui.theme.tileBackground
import kotlin.math.hypot

/**
 * The Metro-style tile grid. Tiles are placed by [layout] and do not move on their own.
 *
 * Normal mode: tap an app tile to open it, long-press any tile to enter edit mode.
 * Edit mode: tap to select, drag to reorder. The selected tile's actions appear in the toolbar.
 *
 * [cell] is the width of one grid cell and [cellHeight] its height, so a short board can stretch
 * to fill the screen. [gap] is the space between cells. All are in dp so the board is laid out
 * without measuring it first.
 */
@Composable
fun TileBoard(
    layout: TileLayout,
    apps: Map<String, AppInfo>,
    infoApps: Map<TileKind, AppInfo>,
    settings: Settings,
    editing: Boolean,
    selectedId: String?,
    now: Long,
    live: LiveInfo,
    limits: LimitsSnapshot,
    cell: Dp,
    cellHeight: Dp,
    gap: Dp,
    onLaunch: (AppInfo) -> Unit,
    onTileTap: (Tile) -> Unit,
    onStartEditing: (String) -> Unit,
    onToggleSelection: (String) -> Unit,
    onMove: (fromId: String, toId: String) -> Unit,
) {
    val density = LocalDensity.current.density
    val currentLayout by rememberUpdatedState(layout)
    val currentLive by rememberUpdatedState(live)

    // Drag state, in dp relative to the tile's home position.
    var dragId by remember { mutableStateOf<String?>(null) }
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }

    val cellF = cell.value
    val cellHF = cellHeight.value
    val gapF = gap.value
    val stepX = cellF + gapF
    val stepY = cellHF + gapF

    fun originX(p: Placement) = p.col * stepX
    fun originY(p: Placement) = p.row * stepY
    fun widthOf(p: Placement) = p.tile.size.cols * cellF + (p.tile.size.cols - 1) * gapF
    fun heightOf(p: Placement) = p.tile.size.rows * cellHF + (p.tile.size.rows - 1) * gapF

    fun finishDrag() {
        val id = dragId
        if (id != null) {
            val placements = currentLayout.placements
            val me = placements.firstOrNull { it.tile.id == id }
            if (me != null) {
                val cx = originX(me) + dragX + widthOf(me) / 2
                val cy = originY(me) + dragY + heightOf(me) / 2
                val target = placements
                    .filter { it.tile.id != id }
                    .minByOrNull { p ->
                        hypot(
                            (originX(p) + widthOf(p) / 2 - cx).toDouble(),
                            (originY(p) + heightOf(p) / 2 - cy).toDouble(),
                        )
                    }
                if (target != null) onMove(id, target.tile.id)
            }
        }
        dragId = null
        dragX = 0f
        dragY = 0f
    }

    val boardHeight =
        if (layout.rowCount == 0) 0.dp else cellHeight * layout.rowCount + gap * (layout.rowCount - 1)

    Box(modifier = Modifier.fillMaxWidth().height(boardHeight)) {
        layout.placements.forEach { placement ->
            key(placement.tile.id) {
                val dragging = dragId == placement.tile.id
                val x = originX(placement) + if (dragging) dragX else 0f
                val y = originY(placement) + if (dragging) dragY else 0f

                Box(
                    modifier = Modifier
                        .offset(x = x.dp, y = y.dp)
                        .size(widthOf(placement).dp, heightOf(placement).dp)
                        .zIndex(if (dragging) 1f else 0f)
                        .pointerInput(placement.tile.id, editing) {
                            if (editing) {
                                detectDragGestures(
                                    onDragStart = {
                                        dragId = placement.tile.id
                                        dragX = 0f
                                        dragY = 0f
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragX += amount.x / density
                                        dragY += amount.y / density
                                    },
                                    onDragEnd = { finishDrag() },
                                    onDragCancel = { finishDrag() },
                                )
                            }
                        }
                        .pointerInput(placement.tile.id, editing) {
                            detectTapGestures(
                                onTap = {
                                    if (editing) {
                                        onToggleSelection(placement.tile.id)
                                    } else if (placement.tile.kind == TileKind.APP ||
                                        placement.tile.kind == TileKind.TIME_LEFT ||
                                        (placement.tile.kind == TileKind.UNREAD &&
                                            currentLive.notifications.permissionGranted)
                                    ) {
                                        placement.tile.appIn(apps)?.let(onLaunch)
                                    } else {
                                        onTileTap(placement.tile)
                                    }
                                },
                                onLongPress = {
                                    if (!editing) onStartEditing(placement.tile.id)
                                },
                            )
                        },
                ) {
                    TileFace(
                        tile = placement.tile,
                        app = placement.tile.appIn(apps) ?: infoApps[placement.tile.kind],
                        settings = settings,
                        now = now,
                        live = live,
                        limits = limits,
                        selected = editing && selectedId == placement.tile.id,
                    )
                }
            }
        }
    }
}

@Composable
private fun TileFace(
    tile: Tile,
    app: AppInfo?,
    settings: Settings,
    now: Long,
    live: LiveInfo,
    limits: LimitsSnapshot,
    selected: Boolean,
) {
    val background = tileBackground(tile.colorIndex, settings.grayscale)
    // The selection ring uses the theme's foreground, so it shows on both light and dark.
    val ringColor = MaterialTheme.colorScheme.onBackground
    val borderModifier = if (selected) Modifier.border(3.dp, ringColor) else Modifier

    // Limit state for app tiles, and the Time left tile, read from the same snapshot.
    val remainingMs = tile.componentName?.let { limits.remainingMs(limitKey(it)) }
    val allowanceMs = tile.componentName?.let { limits.allowanceMs(limitKey(it)) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .then(borderModifier),
    ) {
        // Scaling the font scale here makes every sp size inside the tile bigger, so the info
        // tiles need no changes. Icons are scaled by hand in AppTileContent.
        val density = LocalDensity.current
        val scaledDensity = Density(density.density, density.fontScale * settings.textScale)
        CompositionLocalProvider(LocalDensity provides scaledDensity) {
            Box(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                when (tile.kind) {
                    TileKind.APP -> if (app != null) AppTileContent(app, app.label, tile.size, settings)
                    TileKind.TIME_LEFT -> TimeLeftContent(
                        appName = app?.label.orEmpty(),
                        remainingMs = remainingMs,
                        wide = tile.size != TileSize.SMALL,
                    )
                TileKind.PERSON -> PersonTileContent(
                    name = tile.label.orEmpty(),
                    wide = tile.size != TileSize.SMALL,
                )
                TileKind.UNREAD -> NewsTileContent(
                    title = app?.label ?: tile.componentName.orEmpty(),
                    app = app,
                    hasNews = live.hasContent(tile),
                    size = tile.size,
                    settings = settings,
                ) {
                    UnreadTileContent(
                        appName = app?.label ?: tile.componentName.orEmpty(),
                        count = tile.componentName?.let { live.notifications.counts[it] } ?: 0,
                        permissionGranted = live.notifications.permissionGranted,
                        wide = tile.size != TileSize.SMALL,
                    )
                }
                TileKind.LOCK -> LockTileContent(enabled = live.lockEnabled, size = tile.size)
                TileKind.PHONE, TileKind.MESSAGES, TileKind.CALENDAR, TileKind.ALARM -> NewsTileContent(
                    title = InfoTileApps.title(tile.kind).orEmpty(),
                    app = app,
                    hasNews = live.hasContent(tile),
                    size = tile.size,
                    settings = settings,
                ) {
                    InfoTileContent(
                        kind = tile.kind,
                        now = now,
                        wide = tile.size != TileSize.SMALL,
                        live = live,
                    )
                }
                    else -> InfoTileContent(
                        kind = tile.kind,
                        now = now,
                        wide = tile.size != TileSize.SMALL,
                        live = live,
                    )
                }
            }
        }
        if (tile.kind == TileKind.APP) {
            LimitMarks(remainingMs = remainingMs, allowanceMs = allowanceMs)
        }
    }
}

/**
 * A thin bar along the bottom edge shows how much of today's limit is left.
 * When the time is used up, the whole tile is dimmed.
 */
@Composable
private fun BoxScope.LimitMarks(remainingMs: Long?, allowanceMs: Long?) {
    if (remainingMs == null || allowanceMs == null || allowanceMs <= 0L) return
    if (remainingMs <= 0L) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)))
    }
    val fraction = (remainingMs.toFloat() / allowanceMs).coerceIn(0f, 1f)
    if (fraction > 0f) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(fraction)
                .height(4.dp)
                .background(Color.White),
        )
    }
}

/**
 * The app a tile is about. APP and TIME_LEFT tiles store the component name. UNREAD tiles store
 * the package name, so they are matched by package.
 */
private fun Tile.appIn(apps: Map<String, AppInfo>): AppInfo? = when (kind) {
    TileKind.UNREAD -> apps.values.firstOrNull { it.packageName == componentName }
    else -> componentName?.let { apps[it] }
}

/** How much of the space above the label the icon fills. */
private const val ICON_FRACTION = 0.8f

private val GREY_FILTER = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/**
 * A tile that reports news: Phone, Messages, Calendar, Alarm or an unread count. With nothing to
 * report it looks like an app tile: the app's icon and a title. With news, [news] shows the detail
 * and the icon moves to the corner.
 */
@Composable
private fun NewsTileContent(
    title: String,
    app: AppInfo?,
    hasNews: Boolean,
    size: TileSize,
    settings: Settings,
    news: @Composable () -> Unit,
) {
    if (!hasNews) {
        AppTileContent(app = app, label = title, size = size, settings = settings)
        return
    }
    Box(modifier = Modifier.fillMaxSize()) {
        news()
        if (app != null) {
            AppGlyph(
                app = app,
                settings = settings,
                modifier = Modifier.align(Alignment.BottomEnd).size(CORNER_ICON_DP.dp * settings.textScale),
            )
        }
    }
}

/** Padlock and "Lock". Until the lock permission is on, the title says so, and the first tap asks for it. */
@Composable
private fun LockTileContent(enabled: Boolean, size: TileSize) {
    Column(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_tile_lock),
                contentDescription = null,
                modifier = Modifier.size(minOf(maxWidth, maxHeight) * ICON_FRACTION),
            )
        }
        Text(
            text = if (enabled) "Lock" else "Lock: tap to allow",
            fontSize = if (size != TileSize.SMALL) 16.sp else 12.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Size of the icon in the corner of a tile that is showing news. */
private const val CORNER_ICON_DP = 28

@Composable
private fun AppTileContent(app: AppInfo?, label: String, size: TileSize, settings: Settings) {
    val large = size != TileSize.SMALL
    Column(modifier = Modifier.fillMaxSize()) {
        // The icon sits in the middle of the space above the label, and grows with the tile.
        BoxWithConstraints(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            if (app != null) {
                AppGlyph(app, settings, Modifier.size(minOf(maxWidth, maxHeight) * ICON_FRACTION))
            }
        }
        Text(
            text = label,
            fontSize = if (large) 16.sp else 12.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * The app's icon. Mono: a white glyph keeps the Metro look, and an app without a usable glyph gets
 * its icon in grey. Colour: the app's own icon, greyed only in grayscale mode.
 */
@Composable
private fun AppGlyph(app: AppInfo, settings: Settings, modifier: Modifier) {
    val mono = settings.iconStyle == IconStyle.MONO
    val glyph = if (mono) app.monoIcon else null
    val image = glyph ?: app.icon
    val greyed = glyph == null && (mono || settings.grayscale)
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = null,
            colorFilter = if (greyed) GREY_FILTER else null,
            modifier = modifier,
        )
    }
}
