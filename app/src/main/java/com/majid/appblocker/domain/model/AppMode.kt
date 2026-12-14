package com.majid.appblocker.domain.model

/**
 * Represents the operational security state of App Blocker.
 * Transition from [PREPARATION] to [ARMED] is strictly one-way and irreversible.
 */
enum class AppMode {
    PREPARATION,
    ARMED,
}
