package com.majid.appblocker

import android.app.Application
import com.majid.appblocker.di.ServiceLocator

class AppBlockerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val container = ServiceLocator.get(this)
        container.appDisarmCoordinator.disarm()
    }
}
