package com.gopaysoundbox.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gopaysoundbox.app.audio.SpeechEngine
import com.gopaysoundbox.app.core.GopayNotificationParser
import com.gopaysoundbox.app.core.IndonesianTerbilang
import com.gopaysoundbox.app.core.SpeechTemplateFormatter
import com.gopaysoundbox.app.data.LogLevel
import com.gopaysoundbox.app.data.ServiceHealthMonitor
import com.gopaysoundbox.app.data.SettingsRepository
import com.gopaysoundbox.app.data.TransactionRepository
import com.gopaysoundbox.app.data.VoiceGender
import com.gopaysoundbox.app.service.GopayNotificationListener
import com.gopaysoundbox.app.service.ServiceUtils
import com.gopaysoundbox.app.service.SoundboxForegroundService
import com.gopaysoundbox.app.service.WatchdogWorker
import com.gopaysoundbox.app.ui.PermissionChecklistState
import com.gopaysoundbox.app.ui.SoundboxScreen
import com.gopaysoundbox.app.ui.theme.GoPaySoundboxTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    private var permissionState by mutableStateOf(
        PermissionChecklistState(
            hasNotificationListener = false,
            hasPostNotifications = true,
            isIgnoringBatteryOpt = false
        )
    )

    private val postNotifLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        refreshPermissionsAndServices()
        if (!granted) {
            Toast.makeText(
                this,
                "Izin notifikasi diperlukan agar layanan tetap aktif di Android 13+",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SettingsRepository.init(this)
        TransactionRepository.init(this)
        SpeechEngine.init(this)
        SpeechEngine.prewarm()
        refreshPermissionsAndServices()

        setContent {
            GoPaySoundboxTheme {
                val health by ServiceHealthMonitor.state.collectAsStateWithLifecycle()
                val settings by SettingsRepository.settings.collectAsStateWithLifecycle()
                val records by TransactionRepository.records.collectAsStateWithLifecycle()
                val todayTotal by TransactionRepository.todayTotal.collectAsStateWithLifecycle()
                val todayCount by TransactionRepository.todayCount.collectAsStateWithLifecycle()

                SoundboxScreen(
                    health = health,
                    settings = settings,
                    permissions = permissionState,
                    records = records,
                    todayTotal = todayTotal,
                    todayCount = todayCount,
                    onOpenListenerSettings = { openNotificationListenerSettings() },
                    onRequestPostNotifications = { requestPostNotifications() },
                    onRequestBatteryOptimization = { requestIgnoreBatteryOptimization() },
                    onOpenMiuiAutostart = { openMiuiAutostartSettings() },
                    onTestSound = {
                        val currentSettings = SettingsRepository.settings.value
                        val spoken = SpeechTemplateFormatter.render(
                            template = currentSettings.speechTemplate,
                            amount = 50_000L,
                            senderOrOutlet = "Toko Kalonta",
                            timeText = SimpleDateFormat("HH:mm", Locale("id", "ID")).format(Date()),
                            appName = "GoPay Merchant",
                            rawBody = "Rp 50.000 di Toko Kalonta."
                        )
                        SpeechEngine.enqueue(spoken, forcePlay = true, allowRepeat = false)
                    },
                    onPreviewTemplate = { previewText ->
                        SpeechEngine.enqueue(previewText, forcePlay = true, allowRepeat = false)
                    },
                    onTestVoiceGender = { gender ->
                        val sample = if (gender == VoiceGender.FEMALE) {
                            "Halo, ini suara Sari. Pembayaran GoPay masuk, lima puluh ribu rupiah."
                        } else {
                            "Halo, ini suara Budi. Pembayaran GoPay masuk, lima puluh ribu rupiah."
                        }
                        SpeechEngine.enqueue(
                            text = sample,
                            forcePlay = true,
                            allowRepeat = false,
                            overrideVoiceGender = gender
                        )
                    },
                    onSimulatePayment = { simulateIncomingGopayPayment() },
                    onReconnect = { forceReconnectAll() },
                    onUpdateSettings = { transform -> SettingsRepository.update(transform) },
                    onReplayRecord = { record ->
                        val currentSettings = SettingsRepository.settings.value
                        val timeText = SimpleDateFormat("HH:mm", Locale("id", "ID"))
                            .format(Date(record.timestampMs))
                        val spoken = SpeechTemplateFormatter.render(
                            template = currentSettings.speechTemplate,
                            amount = record.amount,
                            senderOrOutlet = record.outlet,
                            timeText = timeText,
                            appName = "GoPay Merchant",
                            rawBody = record.body
                        )
                        SpeechEngine.enqueue(spoken, forcePlay = true, allowRepeat = false)
                    },
                    onClearRecords = { TransactionRepository.clearAll() },
                    onClearLogs = { ServiceHealthMonitor.clearLogs() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionsAndServices()
    }

    private fun refreshPermissionsAndServices() {
        val hasListener = ServiceUtils.isNotificationListenerEnabled(this)
        val hasPost = ServiceUtils.hasPostNotificationsPermission(this)
        val ignoringBattery = ServiceUtils.isIgnoringBatteryOptimizations(this)

        permissionState = PermissionChecklistState(
            hasNotificationListener = hasListener,
            hasPostNotifications = hasPost,
            isIgnoringBatteryOpt = ignoringBattery
        )

        if (hasListener) {
            try {
                SoundboxForegroundService.start(this)
            } catch (e: Exception) {
                ServiceHealthMonitor.log(
                    LogLevel.WARN,
                    TAG,
                    "Gagal memulai ForegroundService: ${e.message}"
                )
            }
            if (!ServiceHealthMonitor.state.value.isListenerConnected) {
                if (ServiceUtils.requestListenerRebind(this)) {
                    ServiceHealthMonitor.incrementRebindCount()
                }
            }
            WatchdogWorker.schedule(this)
        }
    }

    private fun forceReconnectAll() {
        SpeechEngine.shutdownTts()
        SpeechEngine.prewarm()
        if (ServiceUtils.isNotificationListenerEnabled(this)) {
            SoundboxForegroundService.start(this)
            if (ServiceUtils.requestListenerRebind(this)) {
                ServiceHealthMonitor.incrementRebindCount()
            }
            ServiceHealthMonitor.log(
                LogLevel.INFO,
                TAG,
                "Rekoneksi manual dijalankan (ForegroundService, Listener & TTS)."
            )
            Toast.makeText(this, "Rekoneksi layanan & TTS dijalankan", Toast.LENGTH_SHORT).show()
        } else {
            openNotificationListenerSettings()
        }
    }

    private fun simulateIncomingGopayPayment() {
        val sampleAmounts = listOf(15_000L, 25_000L, 38_000L, 50_000L, 125_000L)
        val amount = sampleAmounts.random()
        val formatted = IndonesianTerbilang.formatCurrency(amount)
        val title = "Pembayaran QRIS statis diterima"
        val body = "$formatted di Toko Kalonta, Kb. Jeruk."

        val strict = SettingsRepository.settings.value.strictKeywordFilter
        val parsed = GopayNotificationParser.parse(title, body, body, strictKeywordFilter = strict)
        if (parsed == null) {
            Toast.makeText(this, "Gagal mem-parsing simulasi", Toast.LENGTH_SHORT).show()
            return
        }

        val now = System.currentTimeMillis()
        val key = "sim|com.gojek.gopaymerchant|$now"
        val shouldProcess = GopayNotificationListener.deduplicationStore.shouldProcess(
            notificationKey = key,
            whenTime = now,
            notificationId = (now % Int.MAX_VALUE).toInt(),
            amount = parsed.amount,
            nowMs = now
        )
        if (shouldProcess) {
            GopayNotificationListener.handleIncomingPayment(
                parsed = parsed,
                timestampMs = now,
                notificationKey = key,
                forcePlay = true
            )
        }
    }

    private fun openNotificationListenerSettings() {
        try {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        } catch (_: Exception) {
            openAppDetailsSettings()
        }
    }

    private fun requestPostNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    @SuppressLint("BatteryLife")
    private fun requestIgnoreBatteryOptimization() {
        try {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            } catch (_: Exception) {
                openAppDetailsSettings()
            }
        }
    }

    private fun openMiuiAutostartSettings() {
        val miuiIntents = listOf(
            Intent().setComponent(
                ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"
                )
            ),
            Intent().setComponent(
                ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.powercenter.PowerSettings"
                )
            )
        )
        for (intent in miuiIntents) {
            try {
                startActivity(intent)
                return
            } catch (_: Exception) {
            }
        }
        openAppDetailsSettings()
    }

    private fun openAppDetailsSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        startActivity(intent)
    }

    companion object {
        private const val TAG = "MainActivity"
    }
}
