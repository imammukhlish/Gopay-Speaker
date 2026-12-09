package com.gopaysoundbox.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.gopaysoundbox.app.data.LogLevel
import com.gopaysoundbox.app.data.ServiceHealthMonitor
import com.gopaysoundbox.app.data.SettingsRepository
import com.gopaysoundbox.app.data.TtsStatus
import com.gopaysoundbox.app.data.VoiceGender
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.ceil

data class SpeechRequest(
    val text: String,
    val forcePlay: Boolean = false,
    val allowRepeat: Boolean = true,
    val overrideVoiceGender: VoiceGender? = null
)

/**
 * Sequential, self-healing TTS engine designed to eliminate silent-TTS failures
 * after long idle periods on Android 13 / MIUI 14.
 */
object SpeechEngine {
    private const val TAG = "SpeechEngine"
    private const val WAKE_LOCK_TAG = "GoPaySoundbox:SpeakWakeLock"
    private const val INIT_TIMEOUT_MS = 6_000L
    private const val UTTERANCE_TIMEOUT_MS = 15_000L
    private const val MAX_RETRIES = 2

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queue = Channel<SpeechRequest>(Channel.UNLIMITED)
    private val utteranceWaiters = ConcurrentHashMap<String, CompletableDeferred<Boolean>>()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var workerStarted = false

    @Volatile
    private var tts: TextToSpeech? = null

    @Volatile
    private var ttsReady = false

    private val ttsInitLock = Any()
    private val ttsInitMutex = Mutex()

