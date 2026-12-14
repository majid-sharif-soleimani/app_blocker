package com.majid.appblocker.enforcement

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.majid.appblocker.R
import com.majid.appblocker.di.ServiceLocator
import com.majid.appblocker.domain.model.AppMode
import com.majid.appblocker.ui.MainActivity

/**
 * Lightweight foreground service that restarts on device boot and keeps
 * protection enforcement synchronized.
 */
class ProtectionKeepAliveService : Service() {

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureNotificationChannel()
        val container = ServiceLocator.get(this)
        val mode = container.appModeRepository.getCurrentMode()
        val blockedCount = container.blockListRepository.getBlockedAppsSnapshot().size

        container.devicePolicyEnforcer.syncEnforcement(
            mode = mode,
            blockedApps = container.blockListRepository.getBlockedAppsSnapshot(),
        )
        container.watchdogScheduler.schedulePeriodicWatchdog()

        val notification = buildNotification(mode, blockedCount)
        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        runCatching {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)
        }
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        ServiceLocator.get(this).watchdogScheduler.scheduleImmediateRestart()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        ServiceLocator.get(this).watchdogScheduler.scheduleImmediateRestart()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun ensureNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "App Blocker Protection",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Keeps App Blocker protection active across reboots."
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(mode: AppMode, blockedCount: Int): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val modeLabel = if (mode == AppMode.ARMED) "Armed Mode (Locked)" else "Preparation Mode"
        val contentText = "$modeLabel • $blockedCount app(s) permanently blocked"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_shield)
            .setContentTitle("App Blocker Active")
            .setContentText(contentText)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "app_blocker_protection_channel"
        private const val NOTIFICATION_ID = 1001

        fun start(context: Context) {
            val intent = Intent(context.applicationContext, ProtectionKeepAliveService::class.java)
            runCatching {
                ContextCompat.startForegroundService(context.applicationContext, intent)
            }
        }
    }
}
