package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

enum class SoundTheme(val id: String, val labelTr: String) {
    WOOD("WOOD", "Klasik Ahşap"),
    CRYSTAL("CRYSTAL", "Kristal"),
    SOFT("SOFT", "Yumuşak");

    companion object {
        fun fromId(id: String): SoundTheme =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: WOOD
    }
}

private enum class SoundCue {
    PAWN_MOVE,
    JUMP_MOVE,
    WALL_PLACE,
    WALL_ROTATE,
    MODE_SWITCH,
    INVALID_MOVE,
    BUTTON_CLICK,
    UNDO,
    LOW_TIME_TICK,
    LOW_TIME_URGENT,
    MATCH_START,
    EMOTE,
    UNLOCK,
    VICTORY,
    DEFEAT
}

/**
 * Reliable procedural board-game audio synthesizer with pre-cached PCM buffers,
 * 3 selectable sound profiles (Wood, Crystal, Soft), real-device AudioTrack buffer safety,
 * and synchronized tactile haptics.
 */
class SoundManager(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var soundVolume: Float = 0.8f

    @Volatile
    var hapticsEnabled: Boolean = true

    @Volatile
    var soundThemeId: String = SoundTheme.WOOD.id

    private val sampleRate = 22050
    private val pcmCache = ConcurrentHashMap<String, ShortArray>()
    private val activeTracks = AtomicInteger(0)
    private val maxConcurrentTracks = 6

    private val audioAttrs by lazy {
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    }

    private val audioFormat by lazy {
        AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
    }

    private val minBufferBytes by lazy {
        val reported = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (reported > 0) reported else 4096
    }

    fun playPawnMove() {
        vibrate(14L, 65)
        playCue(SoundCue.PAWN_MOVE)
    }

    fun playJumpMove() {
        vibrate(20L, 90)
        playCue(SoundCue.JUMP_MOVE)
    }

    fun playWallPlace() {
        vibrate(26L, 110)
        playCue(SoundCue.WALL_PLACE)
    }

    fun playWallRotate() {
        vibrate(9L, 45)
        playCue(SoundCue.WALL_ROTATE)
    }

    fun playModeSwitch() {
        vibrate(8L, 40)
        playCue(SoundCue.MODE_SWITCH)
    }

    fun playInvalidMove() {
        vibrate(34L, 130)
        playCue(SoundCue.INVALID_MOVE)
    }

    fun playButtonClick() {
        vibrate(7L, 32)
        playCue(SoundCue.BUTTON_CLICK)
    }

    fun playUndo() {
        vibrate(12L, 50)
        playCue(SoundCue.UNDO)
    }

    fun playLowTimeTick(secondsLeft: Int) {
        if (secondsLeft <= 3) {
            vibrate(14L, 75)
            playCue(SoundCue.LOW_TIME_URGENT)
        } else {
            playCue(SoundCue.LOW_TIME_TICK)
        }
    }

    fun playMatchStart() {
        vibrate(22L, 80)
        playCue(SoundCue.MATCH_START)
    }

    fun playEmote() {
        vibrate(10L, 45)
        playCue(SoundCue.EMOTE)
    }

    fun playUnlock() {
        vibrate(32L, 105)
        playCue(SoundCue.UNLOCK)
    }

    fun playVictory() {
        vibrate(65L, 140)
        playCue(SoundCue.VICTORY)
    }

    fun playDefeat() {
        vibrate(45L, 90)
        playCue(SoundCue.DEFEAT)
    }

    fun playTestPreview() {
        vibrate(16L, 70)
        if (!soundEnabled || soundVolume <= 0.01f) return
        val theme = SoundTheme.fromId(soundThemeId)
        val vol = soundVolume.coerceIn(0.05f, 1f)
        scope.launch {
            playCachedPcm(SoundCue.PAWN_MOVE, theme, vol)
            delay(170L)
            playCachedPcm(SoundCue.WALL_PLACE, theme, vol)
            delay(210L)
            playCachedPcm(SoundCue.UNLOCK, theme, vol)
        }
    }

    private fun playCue(cue: SoundCue) {
        if (!soundEnabled || soundVolume <= 0.01f) return
        val theme = SoundTheme.fromId(soundThemeId)
        val vol = soundVolume.coerceIn(0.02f, 1f)
        scope.launch {
            playCachedPcm(cue, theme, vol)
        }
    }

    private fun playCachedPcm(cue: SoundCue, theme: SoundTheme, volume: Float) {
        if (activeTracks.get() >= maxConcurrentTracks) return
        val basePcm = getOrSynthesize(cue, theme)
        if (basePcm.isEmpty()) return

        val scaledSamples = max(basePcm.size, minBufferBytes / 2)
        val scaledPcm = ShortArray(scaledSamples)
        for (i in basePcm.indices) {
            val v = (basePcm[i] * volume).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            scaledPcm[i] = v.toShort()
        }

        val bufferBytes = scaledPcm.size * 2
        var track: AudioTrack? = null
        var counted = false
        try {
            track = AudioTrack.Builder()
                .setAudioAttributes(audioAttrs)
                .setAudioFormat(audioFormat)
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            if (track.state != AudioTrack.STATE_INITIALIZED) {
                Log.w("SoundManager", "AudioTrack init failed for $cue")
                return
            }

            val written = track.write(scaledPcm, 0, scaledPcm.size, AudioTrack.WRITE_BLOCKING)
            if (written <= 0) {
                Log.w("SoundManager", "AudioTrack write returned $written for $cue")
                return
            }

            activeTracks.incrementAndGet()
            counted = true
            track.play()

            val durationMs = (basePcm.size * 1000L) / sampleRate
            Thread.sleep(durationMs + 140L)
            try {
                track.stop()
            } catch (_: Exception) {
            }
        } catch (e: Exception) {
            Log.w("SoundManager", "Ses çalınamadı ($cue): ${e.message}")
        } finally {
            try {
                track?.release()
            } catch (_: Exception) {
            }
            if (counted) {
                activeTracks.decrementAndGet()
            }
        }
    }

    private fun getOrSynthesize(cue: SoundCue, theme: SoundTheme): ShortArray {
        val key = "${theme.id}_${cue.name}"
        return pcmCache.getOrPut(key) { synthesize(cue, theme) }
    }

    private fun synthesize(cue: SoundCue, theme: SoundTheme): ShortArray {
        return when (cue) {
            SoundCue.PAWN_MOVE -> when (theme) {
                SoundTheme.WOOD -> renderSequence(
                    notes = listOf(Note(290.0, 75, 0.85, noiseMix = 0.24, decay = 36.0, glideTo = 175.0))
                )
                SoundTheme.CRYSTAL -> renderSequence(
                    notes = listOf(Note(784.0, 95, 0.72, overtone2 = 0.45, decay = 26.0))
                )
                SoundTheme.SOFT -> renderSequence(
                    notes = listOf(Note(330.0, 90, 0.74, overtone2 = 0.10, decay = 28.0))
                )
            }

            SoundCue.JUMP_MOVE -> when (theme) {
                SoundTheme.WOOD -> renderSequence(
                    notes = listOf(
                        Note(280.0, 58, 0.78, noiseMix = 0.18, decay = 34.0, glideTo = 420.0),
                        Note(495.0, 95, 0.82, overtone2 = 0.28, decay = 22.0)
                    )
                )
                SoundTheme.CRYSTAL -> renderSequence(
                    notes = listOf(
                        Note(659.25, 65, 0.65, overtone2 = 0.45, decay = 24.0),
                        Note(987.77, 115, 0.75, overtone2 = 0.42, decay = 18.0)
                    )
                )
                SoundTheme.SOFT -> renderSequence(
                    notes = listOf(
                        Note(349.23, 70, 0.68, decay = 24.0),
                        Note(523.25, 110, 0.74, decay = 19.0)
                    )
                )
            }

            SoundCue.WALL_PLACE -> when (theme) {
                SoundTheme.WOOD -> renderSequence(
                    notes = listOf(
                        Note(195.0, 55, 0.90, noiseMix = 0.34, decay = 32.0, glideTo = 115.0),
                        Note(148.0, 95, 0.85, noiseMix = 0.22, decay = 24.0, glideTo = 92.0)
                    )
                )
                SoundTheme.CRYSTAL -> renderSequence(
                    notes = listOf(
                        Note(440.0, 55, 0.72, overtone2 = 0.50, decay = 32.0),
                        Note(329.63, 105, 0.78, overtone2 = 0.40, decay = 22.0)
                    )
                )
                SoundTheme.SOFT -> renderSequence(
                    notes = listOf(
                        Note(220.0, 65, 0.78, overtone2 = 0.14, decay = 26.0, glideTo = 165.0),
                        Note(165.0, 95, 0.74, overtone2 = 0.12, decay = 22.0)
                    )
                )
            }

            SoundCue.WALL_ROTATE -> when (theme) {
                SoundTheme.WOOD -> renderSequence(
                    notes = listOf(Note(520.0, 42, 0.58, noiseMix = 0.20, decay = 55.0, glideTo = 640.0))
                )
                SoundTheme.CRYSTAL -> renderSequence(
                    notes = listOf(Note(1046.5, 45, 0.48, overtone2 = 0.35, decay = 48.0))
                )
                SoundTheme.SOFT -> renderSequence(
                    notes = listOf(Note(460.0, 48, 0.48, decay = 42.0))
                )
            }

            SoundCue.MODE_SWITCH -> renderSequence(
                notes = listOf(
                    Note(
                        freq = when (theme) {
                            SoundTheme.WOOD -> 415.0
                            SoundTheme.CRYSTAL -> 880.0
                            SoundTheme.SOFT -> 392.0
                        },
                        durationMs = 46,
                        gain = 0.52,
                        overtone2 = if (theme == SoundTheme.CRYSTAL) 0.35 else 0.18,
                        decay = 46.0
                    )
                )
            )

            SoundCue.INVALID_MOVE -> renderSequence(
                notes = listOf(
                    Note(180.0, 75, 0.78, overtone2 = 0.35, noiseMix = 0.14, decay = 24.0),
                    Note(132.0, 110, 0.80, overtone2 = 0.32, noiseMix = 0.12, decay = 20.0)
                ),
                gapMs = 24
            )

            SoundCue.BUTTON_CLICK -> renderSequence(
                notes = listOf(
                    Note(
                        freq = when (theme) {
                            SoundTheme.WOOD -> 540.0
                            SoundTheme.CRYSTAL -> 1174.66
                            SoundTheme.SOFT -> 440.0
                        },
                        durationMs = 30,
                        gain = 0.42,
                        noiseMix = if (theme == SoundTheme.WOOD) 0.12 else 0.0,
                        decay = 68.0
                    )
                )
            )

            SoundCue.UNDO -> renderSequence(
                notes = listOf(
                    Note(523.25, 50, 0.60, decay = 36.0),
                    Note(349.23, 80, 0.64, decay = 28.0)
                )
            )

            SoundCue.LOW_TIME_TICK -> renderSequence(
                notes = listOf(Note(920.0, 34, 0.48, noiseMix = 0.10, decay = 65.0))
            )

            SoundCue.LOW_TIME_URGENT -> renderSequence(
                notes = listOf(
                    Note(1080.0, 42, 0.68, overtone2 = 0.25, decay = 48.0),
                    Note(1320.0, 48, 0.56, overtone2 = 0.25, decay = 44.0)
                ),
                gapMs = 18
            )

            SoundCue.MATCH_START -> when (theme) {
                SoundTheme.WOOD -> renderChord(
                    freqs = doubleArrayOf(261.63, 329.63, 392.0),
                    durationMs = 320,
                    decay = 9.0,
                    gain = 0.72,
                    arpeggioMs = 55
                )
                SoundTheme.CRYSTAL -> renderChord(
                    freqs = doubleArrayOf(523.25, 659.25, 783.99),
                    durationMs = 340,
                    decay = 8.0,
                    gain = 0.65,
                    overtone2 = 0.42,
                    arpeggioMs = 60
                )
                SoundTheme.SOFT -> renderChord(
                    freqs = doubleArrayOf(293.66, 369.99, 440.0),
                    durationMs = 340,
                    decay = 7.5,
                    gain = 0.68,
                    arpeggioMs = 70
                )
            }

            SoundCue.EMOTE -> renderSequence(
                notes = listOf(Note(540.0, 75, 0.66, decay = 28.0, glideTo = 860.0))
            )

            SoundCue.UNLOCK -> renderChord(
                freqs = doubleArrayOf(523.25, 659.25, 783.99, 1046.5),
                durationMs = 420,
                decay = 7.2,
                gain = 0.76,
                overtone2 = if (theme == SoundTheme.CRYSTAL) 0.42 else 0.24,
                arpeggioMs = 65
            )

            SoundCue.VICTORY -> renderSequence(
                notes = listOf(
                    Note(392.0, 105, 0.78, overtone2 = 0.28, decay = 12.0),
                    Note(493.88, 105, 0.80, overtone2 = 0.28, decay = 12.0),
                    Note(587.33, 110, 0.82, overtone2 = 0.30, decay = 11.0),
                    Note(783.99, 320, 0.88, overtone2 = 0.34, decay = 5.5)
                )
            )

            SoundCue.DEFEAT -> renderSequence(
                notes = listOf(
                    Note(329.63, 130, 0.72, overtone2 = 0.20, decay = 10.0),
                    Note(277.18, 145, 0.72, overtone2 = 0.18, decay = 9.0),
                    Note(220.0, 290, 0.76, overtone2 = 0.16, decay = 5.8)
                )
            )
        }
    }

    private data class Note(
        val freq: Double,
        val durationMs: Int,
        val gain: Double,
        val overtone2: Double = 0.22,
        val noiseMix: Double = 0.0,
        val decay: Double = 24.0,
        val glideTo: Double? = null
    )

    private fun renderSequence(notes: List<Note>, gapMs: Int = 0): ShortArray {
        val gapSamples = (sampleRate * gapMs) / 1000
        val totalSamples = notes.sumOf { (sampleRate * it.durationMs) / 1000 } +
            gapSamples * (notes.size - 1).coerceAtLeast(0)
        if (totalSamples <= 0) return ShortArray(0)

        val pcm = ShortArray(totalSamples)
        var offset = 0
        val rng = Random(42)

        notes.forEachIndexed { idx, note ->
            val count = (sampleRate * note.durationMs) / 1000
            var phase = 0.0
            for (n in 0 until count) {
                val t = n.toDouble() / sampleRate
                val progress = n.toDouble() / count.coerceAtLeast(1)
                val f = if (note.glideTo != null) {
                    note.freq + (note.glideTo - note.freq) * progress
                } else note.freq
                phase += (2.0 * PI * f) / sampleRate

                val attack = 1.0 - exp(-420.0 * t)
                val env = exp(-note.decay * t) * attack
                val body = sin(phase) +
                    note.overtone2 * sin(2.0 * phase) +
                    (note.overtone2 * 0.28) * sin(3.0 * phase)
                val noise = if (note.noiseMix > 0.0) {
                    (rng.nextDouble() * 2.0 - 1.0) * exp(-110.0 * t) * note.noiseMix
                } else 0.0
                val raw = (body * env + noise) * note.gain
                val shaped = tanh(raw)
                val sampleInt = (shaped * Short.MAX_VALUE * 0.92).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                pcm[offset + n] = sampleInt.toShort()
            }
            offset += count
            if (idx < notes.lastIndex) offset += gapSamples
        }
        return pcm
    }

    private fun renderChord(
        freqs: DoubleArray,
        durationMs: Int,
        decay: Double,
        gain: Double,
        overtone2: Double = 0.22,
        arpeggioMs: Int = 45
    ): ShortArray {
        val totalMs = durationMs + arpeggioMs * (freqs.size - 1).coerceAtLeast(0)
        val totalSamples = (sampleRate * totalMs) / 1000
        if (totalSamples <= 0) return ShortArray(0)

        val pcm = ShortArray(totalSamples)
        val mix = DoubleArray(totalSamples)
        val norm = 1.0 / freqs.size.coerceAtLeast(1)

        freqs.forEachIndexed { idx, freq ->
            val startSample = (sampleRate * idx * arpeggioMs) / 1000
            for (n in startSample until totalSamples) {
                val t = (n - startSample).toDouble() / sampleRate
                val env = exp(-decay * t) * (1.0 - exp(-350.0 * t))
                val wave = sin(2.0 * PI * freq * t) +
                    overtone2 * sin(4.0 * PI * freq * t)
                mix[n] += wave * env * norm
            }
        }

        for (i in 0 until totalSamples) {
            val shaped = tanh(mix[i] * gain * 1.4)
            pcm[i] = (shaped * Short.MAX_VALUE * 0.92).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return pcm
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
}
