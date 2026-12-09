package com.gopaysoundbox.app.service

import android.app.AlarmManager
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
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.gopaysoundbox.app.MainActivity
import com.gopaysoundbox.app.R
import com.gopaysoundbox.app.audio.SpeechEngine
import com.gopaysoundbox.app.data.LogLevel
import com.gopaysoundbox.app.data.ServiceHealthMonitor
import com.gopaysoundbox.app.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Persistent foreground service keeping the Soundbox process alive on MIUI / Android 13+
 * and periodically verifying/re-binding the NotificationListenerService if disconnected.
 */
class SoundboxForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var heartbeatJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        SettingsRepository.init(applicationContext)
        SettingsRepository.updateLastHeartbeatMs(System.currentTimeMillis())
        createChannelIfNeeded()
        promoteToForeground()
        ServiceHealthMonitor.setForegroundRunning(true)
        ServiceHealthMonitor.log(LogLevel.INFO, TAG, "Foreground service aktif menjaga proses.")
        SpeechEngine.prewarm()
        startHeartbeat()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        promoteToForeground()
        ServiceHealthMonitor.setForegroundRunning(true)
        SettingsRepository.updateLastHeartbeatMs(System.currentTimeMillis())
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        ServiceHealthMonitor.log(
            LogLevel.WARN,
            TAG,
            "Aplikasi dihapus dari Recent Apps; menjadwalkan auto-restart instan..."
        )
        scheduleSelfRestart()
        if (ServiceUtils.isNotificationListenerEnabled(applicationContext)) {
            ServiceUtils.requestListenerRebind(applicationContext)
        }
    }

    override fun onDestroy() {
        heartbeatJob?.cancel()
        scope.cancel()
        ServiceHealthMonitor.setForegroundRunning(false)
        ServiceHealthMonitor.log(LogLevel.WARN, TAG, "Foreground service dihentikan.")
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun scheduleSelfRestart() {
        try {
            val restartIntent = Intent(applicationContext, BootReceiver::class.java).apply {
                action = BootReceiver.ACTION_RESTART_SERVICE
            }
            val pendingIntent = PendingIntent.getBroadcast(
                applicationContext,
                RESTART_REQUEST_CODE,
                restartIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.set(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                SystemClock.elapsedRealtime() + 1_500L,
                pendingIntent
            )
        } catch (e: Exception) {
            ServiceHealthMonitor.log(
                LogLevel.WARN,
                TAG,
                "Gagal menjadwalkan alarm auto-restart: ${e.message}"
            )
        }
    }

    private fun promoteToForeground() {
        val notification = buildKeepAliveNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            while (isActive) {
                delay(HEARTBEAT_INTERVAL_MS)
                SettingsRepository.updateLastHeartbeatMs(System.currentTimeMillis())
                ServiceHealthMonitor.setForegroundRunning(true)
                val hasPermission = ServiceUtils.isNotificationListenerEnabled(applicationContext)
                val isConnected = ServiceHealthMonitor.state.value.isListenerConnected
                if (hasPermission && !isConnected) {
                    val rebound = ServiceUtils.requestListenerRebind(applicationContext)
                    if (rebound) {
                        ServiceHealthMonitor.incrementRebindCount()
                        ServiceHealthMonitor.log(
                            LogLevel.WARN,
                            TAG,
                            "Listener terputus; heartbeat memicu requestRebind()."
                        )
                    }
                }
            }
        }
    }

    private fun createChannelIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Status Soundbox GoPay",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Menjaga Soundbox tetap aktif membaca notifikasi GoPay Merchant"
                    setShowBadge(false)
                    setSound(null, null)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun buildKeepAliveNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_soundbox)
            .setContentTitle("GoPay Soundbox Aktif")
            .setContentText("Memantau pembayaran GoPay Merchant secara real-time")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(pendingIntent)
            .build()
    }

    companion object {
        private const val TAG = "ForegroundService"
        private const val CHANNEL_ID = "soundbox_keepalive"
        private const val NOTIFICATION_ID = 1001
        private const val RESTART_REQUEST_CODE = 2002
        private const val HEARTBEAT_INTERVAL_MS = 60_000L

        fun start(context: Context) {
            val intent = Intent(context, SoundboxForegroundService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, SoundboxForegroundService::class.java)
            context.stopService(intent)
        }
    }
}
