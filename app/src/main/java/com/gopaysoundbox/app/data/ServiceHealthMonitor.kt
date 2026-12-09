package com.gopaysoundbox.app.data

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class LogLevel {
    INFO,
    WARN,
    ERROR,
    PAYMENT
}

data class LogEntry(
    val id: Long,
    val timestampMs: Long,
    val level: LogLevel,
    val tag: String,
    val message: String
)

enum class TtsStatus(val label: String) {
    UNINITIALIZED("Belum Siap"),
    INITIALIZING("Menyiapkan..."),
    READY("Siap (ID)"),
    SPEAKING("Sedang Bicara"),
    ERROR("Perlu Pemulihan")
}

data class HealthState(
    val isListenerConnected: Boolean = false,
    val isForegroundRunning: Boolean = false,
    val ttsState: TtsStatus = TtsStatus.UNINITIALIZED,
    val lastEventTimeMs: Long = 0L,
    val rebindCount: Int = 0,
    val logs: List<LogEntry> = emptyList()
)

object ServiceHealthMonitor {
    private const val LOGCAT_TAG = "GoPaySoundbox"
    private const val MAX_LOGS = 100

    private var nextLogId = 1L
    private val lock = Any()

    private val _state = MutableStateFlow(HealthState())
    val state: StateFlow<HealthState> = _state.asStateFlow()

    fun setListenerConnected(connected: Boolean) {
        _state.update {
            it.copy(
                isListenerConnected = connected,
                lastEventTimeMs = System.currentTimeMillis()
            )
        }
    }

    fun setForegroundRunning(running: Boolean) {
        _state.update { it.copy(isForegroundRunning = running) }
    }

    fun setTtsState(status: TtsStatus) {
        _state.update { it.copy(ttsState = status) }
    }

    fun incrementRebindCount() {
        _state.update { it.copy(rebindCount = it.rebindCount + 1) }
    }

    fun log(level: LogLevel, tag: String, message: String) {
        when (level) {
            LogLevel.ERROR -> Log.e(LOGCAT_TAG, "[$tag] $message")
            LogLevel.WARN -> Log.w(LOGCAT_TAG, "[$tag] $message")
            LogLevel.INFO, LogLevel.PAYMENT -> Log.i(LOGCAT_TAG, "[$tag] $message")
        }

        val entry: LogEntry
        synchronized(lock) {
            entry = LogEntry(
                id = nextLogId++,
                timestampMs = System.currentTimeMillis(),
                level = level,
                tag = tag,
                message = message
            )
        }

        _state.update { current ->
            val updated = (listOf(entry) + current.logs).take(MAX_LOGS)
            current.copy(
                lastEventTimeMs = entry.timestampMs,
                logs = updated
            )
        }
    }

    fun clearLogs() {
        _state.update { it.copy(logs = emptyList()) }
    }
}
