package com.gopaysoundbox.app.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.gopaysoundbox.app.data.ChimeMode
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Synthesizes and plays opening chime tones via AudioTrack.
 * Requires no external audio assets and cannot fail from missing resources.
 */
object ChimePlayer {
    private const val SAMPLE_RATE = 44_100
    private val coinChimeSamples: ShortArray by lazy { generateCoinChimeSamples() }
    private val bellShortSamples: ShortArray by lazy { generateBellShortSamples() }

    fun play(mode: ChimeMode) {
        when (mode) {
            ChimeMode.COIN_CHIME -> playSamples(coinChimeSamples)
            ChimeMode.BELL_SHORT -> playSamples(bellShortSamples)
            ChimeMode.NONE -> Unit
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
            if (track.state != AudioTrack.STATE_INITIALIZED) {
                return
            }
            track.write(samples, 0, samples.size)
            track.play()
            val durationMs = (samples.size * 1000L) / SAMPLE_RATE
            Thread.sleep(durationMs + 40L)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        } catch (_: Exception) {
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
        val n1 = (SAMPLE_RATE * 110) / 1000
        val n2 = (SAMPLE_RATE * 110) / 1000
        val n3 = (SAMPLE_RATE * 260) / 1000
        val out = ShortArray(n1 + n2 + n3)
        // Bright 3-note coin sparkle: B5 -> E6 -> G#6
        fillTone(out, offset = 0, count = n1, freqHz = 987.77, decayRate = 10.0, harmonic = 0.35)
        fillTone(out, offset = n1, count = n2, freqHz = 1318.51, decayRate = 10.0, harmonic = 0.35)
        fillTone(out, offset = n1 + n2, count = n3, freqHz = 1661.22, decayRate = 6.5, harmonic = 0.40)
        return out
    }

    private fun generateBellShortSamples(): ShortArray {
        val tone1Samples = (SAMPLE_RATE * 160) / 1000
        val tone2Samples = (SAMPLE_RATE * 260) / 1000
        val out = ShortArray(tone1Samples + tone2Samples)
        fillTone(out, offset = 0, count = tone1Samples, freqHz = 880.0, decayRate = 8.0, harmonic = 0.25)
        fillTone(out, offset = tone1Samples, count = tone2Samples, freqHz = 1318.5, decayRate = 7.0, harmonic = 0.25)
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
        val amplitude = 17_500.0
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
