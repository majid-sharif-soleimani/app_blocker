package com.majid.appblocker.data

import android.content.SharedPreferences
import com.majid.appblocker.domain.model.BlockedApp
import com.majid.appblocker.domain.repository.BlockListRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Append-only SharedPreferences implementation of [BlockListRepository].
 * Entries are serialized as JSON and can only be appended, never removed.
 */
class SharedPrefsBlockListRepository(
    private val prefs: SharedPreferences,
    private val clock: () -> Long = { System.currentTimeMillis() },
) : BlockListRepository {

    private val lock = Any()
    private val _blockedApps = MutableStateFlow(loadFromPrefs())
    override val blockedApps: StateFlow<List<BlockedApp>> = _blockedApps.asStateFlow()

    override fun getBlockedAppsSnapshot(): List<BlockedApp> = _blockedApps.value

    override suspend fun addBlockedApp(app: BlockedApp): Boolean {
        synchronized(lock) {
            val current = _blockedApps.value
            val alreadyExists = current.any { existing ->
                existing.id.equals(app.id, ignoreCase = true) ||
                    (app.packageNames.isNotEmpty() &&
                        app.packageNames.any { pkg -> existing.matchesPackage(pkg) })
            }
            if (alreadyExists) {
                return false
            }

            val timestamped = if (app.addedAtEpochMs > 0L) app else app.copy(addedAtEpochMs = clock())
            val updated = current + timestamped
            saveToPrefs(updated)
            _blockedApps.value = updated
            return true
        }
    }

    private fun loadFromPrefs(): List<BlockedApp> {
        val rawJson = prefs.getString(KEY_BLOCKED_APPS_JSON, null) ?: return emptyList()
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

    private fun saveToPrefs(apps: List<BlockedApp>) {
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
        prefs.edit().putString(KEY_BLOCKED_APPS_JSON, array.toString()).commit()
    }

    private fun JSONArray?.toStringSet(): Set<String> {
        if (this == null) return emptySet()
        return buildSet(length()) {
            for (i in 0 until length()) {
                val value = optString(i).trim()
                if (value.isNotEmpty()) add(value)
            }
        }
    }

    companion object {
        const val PREFS_NAME = "app_blocker_list_prefs"
        private const val KEY_BLOCKED_APPS_JSON = "blocked_apps_json"
        private const val FIELD_ID = "id"
        private const val FIELD_DISPLAY_NAME = "displayName"
        private const val FIELD_PACKAGES = "packageNames"
        private const val FIELD_ALIASES = "aliases"
        private const val FIELD_IS_PRESET = "isPreset"
        private const val FIELD_ADDED_AT = "addedAtEpochMs"
    }
}
