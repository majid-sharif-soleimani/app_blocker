package com.majid.appblocker.enforcement

import android.content.Context

/**
 * Abstraction for ensuring the foreground keep-alive service is running and updated (DIP).
 */
interface ProtectionServiceController {
    fun ensureRunning()
}

class AndroidProtectionServiceController(
    private val context: Context,
) : ProtectionServiceController {

    override fun ensureRunning() {
        ProtectionKeepAliveService.start(context)
    }
}
