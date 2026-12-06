package com.rishabhvarshney.tiles.launcher

import android.content.ComponentName
import android.os.UserHandle
import androidx.compose.ui.graphics.ImageBitmap

/** A launchable app as seen by the launcher. */
data class AppInfo(
    val label: String,
    val packageName: String,
    val componentName: ComponentName,
    val user: UserHandle,
    val icon: ImageBitmap?,
    /** White single-colour glyph for tiles, or null if the app has no usable one. See [monochromeGlyph]. */
    val monoIcon: ImageBitmap? = null,
) {
    /** Matches [com.rishabhvarshney.tiles.data.Tile.componentName] for app tiles. */
    val id: String get() = componentName.flattenToString()
}
