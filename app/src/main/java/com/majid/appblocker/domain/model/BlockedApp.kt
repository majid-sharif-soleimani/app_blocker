package com.majid.appblocker.domain.model

/**
 * Immutable representation of an app permanently added to the block list.
 *
 * @property id Unique stable identifier (normalized package name if known, or custom key).
 * @property displayName Human-readable name shown in the UI and matched in app stores/installers.
 * @property packageNames One or more Android package names associated with this app (e.g. main + lite).
 * @property aliases Additional lowercase keywords matched during install-screen detection.
 * @property isPreset Whether this entry came from the built-in default preset list.
 * @property addedAtEpochMs Timestamp when the entry was permanently added.
 */
data class BlockedApp(
    val id: String,
    val displayName: String,
    val packageNames: Set<String>,
    val aliases: Set<String> = emptySet(),
    val isPreset: Boolean = false,
    val addedAtEpochMs: Long = 0L,
) {
    /**
     * Returns all normalized lowercase terms used to identify this app in store or installer UIs.
     */
    fun searchableTerms(): Set<String> = buildSet {
        val normalizedName = displayName.trim().lowercase()
        if (normalizedName.isNotEmpty()) {
            add(normalizedName)
        }
        packageNames.forEach { pkg ->
            val normalizedPkg = pkg.trim().lowercase()
            if (normalizedPkg.isNotEmpty()) {
                add(normalizedPkg)
            }
        }
        aliases.forEach { alias ->
            val normalizedAlias = alias.trim().lowercase()
            if (normalizedAlias.isNotEmpty()) {
                add(normalizedAlias)
            }
        }
    }

    fun matchesPackage(packageName: String): Boolean {
        val candidate = packageName.trim().lowercase()
        if (candidate.isEmpty()) return false
        return packageNames.any { it.trim().lowercase() == candidate }
    }
}
