package com.rishabhvarshney.tiles.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import com.rishabhvarshney.tiles.data.TILE_COLORS_ARGB

/** Dark is AMOLED black with white text. Light is white with black text. */
@Composable
fun TilesTheme(darkTheme: Boolean, innerContent: @Composable () -> Unit) {
    val scheme = if (darkTheme) {
        darkColorScheme(
            background = Color.Black,
            surface = Color.Black,
            onBackground = Color.White,
            onSurface = Color.White,
            primary = Color.White,
            onPrimary = Color.Black,
        )
    } else {
        lightColorScheme(
            background = Color.White,
            surface = Color.White,
            onBackground = Color.Black,
            onSurface = Color.Black,
            primary = Color.Black,
            onPrimary = Color.White,
        )
    }
    MaterialTheme(colorScheme = scheme) {
        // Text outside a Surface defaults to black, so set the foreground colour explicitly.
        CompositionLocalProvider(
            LocalContentColor provides scheme.onBackground,
            content = innerContent,
        )
    }
}

/** Tile background colour. Grayscale mode turns it into a neutral grey of equal brightness. */
fun tileBackground(colorIndex: Int, grayscale: Boolean): Color {
    val argb = TILE_COLORS_ARGB[colorIndex.mod(TILE_COLORS_ARGB.size)]
    val base = Color(argb.toInt())
    if (!grayscale) return base
    val gray = 0.3f * base.red + 0.59f * base.green + 0.11f * base.blue
    return Color(gray, gray, gray)
}
