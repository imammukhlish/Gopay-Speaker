package com.gopaysoundbox.app.data

import android.content.Context
import android.content.SharedPreferences
import com.gopaysoundbox.app.core.SpeechTemplateFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

enum class ChimeMode(val label: String) {
    COIN_CHIME("Efek Koin Emas (Gopay Chime)"),
    BELL_SHORT("Nada Bell Ringkas"),
    NONE("Tanpa Nada (Langsung Ucapan)")
}

enum class VoiceGender(val label: String, val subtitle: String) {
    FEMALE("Bahasa Indonesia - Wanita (Sari)", "Suara jernih & ramah"),
    MALE("Bahasa Indonesia - Pria (Budi)", "Suara tegas & mantap")
}

data class SoundboxSettings(
    val isEnabled: Boolean = true,
    val speechTemplate: String = SpeechTemplateFormatter.DEFAULT_TEMPLATE,
    val strictKeywordFilter: Boolean = true,
    val voiceGender: VoiceGender = VoiceGender.FEMALE,
    val chimeMode: ChimeMode = ChimeMode.COIN_CHIME,
    val minVolumePercent: Int = 85,
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.0f,
    val forceVolumeOnSilent: Boolean = true,
    val repeatTwice: Boolean = false
)

object SettingsRepository {
    private const val PREFS_NAME = "gopay_soundbox_prefs"
    private const val KEY_ENABLED = "is_enabled"
    private const val KEY_TEMPLATE = "speech_template"
    private const val KEY_STRICT_FILTER = "strict_keyword_filter"
    private const val KEY_VOICE_GENDER = "voice_gender"
    private const val KEY_CHIME_MODE = "chime_mode"
    private const val KEY_MIN_VOLUME = "min_volume_percent"
    private const val KEY_SPEECH_RATE = "speech_rate"
    private const val KEY_SPEECH_PITCH = "speech_pitch"
    private const val KEY_FORCE_SILENT = "force_volume_on_silent"
    private const val KEY_REPEAT_TWICE = "repeat_twice"
    private const val KEY_DEDUP_KEYS = "dedup_keys_json"
    private const val KEY_LAST_HEARTBEAT_MS = "last_heartbeat_ms"

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _settings = MutableStateFlow(SoundboxSettings())
    val settings: StateFlow<SoundboxSettings> = _settings.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            _settings.value = loadFromPrefs(sp)
        }
    }

    private fun loadFromPrefs(sp: SharedPreferences): SoundboxSettings {
        val voiceName = sp.getString(KEY_VOICE_GENDER, VoiceGender.FEMALE.name)
        val chimeName = sp.getString(KEY_CHIME_MODE, ChimeMode.COIN_CHIME.name)
        return SoundboxSettings(
            isEnabled = sp.getBoolean(KEY_ENABLED, true),
            speechTemplate = sp.getString(KEY_TEMPLATE, SpeechTemplateFormatter.DEFAULT_TEMPLATE)
                ?: SpeechTemplateFormatter.DEFAULT_TEMPLATE,
            strictKeywordFilter = sp.getBoolean(KEY_STRICT_FILTER, true),
            voiceGender = runCatching { VoiceGender.valueOf(voiceName ?: "") }
                .getOrDefault(VoiceGender.FEMALE),
            chimeMode = runCatching { ChimeMode.valueOf(chimeName ?: "") }
                .getOrDefault(ChimeMode.COIN_CHIME),
            minVolumePercent = sp.getInt(KEY_MIN_VOLUME, 85).coerceIn(30, 100),
            speechRate = sp.getFloat(KEY_SPEECH_RATE, 1.0f).coerceIn(0.75f, 1.50f),
            speechPitch = sp.getFloat(KEY_SPEECH_PITCH, 1.0f).coerceIn(0.75f, 1.35f),
            forceVolumeOnSilent = sp.getBoolean(KEY_FORCE_SILENT, true),
            repeatTwice = sp.getBoolean(KEY_REPEAT_TWICE, false)
        )
    }

    fun update(transform: (SoundboxSettings) -> SoundboxSettings) {
        val next = transform(_settings.value).let { s ->
            s.copy(
                minVolumePercent = s.minVolumePercent.coerceIn(30, 100),
                speechRate = s.speechRate.coerceIn(0.75f, 1.50f),
                speechPitch = s.speechPitch.coerceIn(0.75f, 1.35f)
            )
        }
        _settings.value = next
        prefs?.edit()?.apply {
            putBoolean(KEY_ENABLED, next.isEnabled)
            putString(KEY_TEMPLATE, next.speechTemplate)
            putBoolean(KEY_STRICT_FILTER, next.strictKeywordFilter)
            putString(KEY_VOICE_GENDER, next.voiceGender.name)
            putString(KEY_CHIME_MODE, next.chimeMode.name)
            putInt(KEY_MIN_VOLUME, next.minVolumePercent)
            putFloat(KEY_SPEECH_RATE, next.speechRate)
            putFloat(KEY_SPEECH_PITCH, next.speechPitch)
            putBoolean(KEY_FORCE_SILENT, next.forceVolumeOnSilent)
            putBoolean(KEY_REPEAT_TWICE, next.repeatTwice)
            apply()
        }
    }

    fun getLastHeartbeatMs(): Long {
        return prefs?.getLong(KEY_LAST_HEARTBEAT_MS, 0L) ?: 0L
    }

    fun updateLastHeartbeatMs(timestampMs: Long) {
        prefs?.edit()?.putLong(KEY_LAST_HEARTBEAT_MS, timestampMs)?.apply()
    }

    fun loadDedupKeys(): List<String> {
        val raw = prefs?.getString(KEY_DEDUP_KEYS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    add(arr.getString(i))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveDedupKeys(keys: List<String>) {
        val arr = JSONArray()
        keys.forEach { arr.put(it) }
        prefs?.edit()?.putString(KEY_DEDUP_KEYS, arr.toString())?.apply()
    }
}
