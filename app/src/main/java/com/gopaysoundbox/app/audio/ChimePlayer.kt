package com.gopaysoundbox.app.audio

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import com.gopaysoundbox.app.R
import com.gopaysoundbox.app.data.ChimeMode
import com.gopaysoundbox.app.data.LogLevel
import com.gopaysoundbox.app.data.ServiceHealthMonitor
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object ChimePlayer {
    private const val TAG = "ChimePlayer"
    private const val SAMPLE_RATE = 44_100
    private val coinChimeSamples: ShortArray by lazy { generateCoinChimeSamples() }
    private val bellShortSamples: ShortArray by lazy { generateBellShortSamples() }

    fun play(context: Context, mode: ChimeMode) {
        when (mode) {
            ChimeMode.COIN_CHIME -> playRawCoinSound(context)
            ChimeMode.BELL_SHORT -> playSamples(bellShortSamples)
            ChimeMode.NONE -> Unit
        }
    }

    private fun playRawCoinSound(context: Context) {
        var player: MediaPlayer? = null
        var afd: AssetFileDescriptor? = null
        try {
            afd = context.resources.openRawResourceFd(R.raw.coin_chime)
            val latch = CountDownLatch(1)
            var playbackError = false

            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            player = MediaPlayer().apply {
                setAudioAttributes(attributes)
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                setOnCompletionListener { latch.countDown() }
                setOnErrorListener { _, what, extra ->
                    ServiceHealthMonitor.log(
                        LogLevel.WARN,
                        TAG,
                        "MediaPlayer coin error (what=$what, extra=$extra)"
                    )
                    playbackError = true
                    latch.countDown()
                    true
                }
                prepare()
                setVolume(1.0f, 1.0f)
                start()
            }

            latch.await(4, TimeUnit.SECONDS)
            if (playbackError) {
                playSamples(coinChimeSamples)
            }
        } catch (e: Exception) {
            ServiceHealthMonitor.log(
                LogLevel.WARN,
                TAG,
                "Gagal memutar MP3 koin, fallback ke nada sintetis: ${e.message}"
            )
            playSamples(coinChimeSamples)
        } finally {
            try {
                player?.release()
            } catch (_: Exception) {
            }
            try {
                afd?.close()
            } catch (_: Exception) {
            }
        }
    }

    private fun playSamples(samples: ShortArray) {
        val bufferSizeBytes = samples.size * 2

        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val format = AudioFormat.Builder()
            .setSampleRate(SAMPLE_RATE)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        val track = AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(format)
            .setBufferSizeInBytes(bufferSizeBytes)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        try {
            if (track.state == AudioTrack.STATE_UNINITIALIZED) {
                ServiceHealthMonitor.log(LogLevel.WARN, TAG, "AudioTrack gagal diinisialisasi.")
                return
            }

            val written = track.write(samples, 0, samples.size)
            if (written <= 0 || track.state != AudioTrack.STATE_INITIALIZED) {
                ServiceHealthMonitor.log(
                    LogLevel.WARN,
                    TAG,
                    "AudioTrack write gagal (written=$written, state=${track.state})."
                )
                return
            }

            track.setVolume(AudioTrack.getMaxVolume())
            track.play()
            val durationMs = (samples.size * 1000L) / SAMPLE_RATE
            Thread.sleep(durationMs + 50L)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        } catch (e: Exception) {
            ServiceHealthMonitor.log(LogLevel.WARN, TAG, "Gagal memutar chime: ${e.message}")
        } finally {
            try {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.stop()
                }
            } catch (_: Exception) {
            }
            try {
                track.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun generateCoinChimeSamples(): ShortArray {
        val n1 = (SAMPLE_RATE * 105) / 1000
        val n2 = (SAMPLE_RATE * 105) / 1000
        val n3 = (SAMPLE_RATE * 290) / 1000
        val out = ShortArray(n1 + n2 + n3)
        fillTone(out, offset = 0, count = n1, freqHz = 1318.51, decayRate = 11.0, harmonic = 0.35)
        fillTone(out, offset = n1, count = n2, freqHz = 1760.00, decayRate = 11.0, harmonic = 0.35)
        fillTone(out, offset = n1 + n2, count = n3, freqHz = 2637.02, decayRate = 7.0, harmonic = 0.30)
        return out
    }

    private fun generateBellShortSamples(): ShortArray {
        val tone1Samples = (SAMPLE_RATE * 165) / 1000
        val tone2Samples = (SAMPLE_RATE * 285) / 1000
        val out = ShortArray(tone1Samples + tone2Samples)
        fillTone(out, offset = 0, count = tone1Samples, freqHz = 880.00, decayRate = 8.0, harmonic = 0.25)
        fillTone(out, offset = tone1Samples, count = tone2Samples, freqHz = 1174.66, decayRate = 6.5, harmonic = 0.25)
        return out
    }

    private fun fillTone(
        out: ShortArray,
        offset: Int,
        count: Int,
        freqHz: Double,
        decayRate: Double,
        harmonic: Double
    ) {
        val attackSamples = (SAMPLE_RATE * 0.008).toInt().coerceAtLeast(1)
        val amplitude = 24_000.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
            val envelope = attack * exp(-decayRate * t)
            val wave = sin(2.0 * PI * freqHz * t) + harmonic * sin(4.0 * PI * freqHz * t)
            val sample = (wave * envelope * amplitude).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[offset + i] = sample.toShort()
        }
    }
}
