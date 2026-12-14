package com.majid.appblocker.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import com.majid.appblocker.di.ServiceLocator
import com.majid.appblocker.domain.model.AppMode

/**
 * Declared as android:manageSpaceActivity in AndroidManifest.xml.
 * Replaces Android's "Clear Storage / Clear Data" button with this activity,
 * preventing unauthorized wiping of App Blocker's block list and mode state.
 */
class ManageSpaceActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val container = ServiceLocator.get(this)
        val mode = container.appModeRepository.getCurrentMode()
        val message = if (mode == AppMode.ARMED) {
            "App Blocker is in Armed Mode. Clearing app data or cache is permanently disabled."
        } else {
            "Clearing App Blocker data is disabled to protect your permanent block list."
        }

        container.blockingNavigator.showBlockScreen(
            title = "Clear Data Blocked",
            message = message,
            targetName = "App Blocker",
        )
        finish()
    }
}
