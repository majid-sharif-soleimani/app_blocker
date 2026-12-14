package com.majid.appblocker.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Provides device-protected SharedPreferences so protection state and block list
 * remain accessible immediately during Direct Boot (LOCKED_BOOT_COMPLETED).
 */
object DeviceProtectedPrefsFactory {

    fun open(context: Context, name: String): SharedPreferences {
        val deviceContext = context.applicationContext.createDeviceProtectedStorageContext()
        return deviceContext.getSharedPreferences(name, Context.MODE_PRIVATE)
    }
}
