package com.majid.appblocker.enforcement

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import com.majid.appblocker.ui.BlockOverlayActivity

class BlockingNavigator(
    private val context: Context,
) {
    @Volatile
    private var lastShownElapsedMs: Long = 0L

    fun showBlockScreen(
        title: String,
        message: String,
        targetName: String,
    ) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastShownElapsedMs < DEBOUNCE_MS) {
            return
        }
        lastShownElapsedMs = now

        val intent = Intent(context.applicationContext, BlockOverlayActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS,
            )
            putExtra(BlockOverlayActivity.EXTRA_TITLE, title)
            putExtra(BlockOverlayActivity.EXTRA_MESSAGE, message)
            putExtra(BlockOverlayActivity.EXTRA_TARGET_NAME, targetName)
        }
        runCatching {
            context.applicationContext.startActivity(intent)
        }
    }

    companion object {
        private const val DEBOUNCE_MS = 450L
    }
}
