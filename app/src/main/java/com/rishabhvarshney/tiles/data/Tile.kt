package com.rishabhvarshney.tiles.data

/**
 * What a tile shows.
 * APP opens an app. PERSON dials a contact. The rest are info tiles that show live or basic data.
 */
enum class TileKind { APP, TIME, DATE, ALARM, PHONE, MESSAGES, CALENDAR, BATTERY, PERSON, TIME_LEFT, SCREEN_TIME, UNREAD, LOCK }

/** Tile footprint on the 4-column grid. */
enum class TileSize(val cols: Int, val rows: Int) {
    SMALL(1, 1),
    WIDE(2, 1),
    LARGE(2, 2);

    /** Next size in [allowed], wrapping around. Falls back to the first allowed size. */
    fun next(allowed: List<TileSize>): TileSize {
        val index = allowed.indexOf(this)
        return if (index < 0) allowed.first() else allowed[(index + 1) % allowed.size]
    }
}

/**
 * One tile on the home screen.
 * [id] is the component name for APP tiles, "info:KIND" for info tiles, "person:NUMBER" for people.
 * [label] and [number] are only used by PERSON tiles: the contact's name and the number to dial.
 */
data class Tile(
    val id: String,
    val kind: TileKind,
    val componentName: String?,
    val size: TileSize,
    val colorIndex: Int,
    val label: String? = null,
    val number: String? = null,
) {
    /** Sizes this tile can take. The time needs a wide tile, so it is never small. */
    val allowedSizes: List<TileSize>
        get() = when (kind) {
            TileKind.APP -> listOf(TileSize.SMALL, TileSize.WIDE, TileSize.LARGE)
            TileKind.TIME -> listOf(TileSize.WIDE)
            TileKind.DATE, TileKind.ALARM, TileKind.PHONE, TileKind.MESSAGES,
            TileKind.CALENDAR, TileKind.BATTERY, TileKind.PERSON, TileKind.TIME_LEFT, TileKind.SCREEN_TIME,
            TileKind.UNREAD, TileKind.LOCK -> listOf(TileSize.SMALL, TileSize.WIDE)
        }

    companion object {
        fun app(componentName: String, colorIndex: Int) = Tile(
            id = componentName,
            kind = TileKind.APP,
            componentName = componentName,
            size = TileSize.SMALL,
            colorIndex = colorIndex,
        )

        fun info(kind: TileKind, colorIndex: Int) = Tile(
            id = "info:${kind.name}",
            kind = kind,
            componentName = null,
            size = when (kind) {
                TileKind.ALARM, TileKind.BATTERY, TileKind.LOCK -> TileSize.SMALL
                else -> TileSize.WIDE
            },
            colorIndex = colorIndex,
        )

        /** How much of an app's daily limit is left. Points at a limited app, like an APP tile. */
        fun timeLeft(componentName: String, colorIndex: Int) = Tile(
            id = "timeleft:$componentName",
            kind = TileKind.TIME_LEFT,
            componentName = componentName,
            size = TileSize.SMALL,
            colorIndex = colorIndex,
        )

        /**
         * Unread count for one app, from its notifications. Like a TIME_LEFT tile, it stores the
         * app's package name in [componentName]. One tile per app.
         */
        fun unread(packageName: String, colorIndex: Int) = Tile(
            id = "unread:$packageName",
            kind = TileKind.UNREAD,
            componentName = packageName,
            size = TileSize.WIDE,
            colorIndex = colorIndex,
        )

        /** A pinned contact. One tile per number, so the same person cannot be pinned twice. */
        fun person(name: String, number: String, colorIndex: Int) = Tile(
            id = "person:$number",
            kind = TileKind.PERSON,
            componentName = null,
            size = TileSize.SMALL,
            colorIndex = colorIndex,
            label = name,
            number = number,
        )
    }
}

/** Mono: a white single-colour glyph. Colour: the app's own icon. */
enum class IconStyle { MONO, COLOUR }

data class Settings(
    val darkTheme: Boolean = true,
    val grayscale: Boolean = false,
    val tileLimit: Int = DEFAULT_TILE_LIMIT,
    /** Grid columns. Fewer columns means bigger tiles: 4 is Small, 3 Medium, 2 Large. */
    val columns: Int = DEFAULT_COLUMNS,
    /** Size of the text and icons inside tiles, in percent. 100 is the normal size. */
    val textPercent: Int = DEFAULT_TEXT_PERCENT,
    /** How app icons look on tiles. */
    val iconStyle: IconStyle = IconStyle.MONO,
    /** False until the user leaves the setup screen with Done. Setup opens on start until then. */
    val setupDone: Boolean = false,
) {
    /** [textPercent] as a multiplier. */
    val textScale: Float
        get() = textPercent / 100f

    companion object {
        const val DEFAULT_TEXT_PERCENT = 100
        const val MIN_TEXT_PERCENT = 100
        const val MAX_TEXT_PERCENT = 200
        const val DEFAULT_COLUMNS = 3
        const val MIN_COLUMNS = 2
        const val MAX_COLUMNS = 4
        const val DEFAULT_TILE_LIMIT = 12
        const val MIN_TILE_LIMIT = 4
        const val MAX_TILE_LIMIT = 24
    }
}
