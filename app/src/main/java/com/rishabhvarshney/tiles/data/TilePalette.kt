package com.rishabhvarshney.tiles.data

/**
 * Flat tile colours as ARGB. Index 0 is the neutral dark grey from the spec.
 * UI code turns these into Compose colours, so this file stays free of UI types.
 */
val TILE_COLORS_ARGB: LongArray = longArrayOf(
    0xFF3A3A3AL, // charcoal (default)
    0xFF1E5BC6L, // cobalt
    0xFF008B8BL, // teal
    0xFF3B8A2EL, // green
    0xFFD35F12L, // orange
    0xFFA21CAFL, // magenta
    0xFFB3261EL, // red
    0xFF4A5A6AL, // slate
)

fun tileColorCount(): Int = TILE_COLORS_ARGB.size
