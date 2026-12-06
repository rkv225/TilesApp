package com.rishabhvarshney.tiles.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/** Pixels more opaque than this (0 to 255) count as part of the glyph. */
private const val SOLID_ALPHA = 32

/** Pixels less opaque than this are removed. Anti-aliased edges are well above it. */
private const val FAINT_ALPHA = 110

/** A glyph that covers more of the icon than this is a filled block, not a symbol. */
private const val MAX_COVERAGE = 0.85f

/**
 * A white, single-colour version of an app icon, for the Metro look.
 *
 * Uses the icon's monochrome layer (Android 13 and up) when the app has one, and otherwise the
 * foreground layer, which is usually the logo on a transparent background. Returns null when
 * there is no usable glyph, for example a legacy icon or a foreground that fills the whole
 * square. The caller then falls back to the normal icon.
 */
fun monochromeGlyph(icon: Drawable, sizePx: Int): ImageBitmap? {
    if (icon !is AdaptiveIconDrawable) return null
    val layer = (if (Build.VERSION.SDK_INT >= 33) icon.monochrome else null) ?: icon.foreground ?: return null

    // Copy the layer so tinting it does not change the app's own icon.
    val glyph = (layer.constantState?.newDrawable() ?: return null).mutate()
    glyph.setTint(Color.WHITE)

    // Adaptive layers are 108dp but only the middle 72dp shows. Draw 1.5 times larger, so the
    // visible part fills the bitmap.
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val inset = (sizePx * 0.25f).toInt()
    glyph.setBounds(-inset, -inset, sizePx + inset, sizePx + inset)
    glyph.draw(Canvas(bitmap))

    // Drop faint pixels, such as the soft shadow some foregrounds include. Left in, the tint
    // would turn them into a white haze around the glyph.
    val pixels = IntArray(sizePx * sizePx)
    bitmap.getPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
    for (i in pixels.indices) {
        if ((pixels[i] ushr 24) < FAINT_ALPHA) pixels[i] = Color.TRANSPARENT
    }
    bitmap.setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)

    val coverage = pixels.count { (it ushr 24) > SOLID_ALPHA }.toFloat() / pixels.size
    return if (coverage == 0f || coverage > MAX_COVERAGE) null else bitmap.asImageBitmap()
}
