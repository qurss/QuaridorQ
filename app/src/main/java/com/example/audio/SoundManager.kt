package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight procedural wooden board game sound synthesizer + haptic feedback manager.
 * Produces warm, unobtrusive tactile audio without requiring large external sound assets.
 */
class SoundManager(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var soundVolume: Float = 0.7f

    @Volatile
    var hapticsEnabled: Boolean = true

    private val sampleRate = 22050

    fun playPawnMove() {
        vibrate(14L, 55)
        if (!soundEnabled || soundVolume <= 0.01f) return
        scope.launch {
            playTone(
                freqs = doubleArrayOf(310.0),
                durationsMs = intArrayOf(65),
                decayRate = 38.0,
                volume = 0.35f * soundVolume
            )
        }
    }

    fun playWallPlace() {
        vibrate(24L, 85)
        if (!soundEnabled || soundVolume <= 0.01f) return
        scope.launch {
            playTone(
                freqs = doubleArrayOf(185.0, 140.0),
                durationsMs = intArrayOf(50, 75),
                decayRate = 30.0,
                volume = 0.45f * soundVolume
            )
        }
    }

    fun playInvalidMove() {
        vibrate(32L, 110)
        if (!soundEnabled || soundVolume <= 0.01f) return
        scope.launch {
            playTone(
                freqs = doubleArrayOf(160.0, 130.0),
                durationsMs = intArrayOf(70, 90),
                decayRate = 24.0,
                volume = 0.3f * soundVolume
            )
        }
    }

    fun playButtonClick() {
        vibrate(8L, 35)
        if (!soundEnabled || soundVolume <= 0.01f) return
        scope.launch {
            playTone(
                freqs = doubleArrayOf(460.0),
                durationsMs = intArrayOf(28),
                decayRate = 55.0,
                volume = 0.16f * soundVolume
            )
        }
    }

    fun playVictory() {
        vibrate(60L, 120)
        if (!soundEnabled || soundVolume <= 0.01f) return
        scope.launch {
            playTone(
                freqs = doubleArrayOf(392.0, 493.88, 587.33, 783.99),
                durationsMs = intArrayOf(110, 110, 110, 260),
                decayRate = 9.0,
                volume = 0.32f * soundVolume
            )
        }
    }

    fun playDefeat() {
        vibrate(45L, 80)
        if (!soundEnabled || soundVolume <= 0.01f) return
        scope.launch {
            playTone(
                freqs = doubleArrayOf(329.63, 277.18, 220.0),
                durationsMs = intArrayOf(130, 140, 250),
                decayRate = 10.0,
                volume = 0.28f * soundVolume
            )
        }
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
        if (!hapticsEnabled) return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(durationMs)
                }
            }
        } catch (_: Exception) {
            // Ignore devices without vibrator support
        }
    }

    private fun playTone(
        freqs: DoubleArray,
        durationsMs: IntArray,
        decayRate: Double,
        volume: Float
    ) {
        try {
            var totalSamples = 0
            for (d in durationsMs) totalSamples += (sampleRate * d) / 1000
            if (totalSamples <= 0) return

            val pcm = ShortArray(totalSamples)
            var offset = 0
            for (i in freqs.indices) {
                val freq = freqs[i]
                val count = (sampleRate * durationsMs[i]) / 1000
                for (n in 0 until count) {
                    val t = n.toDouble() / sampleRate
                    val envelope = exp(-decayRate * t) * (1.0 - exp(-280.0 * t))
                    val sample = (sin(2.0 * PI * freq * t) + 0.25 * sin(4.0 * PI * freq * t)) * envelope * volume
                    val clamped = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    pcm[offset + n] = clamped.toShort()
                }
                offset += count
            }

            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            val bufferBytes = pcm.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            val sleepMs = (durationsMs.sum() + 80).toLong()
            Thread.sleep(sleepMs)
            track.release()
        } catch (_: Exception) {
            // Audio device unavailable or muted
        }
    }
}
