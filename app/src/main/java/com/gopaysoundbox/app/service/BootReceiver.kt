package com.gopaysoundbox.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.gopaysoundbox.app.data.LogLevel
import com.gopaysoundbox.app.data.ServiceHealthMonitor

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == ACTION_RESTART_SERVICE
        ) {
            ServiceHealthMonitor.log(LogLevel.INFO, "BootReceiver", "Menerima event $action.")
            WatchdogWorker.schedule(context)
            if (ServiceUtils.isNotificationListenerEnabled(context)) {
                try {
                    SoundboxForegroundService.start(context)
                } catch (e: Exception) {
                    ServiceHealthMonitor.log(
                        LogLevel.WARN,
                        "BootReceiver",
                        "Gagal memulai ForegroundService: ${e.message}"
                    )
                }
                if (ServiceUtils.requestListenerRebind(context)) {
                    ServiceHealthMonitor.incrementRebindCount()
                }
            }
        }
    }

    companion object {
        const val ACTION_RESTART_SERVICE = "com.gopaysoundbox.app.ACTION_RESTART_SERVICE"
    }
}
