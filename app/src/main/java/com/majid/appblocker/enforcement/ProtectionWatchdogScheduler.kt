package com.majid.appblocker.enforcement

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock

/**
 * Abstraction for scheduling immediate and periodic recovery if the app process is killed (DIP).
 */
interface ProtectionWatchdogScheduler {
    fun scheduleImmediateRestart()
    fun schedulePeriodicWatchdog()
}

class AndroidProtectionWatchdogScheduler(
    context: Context,
) : ProtectionWatchdogScheduler {

    private val appContext = context.applicationContext

    override fun scheduleImmediateRestart() {
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(appContext, WatchdogRestartReceiver::class.java).apply {
            action = WatchdogRestartReceiver.ACTION_RESTART_PROTECTION
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            RESTART_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val triggerAtMs = SystemClock.elapsedRealtime() + IMMEDIATE_RESTART_DELAY_MS
        runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                triggerAtMs,
                pendingIntent,
            )
        }
    }

    override fun schedulePeriodicWatchdog() {
        val jobScheduler = appContext.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
        if (jobScheduler.getPendingJob(WATCHDOG_JOB_ID) != null) return

        val component = ComponentName(appContext, ProtectionWatchdogJobService::class.java)
        val jobInfo = JobInfo.Builder(WATCHDOG_JOB_ID, component)
            .setPeriodic(WATCHDOG_INTERVAL_MS)
            .setPersisted(true)
            .build()

        runCatching {
            jobScheduler.schedule(jobInfo)
        }
    }

    companion object {
        private const val RESTART_REQUEST_CODE = 2001
        private const val WATCHDOG_JOB_ID = 2002
        private const val IMMEDIATE_RESTART_DELAY_MS = 3_000L
        private const val WATCHDOG_INTERVAL_MS = 15L * 60L * 1_000L
    }
}
