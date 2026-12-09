package com.gopaysoundbox.app.service

import android.app.Notification
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.gopaysoundbox.app.audio.SpeechEngine
import com.gopaysoundbox.app.core.CatchUpPolicy
import com.gopaysoundbox.app.core.DeduplicationStore
import com.gopaysoundbox.app.core.GopayNotificationParser
import com.gopaysoundbox.app.core.ParsedPayment
import com.gopaysoundbox.app.core.SpeechTemplateFormatter
import com.gopaysoundbox.app.data.LogLevel
import com.gopaysoundbox.app.data.ServiceHealthMonitor
import com.gopaysoundbox.app.data.SettingsRepository
import com.gopaysoundbox.app.data.TransactionRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Listens for GoPay Merchant notifications, filters out group summaries / payouts / stale
 * notifications, deduplicates reliably, catches up missed notifications on reconnect,
 * records to SQLite, and queues spoken announcement.
 */
class GopayNotificationListener : NotificationListenerService() {

    @Volatile
    private var connectedAtMs: Long = 0L

    override fun onCreate() {
        super.onCreate()
        SettingsRepository.init(applicationContext)
        TransactionRepository.init(applicationContext)
        SpeechEngine.init(applicationContext)
        initDeduplication()
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        connectedAtMs = System.currentTimeMillis()
        ServiceHealthMonitor.setListenerConnected(true)
        ServiceHealthMonitor.log(LogLevel.INFO, TAG, "NotificationListener terhubung.")

        try {
            SoundboxForegroundService.start(applicationContext)
        } catch (e: Exception) {
            ServiceHealthMonitor.log(
                LogLevel.WARN,
                TAG,
                "Tidak dapat memulai foreground service dari listener: ${e.message}"
            )
        }

        SpeechEngine.prewarm()
        WatchdogWorker.schedule(applicationContext)
        scanMissedActiveNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        ServiceHealthMonitor.setListenerConnected(false)
        ServiceHealthMonitor.log(
            LogLevel.WARN,
            TAG,
            "NotificationListener terputus! Meminta requestRebind()..."
        )
        if (ServiceUtils.requestListenerRebind(applicationContext)) {
            ServiceHealthMonitor.incrementRebindCount()
        }
    }

    override fun onDestroy() {
        ServiceHealthMonitor.setListenerConnected(false)
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName != GopayNotificationParser.GOPAY_MERCHANT_PACKAGE) {
            return
        }

