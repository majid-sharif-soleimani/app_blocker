package com.majid.appblocker.data

import com.majid.appblocker.domain.model.BlockedApp
import org.json.JSONArray
import org.json.JSONObject

/**
 * Single-responsibility JSON codec for [BlockedApp] persistence.
 */
object BlockedAppJsonCodec {

    private const val FIELD_ID = "id"
    private const val FIELD_DISPLAY_NAME = "displayName"
    private const val FIELD_PACKAGES = "packageNames"
    private const val FIELD_ALIASES = "aliases"
    private const val FIELD_IS_PRESET = "isPreset"
    private const val FIELD_ADDED_AT = "addedAtEpochMs"

    fun encode(apps: List<BlockedApp>): String {
        val array = JSONArray()
        apps.forEach { app ->
            val obj = JSONObject().apply {
                put(FIELD_ID, app.id)
                put(FIELD_DISPLAY_NAME, app.displayName)
                put(FIELD_PACKAGES, JSONArray(app.packageNames.toList()))
                put(FIELD_ALIASES, JSONArray(app.aliases.toList()))
                put(FIELD_IS_PRESET, app.isPreset)
                put(FIELD_ADDED_AT, app.addedAtEpochMs)
            }
            array.put(obj)
        }
        return array.toString()
    }

    fun decode(rawJson: String?): List<BlockedApp> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(rawJson)
            buildList(array.length()) {
                for (index in 0 until array.length()) {
                    val obj = array.getJSONObject(index)
                    add(
                        BlockedApp(
                            id = obj.getString(FIELD_ID),
                            displayName = obj.getString(FIELD_DISPLAY_NAME),
                            packageNames = obj.optJSONArray(FIELD_PACKAGES).toStringSet(),
                            aliases = obj.optJSONArray(FIELD_ALIASES).toStringSet(),
                            isPreset = obj.optBoolean(FIELD_IS_PRESET, false),
                            addedAtEpochMs = obj.optLong(FIELD_ADDED_AT, 0L),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun JSONArray?.toStringSet(): Set<String> {
        if (this == null) return emptySet()
        return buildSet(length()) {
            for (index in 0 until length()) {
                val value = optString(index).trim()
                if (value.isNotEmpty()) add(value)
            }
        }
    }
}
