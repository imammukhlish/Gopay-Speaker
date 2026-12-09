package com.gopaysoundbox.app

import android.app.Application
import com.gopaysoundbox.app.audio.SpeechEngine
import com.gopaysoundbox.app.data.LogLevel
import com.gopaysoundbox.app.data.ServiceHealthMonitor
import com.gopaysoundbox.app.data.SettingsRepository
import com.gopaysoundbox.app.data.TransactionRepository
import com.gopaysoundbox.app.service.GopayNotificationListener
import com.gopaysoundbox.app.service.WatchdogWorker

class SoundboxApp : Application() {
    override fun onCreate() {
        super.onCreate()
        SettingsRepository.init(this)
        TransactionRepository.init(this)
        SpeechEngine.init(this)
        GopayNotificationListener.initDeduplication()
        WatchdogWorker.schedule(this)
        ServiceHealthMonitor.log(LogLevel.INFO, "SoundboxApp", "Aplikasi diinisialisasi.")
    }
}
