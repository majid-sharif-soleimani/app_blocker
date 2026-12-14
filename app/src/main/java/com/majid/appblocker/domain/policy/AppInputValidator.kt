package com.majid.appblocker.domain.policy

import com.majid.appblocker.domain.model.BlockedApp

/**
 * Pure validation and normalization logic for manually adding apps to the block list.
 */
object AppInputValidator {

    private val PACKAGE_NAME_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$")

    sealed interface ValidationResult {
        data class Valid(val blockedApp: BlockedApp) : ValidationResult
        data class Invalid(val errorMessage: String) : ValidationResult
    }

    fun validateCustomApp(
        rawDisplayName: String,
        rawPackageName: String,
        selfPackageName: String,
        nowEpochMs: Long,
    ): ValidationResult {
        val displayName = rawDisplayName.trim()
        val packageName = rawPackageName.trim().lowercase()

        if (displayName.isEmpty() && packageName.isEmpty()) {
            return ValidationResult.Invalid("Enter an app name or a package name.")
        }

        if (packageName.isNotEmpty() && !PACKAGE_NAME_REGEX.matches(packageName)) {
            return ValidationResult.Invalid("Package name must look like com.example.app.")
        }

        if (packageName == selfPackageName.lowercase()) {
            return ValidationResult.Invalid("App Blocker cannot block itself.")
        }

        val resolvedDisplayName = displayName.ifEmpty { packageName }
        val resolvedId = if (packageName.isNotEmpty()) {
            "pkg:$packageName"
        } else {
            "name:${resolvedDisplayName.lowercase()}"
        }

        val packages = if (packageName.isNotEmpty()) setOf(packageName) else emptySet()
        val aliases = setOf(resolvedDisplayName.lowercase())

        return ValidationResult.Valid(
            BlockedApp(
                id = resolvedId,
                displayName = resolvedDisplayName,
                packageNames = packages,
                aliases = aliases,
                isPreset = false,
                addedAtEpochMs = nowEpochMs,
            )
        )
    }
}