        val notification = sbn.notification ?: return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) {
            return
        }
        if (sbn.isOngoing) {
            return
        }

        val nowMs = System.currentTimeMillis()
        SettingsRepository.updateLastHeartbeatMs(nowMs)

        if (connectedAtMs > 0L && sbn.postTime < connectedAtMs - STALE_CONNECT_GRACE_MS) {
            ServiceHealthMonitor.log(
                LogLevel.INFO,
                TAG,
                "Melewati notifikasi lama sebelum listener terhubung (key=${sbn.key})."
            )
            return
        }
        if (nowMs - sbn.postTime > MAX_NOTIFICATION_AGE_MS) {
            ServiceHealthMonitor.log(
                LogLevel.INFO,
                TAG,
                "Melewati notifikasi kedaluwarsa (>2 menit)."
            )
            return
        }

        processSbn(sbn, nowMs = nowMs, isCatchUp = false)
    }

    private fun scanMissedActiveNotifications() {
        val nowMs = System.currentTimeMillis()
        val lastHeartbeatMs = SettingsRepository.getLastHeartbeatMs()

        val activeList = try {
            activeNotifications
        } catch (e: Exception) {
            ServiceHealthMonitor.log(
                LogLevel.WARN,
                TAG,
                "Gagal membaca activeNotifications untuk catch-up: ${e.message}"
            )
            SettingsRepository.updateLastHeartbeatMs(nowMs)
            return
        } ?: run {
            SettingsRepository.updateLastHeartbeatMs(nowMs)
            return
        }

        val gopayNotifications = activeList
            .filter { sbn ->
                sbn.packageName == GopayNotificationParser.GOPAY_MERCHANT_PACKAGE &&
                    sbn.notification != null &&
                    (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0 &&
                    !sbn.isOngoing
            }
            .sortedBy { it.postTime }

        if (lastHeartbeatMs <= 0L) {
            val strict = SettingsRepository.settings.value.strictKeywordFilter
            gopayNotifications.forEach { sbn ->
                val parsed = parseSbn(sbn, strict)
                if (parsed != null) {
                    val whenTime = effectiveWhenTime(sbn)
                    deduplicationStore.shouldProcess(
                        notificationKey = sbn.key ?: "${sbn.packageName}:${sbn.id}",
                        whenTime = whenTime,
                        notificationId = sbn.id,
                        amount = parsed.amount,
                        nowMs = nowMs
                    )
                }
            }
            SettingsRepository.updateLastHeartbeatMs(nowMs)
            return
        }

        var caughtCount = 0
        for (sbn in gopayNotifications) {
            if (CatchUpPolicy.shouldCatchUp(sbn.postTime, lastHeartbeatMs, nowMs)) {
                if (processSbn(sbn, nowMs = nowMs, isCatchUp = true)) {
                    caughtCount++
                }
            }
        }

        if (caughtCount > 0) {
            ServiceHealthMonitor.log(
                LogLevel.PAYMENT,
                TAG,
                "[Catch-Up] Memulihkan & membacakan $caughtCount transaksi saat jeda reconnect."
            )
        }
        SettingsRepository.updateLastHeartbeatMs(nowMs)
    }

    private fun processSbn(
        sbn: StatusBarNotification,
        nowMs: Long,
        isCatchUp: Boolean
    ): Boolean {
        val strictFilter = SettingsRepository.settings.value.strictKeywordFilter
        val parsed = parseSbn(sbn, strictFilter)
        if (parsed == null) {
            if (!isCatchUp) {
                val title = sbn.notification?.extras
                    ?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
                ServiceHealthMonitor.log(
                    LogLevel.INFO,
                    TAG,
                    "Notifikasi diabaikan (bukan pembayaran masuk): title=\"$title\""
                )
            }
            return false
        }

        val whenTime = effectiveWhenTime(sbn)
        val notifKey = sbn.key ?: "${sbn.packageName}:${sbn.id}"
        val isNew = deduplicationStore.shouldProcess(
            notificationKey = notifKey,
            whenTime = whenTime,
            notificationId = sbn.id,
            amount = parsed.amount,
            nowMs = nowMs
        )
        if (!isNew) {
            if (!isCatchUp) {
                ServiceHealthMonitor.log(
                    LogLevel.INFO,
                    TAG,
                    "Notifikasi duplikat dilewati: ${parsed.formattedAmount}"
                )
            }
            return false
        }

        handleIncomingPayment(
            parsed = parsed,
            timestampMs = sbn.postTime.takeIf { it > 0L } ?: nowMs,
            notificationKey = notifKey,
            forcePlay = false,
            isCatchUp = isCatchUp
        )
        return true
    }

    private fun parseSbn(sbn: StatusBarNotification, strictFilter: Boolean): ParsedPayment? {
        val extras = sbn.notification?.extras ?: return null
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        return GopayNotificationParser.parse(title, text, bigText, strictKeywordFilter = strictFilter)
    }

    private fun effectiveWhenTime(sbn: StatusBarNotification): Long {
        val w = sbn.notification?.`when` ?: 0L
        return if (w > 0L) w else sbn.postTime
    }

    companion object {
        private const val TAG = "GopayListener"
        private const val STALE_CONNECT_GRACE_MS = 5_000L
        private const val MAX_NOTIFICATION_AGE_MS = 120_000L

        @Volatile
        private var storeInstance: DeduplicationStore? = null

        val deduplicationStore: DeduplicationStore
            get() = initDeduplication()

        fun initDeduplication(): DeduplicationStore {
            val existing = storeInstance
            if (existing != null) return existing
            return synchronized(this) {
                storeInstance ?: DeduplicationStore(
                    initialKeys = SettingsRepository.loadDedupKeys(),
                    onKeysChanged = { keys -> SettingsRepository.saveDedupKeys(keys) }
                ).also { storeInstance = it }
            }
        }

        fun handleIncomingPayment(
            parsed: ParsedPayment,
            timestampMs: Long,
            notificationKey: String,
            forcePlay: Boolean,
            isCatchUp: Boolean = false
        ) {
            val settings = SettingsRepository.settings.value
            val shouldSpeak = forcePlay || settings.isEnabled

            TransactionRepository.insert(
                amount = parsed.amount,
                outlet = parsed.outlet,
                title = parsed.title,
                body = parsed.body,
                timestampMs = timestampMs,
                spoken = shouldSpeak,
                notificationKey = notificationKey
            )

            val prefix = if (isCatchUp) "[Catch-Up] " else ""
            ServiceHealthMonitor.log(
                LogLevel.PAYMENT,
                TAG,
                "${prefix}Transaksi masuk: ${parsed.formattedAmount}" +
                    (parsed.outlet?.let { " di $it" } ?: "")
            )

            if (shouldSpeak) {
                val timeText = SimpleDateFormat("HH:mm", Locale("id", "ID"))
                    .format(Date(timestampMs))
                val spokenText = SpeechTemplateFormatter.render(
                    template = settings.speechTemplate,
                    amount = parsed.amount,
                    senderOrOutlet = parsed.outlet,
                    timeText = timeText,
                    appName = "GoPay Merchant",
                    rawBody = parsed.body
                )
                SpeechEngine.enqueue(spokenText, forcePlay = forcePlay, allowRepeat = true)
            }
        }
    }
}