    fun init(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
        }
        startWorkerIfNeeded()
    }

    private fun startWorkerIfNeeded() {
        if (workerStarted) return
        synchronized(this) {
            if (workerStarted) return
            workerStarted = true
            scope.launch {
                for (request in queue) {
                    processRequest(request)
                }
            }
        }
    }

    fun prewarm() {
        startWorkerIfNeeded()
        scope.launch {
            ensureTtsInitialized()
        }
    }

    fun enqueue(
        text: String,
        forcePlay: Boolean = false,
        allowRepeat: Boolean = true,
        overrideVoiceGender: VoiceGender? = null
    ) {
        if (text.isBlank()) return
        startWorkerIfNeeded()
        queue.trySend(
            SpeechRequest(
                text = text,
                forcePlay = forcePlay,
                allowRepeat = allowRepeat,
                overrideVoiceGender = overrideVoiceGender
            )
        )
    }

    private suspend fun processRequest(request: SpeechRequest) {
        val ctx = appContext ?: return
        val settings = SettingsRepository.settings.value
        if (!request.forcePlay && !settings.isEnabled) {
            ServiceHealthMonitor.log(LogLevel.INFO, TAG, "Suara nonaktif, melewati pengumuman.")
            return
        }

        val powerManager = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG).apply {
            setReferenceCounted(false)
        }
        val audioManager = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        var focusRequest: AudioFocusRequest? = null

        try {
            wakeLock.acquire(35_000L)
            focusRequest = requestAudioFocus(audioManager)

            if (settings.forceVolumeOnSilent) {
                boostMediaVolumeIfNeeded(audioManager, settings.minVolumePercent)
            }

            ChimePlayer.play(ctx, settings.chimeMode)

            val gender = request.overrideVoiceGender ?: settings.voiceGender
            val spokenOk = speakWithAutoRecovery(
                text = request.text,
                speechRate = settings.speechRate,
                basePitch = settings.speechPitch,
                voiceGender = gender
            )

            if (spokenOk && request.allowRepeat && settings.repeatTwice) {
                delay(550L)
                speakWithAutoRecovery(
                    text = request.text,
                    speechRate = settings.speechRate,
                    basePitch = settings.speechPitch,
                    voiceGender = gender
                )
            }

            if (!spokenOk) {
                ServiceHealthMonitor.log(
                    LogLevel.ERROR,
                    TAG,
                    "Gagal mengucapkan teks setelah pemulihan TTS: ${request.text}"
                )
            }
        } catch (t: Throwable) {
            ServiceHealthMonitor.log(LogLevel.ERROR, TAG, "Error memproses audio: ${t.message}")
        } finally {
            abandonAudioFocus(audioManager, focusRequest)
            try {
                if (wakeLock.isHeld) {
                    wakeLock.release()
                }
            } catch (_: Exception) {
            }
        }
    }

    private suspend fun speakWithAutoRecovery(
        text: String,
        speechRate: Float,
        basePitch: Float,
        voiceGender: VoiceGender
    ): Boolean {
        for (attempt in 0..MAX_RETRIES) {
            val instance = ensureTtsInitialized()
            if (instance == null) {
                ServiceHealthMonitor.log(
                    LogLevel.WARN,
                    TAG,
                    "TTS belum siap (percobaan ${attempt + 1}), mencoba inisialisasi ulang..."
                )
                shutdownTts()
                continue
            }

            ServiceHealthMonitor.setTtsState(TtsStatus.SPEAKING)
            val utteranceId = UUID.randomUUID().toString()
            val waiter = CompletableDeferred<Boolean>()
            utteranceWaiters[utteranceId] = waiter

            try {
                val appliedDistinctVoice = applyVoiceForGender(instance, voiceGender)
                val effectivePitch = if (!appliedDistinctVoice && voiceGender == VoiceGender.MALE) {
                    (basePitch * 0.85f).coerceIn(0.65f, 1.35f)
                } else {
                    basePitch
                }
                instance.setSpeechRate(speechRate)
                instance.setPitch(effectivePitch)

                val params = Bundle().apply {
                    putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
                }
                val result = instance.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
                if (result == TextToSpeech.ERROR) {
                    utteranceWaiters.remove(utteranceId)
                    ServiceHealthMonitor.log(
                        LogLevel.WARN,
                        TAG,
                        "tts.speak() mengembalikan ERROR (percobaan ${attempt + 1}), mereset TTS..."
                    )
                    shutdownTts()
                    continue
                }

                val finishedOk = withTimeoutOrNull(UTTERANCE_TIMEOUT_MS) {
                    waiter.await()
                }

                if (finishedOk == true) {
                    ServiceHealthMonitor.setTtsState(TtsStatus.READY)
                    return true
                }

                ServiceHealthMonitor.log(
                    LogLevel.WARN,
                    TAG,
                    "TTS timeout/error pada percobaan ${attempt + 1}, mereset engine TTS..."
                )
                shutdownTts()
            } catch (e: Exception) {
                ServiceHealthMonitor.log(LogLevel.WARN, TAG, "Exception TTS: ${e.message}")
                shutdownTts()
            } finally {
                utteranceWaiters.remove(utteranceId)
            }
        }

        ServiceHealthMonitor.setTtsState(TtsStatus.ERROR)
        return false
    }

    private fun applyVoiceForGender(instance: TextToSpeech, gender: VoiceGender): Boolean {
        return try {
            val voices = instance.voices?.filter { v ->
                !v.isNetworkConnectionRequired &&
                    (v.locale.language.equals("id", ignoreCase = true) ||
                        v.locale.language.equals("in", ignoreCase = true))
            }.orEmpty()

            if (voices.isEmpty()) {
                return false
            }

            val maleHints = listOf("male", "-c", "-d", "budi", "ard", "id-id-x-idd", "id-id-x-idc")
            val femaleHints = listOf("female", "-a", "-b", "sari", "id-id-x-ida", "id-id-x-idb", "dfz")

            val matched: Voice? = when (gender) {
                VoiceGender.MALE -> voices.firstOrNull { v ->
                    val name = v.name.lowercase()
                    maleHints.any { name.contains(it) }
                }
                VoiceGender.FEMALE -> voices.firstOrNull { v ->
                    val name = v.name.lowercase()
                    femaleHints.any { name.contains(it) }
                }
            }

            if (matched != null) {
                instance.voice = matched
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun ensureTtsInitialized(): TextToSpeech? = ttsInitMutex.withLock {
        val existing = tts
        if (existing != null && ttsReady) {
            return@withLock existing
        }

        val ctx = appContext ?: return@withLock null
        ServiceHealthMonitor.setTtsState(TtsStatus.INITIALIZING)

        val initDeferred = CompletableDeferred<Boolean>()
        lateinit var createdTts: TextToSpeech

        synchronized(ttsInitLock) {
            createdTts = TextToSpeech(ctx) { status ->
                if (!initDeferred.isCompleted) {
                    initDeferred.complete(status == TextToSpeech.SUCCESS)
                }
            }
            tts = createdTts
            ttsReady = false
        }

        val success = withTimeoutOrNull(INIT_TIMEOUT_MS) { initDeferred.await() } == true
        if (!success) {
            ServiceHealthMonitor.setTtsState(TtsStatus.ERROR)
            ServiceHealthMonitor.log(LogLevel.ERROR, TAG, "Inisialisasi TextToSpeech gagal atau timeout.")
            shutdownTts()
            return@withLock null
        }

        configureTtsInstance(createdTts)
        ttsReady = true
        ServiceHealthMonitor.setTtsState(TtsStatus.READY)
        ServiceHealthMonitor.log(LogLevel.INFO, TAG, "TextToSpeech siap digunakan (Bahasa Indonesia).")
        createdTts
    }

    private fun configureTtsInstance(instance: TextToSpeech) {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        instance.setAudioAttributes(attributes)

        val idLocale = Locale("id", "ID")
        val langResult = instance.setLanguage(idLocale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            val fallback = Locale("in", "ID")
            val fbResult = instance.setLanguage(fallback)
            if (fbResult == TextToSpeech.LANG_MISSING_DATA || fbResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                ServiceHealthMonitor.log(
                    LogLevel.WARN,
                    TAG,
                    "Bahasa Indonesia tidak tersedia di TTS, memakai locale default."
                )
            }
        }

        instance.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit

            override fun onDone(utteranceId: String?) {
                if (utteranceId != null) {
                    utteranceWaiters.remove(utteranceId)?.complete(true)
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                if (utteranceId != null) {
                    utteranceWaiters.remove(utteranceId)?.complete(false)
                }
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                if (utteranceId != null) {
                    utteranceWaiters.remove(utteranceId)?.complete(false)
                }
            }
        })
    }

    fun shutdownTts() {
        synchronized(ttsInitLock) {
            ttsReady = false
            val old = tts
            tts = null
            if (old != null) {
                try {
                    old.stop()
                } catch (_: Exception) {
                }
                try {
                    old.shutdown()
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun boostMediaVolumeIfNeeded(audioManager: AudioManager, minVolumePercent: Int) {
        try {
            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            if (maxVol <= 0) return
            val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            val targetVol = ceil(maxVol * (minVolumePercent / 100.0)).toInt().coerceIn(1, maxVol)
            if (currentVol < targetVol) {
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
            }
        } catch (_: Exception) {
        }
    }

    private fun requestAudioFocus(audioManager: AudioManager): AudioFocusRequest? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(attrs)
                    .build()
                audioManager.requestAudioFocus(req)
                req
            } else {
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(
                    null,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun abandonAudioFocus(audioManager: AudioManager, focusRequest: AudioFocusRequest?) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && focusRequest != null) {
                audioManager.abandonAudioFocusRequest(focusRequest)
            } else {
                @Suppress("DEPRECATION")
                audioManager.abandonAudioFocus(null)
            }
        } catch (_: Exception) {
        }
    }
}
