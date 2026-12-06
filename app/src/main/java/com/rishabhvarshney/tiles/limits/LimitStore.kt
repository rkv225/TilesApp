package com.rishabhvarshney.tiles.limits

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.time.LocalDate

private val Context.limitsDataStore: DataStore<Preferences> by preferencesDataStore(name = "limits")

/**
 * Saves daily limits, today's usage, and extensions in DataStore.
 *
 * Usage belongs to a day. The first write or read on a new day starts from zero, so
 * the reset at midnight needs no timer.
 */
class LimitStore(private val context: Context) {

    private val limitsKey = stringPreferencesKey("limits_json")
    private val dayKey = stringPreferencesKey("usage_day")
    private val usageKey = stringPreferencesKey("usage_json")
    private val extraKey = stringPreferencesKey("extra_json")
    private val extensionsKey = stringPreferencesKey("extensions_json")
    private val extendKey = intPreferencesKey("extend_minutes")

    private val store: DataStore<Preferences> get() = context.limitsDataStore

    val snapshot: Flow<LimitsSnapshot> = store.data.map { prefs -> decode(prefs, today()) }

    /** Adds [credited] milliseconds to today's usage. Returns today's usage for every app after the write. */
    suspend fun addUsage(credited: Map<String, Long>): Map<String, Long> {
        var result: Map<String, Long> = emptyMap()
        store.edit { prefs ->
            val today = today()
            val rolled = prefs[dayKey] != today
            val usage = if (rolled) mutableMapOf<String, Long>()
            else decodeObject(prefs[usageKey]) { o, k -> o.getLong(k) }
            if (rolled) prefs[extraKey] = "{}"
            credited.forEach { (pkg, ms) -> usage[pkg] = (usage[pkg] ?: 0L) + ms }
            prefs[dayKey] = today
            prefs[usageKey] = encodeObject(usage)
            result = usage
        }
        return result
    }

    /** Sets the daily limit for [packageName] in minutes, or removes it when [minutes] is null. */
    suspend fun setLimit(packageName: String, minutes: Int?) {
        store.edit { prefs ->
            val limits = decodeObject(prefs[limitsKey]) { o, k -> o.getInt(k) }
            if (minutes == null) limits.remove(packageName) else limits[packageName] = minutes
            prefs[limitsKey] = encodeObject(limits)
        }
    }

    /** Adds [minutes] to today's allowance for [packageName] only, and records it in the history. */
    suspend fun extend(packageName: String, minutes: Int, nowMs: Long) {
        store.edit { prefs ->
            val today = today()
            val rolled = prefs[dayKey] != today
            val extra = if (rolled) mutableMapOf<String, Int>()
            else decodeObject(prefs[extraKey]) { o, k -> o.getInt(k) }
            extra[packageName] = (extra[packageName] ?: 0) + minutes
            if (rolled) {
                prefs[dayKey] = today
                prefs[usageKey] = "{}"
            }
            prefs[extraKey] = encodeObject(extra)

            val history = decodeExtensions(prefs[extensionsKey]) + Extension(packageName, nowMs, minutes)
            prefs[extensionsKey] = encodeExtensions(history)
        }
    }

    suspend fun setExtendMinutes(minutes: Int) {
        store.edit { it[extendKey] = minutes }
    }

    private fun decode(prefs: Preferences, today: String): LimitsSnapshot {
        val sameDay = prefs[dayKey] == today
        return LimitsSnapshot(
            day = today,
            limits = decodeObject(prefs[limitsKey]) { o, k -> o.getInt(k) },
            usedMs = if (sameDay) decodeObject(prefs[usageKey]) { o, k -> o.getLong(k) } else emptyMap(),
            extraMinutes = if (sameDay) decodeObject(prefs[extraKey]) { o, k -> o.getInt(k) } else emptyMap(),
            extensions = decodeExtensions(prefs[extensionsKey]),
            extendMinutes = prefs[extendKey] ?: LimitsSnapshot.DEFAULT_EXTEND_MINUTES,
        )
    }

    private fun today(): String = LocalDate.now().toString()

    private companion object {

        fun encodeObject(map: Map<String, Any>): String {
            val obj = JSONObject()
            map.forEach { (k, v) -> obj.put(k, v) }
            return obj.toString()
        }

        /** Reads a JSON object of numbers. Unreadable data is treated as empty. */
        fun <V> decodeObject(json: String?, read: (JSONObject, String) -> V): MutableMap<String, V> {
            val out = mutableMapOf<String, V>()
            if (json == null) return out
            try {
                val obj = JSONObject(json)
                obj.keys().forEach { key -> out[key] = read(obj, key) }
            } catch (e: JSONException) {
                return mutableMapOf()
            }
            return out
        }

        fun encodeExtensions(list: List<Extension>): String {
            val array = JSONArray()
            list.forEach { e ->
                array.put(
                    JSONObject()
                        .put("pkg", e.packageName)
                        .put("time", e.timeMs)
                        .put("minutes", e.minutes),
                )
            }
            return array.toString()
        }

        fun decodeExtensions(json: String?): List<Extension> {
            if (json == null) return emptyList()
            return try {
                val array = JSONArray(json)
                List(array.length()) { i ->
                    val obj = array.getJSONObject(i)
                    Extension(obj.getString("pkg"), obj.getLong("time"), obj.getInt("minutes"))
                }
            } catch (e: JSONException) {
                emptyList()
            }
        }
    }
}
