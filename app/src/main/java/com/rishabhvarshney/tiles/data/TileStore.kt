package com.rishabhvarshney.tiles.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.rishabhvarshney.tiles.launcher.GMAIL_PACKAGE
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

private val Context.tilesDataStore by preferencesDataStore(name = "tiles")

/** The kind name the Gmail tile was saved under, before it became an unread tile. */
private const val LEGACY_GMAIL_KIND = "GMAIL"

/**
 * Saves the tile layout and settings in DataStore.
 * The layout is stored as one JSON string.
 */
class TileStore(private val context: Context) {

    private val layoutKey = stringPreferencesKey("layout_json")
    private val darkKey = booleanPreferencesKey("dark_theme")
    private val grayscaleKey = booleanPreferencesKey("grayscale")
    private val tileLimitKey = intPreferencesKey("tile_limit")
    private val columnsKey = intPreferencesKey("columns")
    private val textPercentKey = intPreferencesKey("text_percent")
    private val iconStyleKey = stringPreferencesKey("icon_style")
    private val setupDoneKey = booleanPreferencesKey("setup_done")

    private val data = context.tilesDataStore.data

    val tiles: Flow<List<Tile>> = data.map { prefs ->
        prefs[layoutKey]?.let { decodeTiles(it) } ?: defaultTiles()
    }

    val settings: Flow<Settings> = data.map { prefs ->
        Settings(
            darkTheme = prefs[darkKey] ?: true,
            grayscale = prefs[grayscaleKey] ?: false,
            tileLimit = (prefs[tileLimitKey] ?: Settings.DEFAULT_TILE_LIMIT)
                .coerceIn(Settings.MIN_TILE_LIMIT, Settings.MAX_TILE_LIMIT),
            columns = (prefs[columnsKey] ?: Settings.DEFAULT_COLUMNS)
                .coerceIn(Settings.MIN_COLUMNS, Settings.MAX_COLUMNS),
            textPercent = (prefs[textPercentKey] ?: Settings.DEFAULT_TEXT_PERCENT)
                .coerceIn(Settings.MIN_TEXT_PERCENT, Settings.MAX_TEXT_PERCENT),
            iconStyle = prefs[iconStyleKey]
                ?.let { runCatching { IconStyle.valueOf(it) }.getOrNull() }
                ?: IconStyle.MONO,
            setupDone = prefs[setupDoneKey] ?: false,
        )
    }

    suspend fun saveTiles(tiles: List<Tile>) {
        context.tilesDataStore.edit { it[layoutKey] = encodeTiles(tiles) }
    }

    suspend fun saveSettings(settings: Settings) {
        context.tilesDataStore.edit {
            it[darkKey] = settings.darkTheme
            it[grayscaleKey] = settings.grayscale
            it[tileLimitKey] = settings.tileLimit
            it[columnsKey] = settings.columns
            it[textPercentKey] = settings.textPercent
            it[iconStyleKey] = settings.iconStyle.name
            it[setupDoneKey] = settings.setupDone
        }
    }

    companion object {
        /** Starting layout: basic info only. The user pins apps from Add tile. */
        fun defaultTiles(): List<Tile> = listOf(
            Tile.info(TileKind.TIME, colorIndex = 1),
            Tile.info(TileKind.DATE, colorIndex = 2),
            Tile.info(TileKind.PHONE, colorIndex = 3),
        )

        fun encodeTiles(tiles: List<Tile>): String {
            val array = JSONArray()
            tiles.forEach { tile ->
                array.put(
                    JSONObject()
                        .put("id", tile.id)
                        .put("kind", tile.kind.name)
                        .put("component", tile.componentName ?: JSONObject.NULL)
                        .put("size", tile.size.name)
                        .put("color", tile.colorIndex)
                        .put("label", tile.label ?: JSONObject.NULL)
                        .put("number", tile.number ?: JSONObject.NULL),
                )
            }
            return array.toString()
        }

        /** Returns the default layout if the stored JSON is unreadable. */
        fun decodeTiles(json: String): List<Tile> = try {
            val array = JSONArray(json)
            List(array.length()) { i ->
                val obj = array.getJSONObject(i)
                if (obj.getString("kind") == LEGACY_GMAIL_KIND) {
                    // A Gmail tile saved before unread tiles were generic. Same tile, keyed by package.
                    Tile.unread(GMAIL_PACKAGE, obj.getInt("color"))
                        .copy(size = TileSize.valueOf(obj.getString("size")))
                } else {
                    Tile(
                        id = obj.getString("id"),
                        kind = TileKind.valueOf(obj.getString("kind")),
                        componentName = if (obj.isNull("component")) null else obj.getString("component"),
                        size = TileSize.valueOf(obj.getString("size")),
                        colorIndex = obj.getInt("color"),
                        label = if (obj.isNull("label")) null else obj.getString("label"),
                        number = if (obj.isNull("number")) null else obj.getString("number"),
                    )
                }
            }
        } catch (e: JSONException) {
            defaultTiles()
        } catch (e: IllegalArgumentException) {
            defaultTiles()
        }
    }
}
