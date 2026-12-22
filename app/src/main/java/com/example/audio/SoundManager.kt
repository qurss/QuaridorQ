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
import com.example.game.CosmeticRarity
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

/**
 * Reliable procedural board-game audio engine with pre-cached PCM buffers,
 * 6 selectable sound themes, 49 unique gameplay/UI sound cues, and
 * 20 bespoke Pawn Aura sound signatures.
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

    @Volatile
    var equippedAuraId: String = "aura_pulse_gold"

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

    // --- Public Gameplay & UI Cues ---

    fun playCue(cue: SoundCue) {
        when (cue) {
            SoundCue.PAWN_MOVE -> vibrate(14L, 65)
            SoundCue.JUMP_OVER -> vibrate(20L, 90)
            SoundCue.DIAGONAL_JUMP -> vibrate(22L, 95)
            SoundCue.WALL_PREVIEW -> vibrate(8L, 42)
            SoundCue.WALL_PLACE -> vibrate(26L, 110)
            SoundCue.WALL_ROTATE -> vibrate(9L, 45)
            SoundCue.WALL_CANCEL -> vibrate(8L, 38)
            SoundCue.INVALID_MOVE -> vibrate(34L, 130)
            SoundCue.MATCH_START, SoundCue.TOURNAMENT_START -> vibrate(22L, 82)
            SoundCue.TOURNAMENT_WIN, SoundCue.VICTORY -> vibrate(65L, 145)
            SoundCue.DEFEAT, SoundCue.RESIGN -> vibrate(45L, 90)
            SoundCue.LEVEL_UP, SoundCue.UNLOCK, SoundCue.QUEST_CLAIM, SoundCue.PUZZLE_SOLVED -> vibrate(32L, 108)
            SoundCue.LOW_TIME_URGENT, SoundCue.TIMEOUT -> vibrate(18L, 88)
            SoundCue.PUZZLE_WRONG, SoundCue.CONNECTION_ERROR -> vibrate(28L, 115)
            SoundCue.MATCH_FOUND, SoundCue.SOCIAL_PING, SoundCue.CONNECTION_OK -> vibrate(18L, 78)
            SoundCue.EMOTE, SoundCue.COPY_CODE, SoundCue.HINT -> vibrate(10L, 48)
            SoundCue.LOW_TIME_TICK, SoundCue.OPPONENT_TURN -> Unit
            else -> vibrate(7L, 32)
        }
        dispatchCue(cue)
    }

    fun playPawnMove() {
        playCue(SoundCue.PAWN_MOVE)
        // Subtle aura acoustic flourish when player has a non-plain aura equipped
        if (equippedAuraId != "aura_none" && soundEnabled && soundVolume > 0.05f) {
            scope.launch {
                delay(55L)
                playPcm("aura_subtle_$equippedAuraId", volumeScale = 0.28f) {
                    synthesizeAura(SoundCatalog.auraSound(equippedAuraId), subtle = true)
                }
            }
        }
    }

    fun playJumpMove() = playCue(SoundCue.JUMP_OVER)
    fun playDiagonalJump() = playCue(SoundCue.DIAGONAL_JUMP)
    fun playWallPreview() = playCue(SoundCue.WALL_PREVIEW)
    fun playWallPlace() = playCue(SoundCue.WALL_PLACE)
    fun playWallRotate() = playCue(SoundCue.WALL_ROTATE)
    fun playWallCancel() = playCue(SoundCue.WALL_CANCEL)
    fun playModeSwitch(isWallMode: Boolean? = null) {
        when (isWallMode) {
            true -> playCue(SoundCue.MODE_WALL)
            false -> playCue(SoundCue.MODE_PAWN)
            null -> playCue(SoundCue.MODE_PAWN)
        }
    }
    fun playInvalidMove() = playCue(SoundCue.INVALID_MOVE)
    fun playButtonClick() = playCue(SoundCue.BUTTON_CLICK)
    fun playTabSelect(tabIndex: Int) {
        val cue = when (tabIndex) {
            0 -> SoundCue.TAB_PLAY
            1 -> SoundCue.TAB_SOCIAL
            2 -> SoundCue.TAB_LEADERBOARD
            3 -> SoundCue.TAB_PROFILE
            else -> SoundCue.TAB_SETTINGS
        }
        playCue(cue)
    }
    fun playSheetOpen() = playCue(SoundCue.SHEET_OPEN)
    fun playSheetClose() = playCue(SoundCue.SHEET_CLOSE)
    fun playToggle(enabled: Boolean) = playCue(if (enabled) SoundCue.TOGGLE_ON else SoundCue.TOGGLE_OFF)
    fun playThemeApply() = playCue(SoundCue.THEME_APPLY)
    fun playBoardFlip() = playCue(SoundCue.BOARD_FLIP)
    fun playPathToggle() = playCue(SoundCue.PATH_TOGGLE)
    fun playHint() = playCue(SoundCue.HINT)
    fun playUndo() = playCue(SoundCue.UNDO)
    fun playReplayTick() = playCue(SoundCue.REPLAY_TICK)
    fun playMatchStart() = playCue(SoundCue.MATCH_START)
    fun playTournamentStart() = playCue(SoundCue.TOURNAMENT_START)
    fun playYourTurn() = playCue(SoundCue.YOUR_TURN)
    fun playOpponentTurn() = playCue(SoundCue.OPPONENT_TURN)
    fun playLowTimeTick(secondsLeft: Int) =
        playCue(if (secondsLeft <= 3) SoundCue.LOW_TIME_URGENT else SoundCue.LOW_TIME_TICK)
    fun playTimeout() = playCue(SoundCue.TIMEOUT)
    fun playResign() = playCue(SoundCue.RESIGN)
    fun playVictory() = playCue(SoundCue.VICTORY)
    fun playDefeat() = playCue(SoundCue.DEFEAT)
    fun playQuestClaim() = playCue(SoundCue.QUEST_CLAIM)
    fun playLevelUp() = playCue(SoundCue.LEVEL_UP)
    fun playUnlock() = playCue(SoundCue.UNLOCK)
    fun playTournamentWin() = playCue(SoundCue.TOURNAMENT_WIN)
    fun playPuzzleStep() = playCue(SoundCue.PUZZLE_STEP)
    fun playPuzzleWrong() = playCue(SoundCue.PUZZLE_WRONG)
    fun playPuzzleSolved() = playCue(SoundCue.PUZZLE_SOLVED)
    fun playEmote() = playCue(SoundCue.EMOTE)
    fun playCopyCode() = playCue(SoundCue.COPY_CODE)
    fun playMatchFound() = playCue(SoundCue.MATCH_FOUND)
    fun playSocialPing() = playCue(SoundCue.SOCIAL_PING)
    fun playConnectionOk() = playCue(SoundCue.CONNECTION_OK)
    fun playConnectionError() = playCue(SoundCue.CONNECTION_ERROR)

    /** Plays the unique signature sound for any of the 20 Pawn Auras. */
    fun playAuraSignature(auraId: String) {
        vibrate(18L, 75)
        if (!soundEnabled || soundVolume <= 0.01f) return
        val profile = SoundCatalog.auraSound(auraId)
        scope.launch {
            playPcm("aura_full_${profile.auraId}", volumeScale = 0.92f) {
                synthesizeAura(profile, subtle = false)
            }
        }
    }

    /** Plays a rarity-tuned shimmer when previewing/equipping Frames or Titles. */
    fun playRarityChime(rarity: CosmeticRarity, isTitle: Boolean = false) {
        vibrate(12L, 60)
        if (!soundEnabled || soundVolume <= 0.01f) return
        val key = "rarity_${rarity.name}_${if (isTitle) "t" else "f"}"
        scope.launch {
            playPcm(key, volumeScale = 0.85f) {
                val base = when (rarity) {
                    CosmeticRarity.YAYGIN -> doubleArrayOf(392.0, 493.88)
                    CosmeticRarity.NADIR -> doubleArrayOf(440.0, 554.37, 659.25)
                    CosmeticRarity.DESTANSI -> doubleArrayOf(493.88, 622.25, 739.99)
                    CosmeticRarity.EFSANEVI -> doubleArrayOf(523.25, 659.25, 783.99, 1046.5)
                    CosmeticRarity.MITIK -> doubleArrayOf(392.0, 493.88, 622.25, 783.99, 1174.66)
                }
                val shifted = if (isTitle) base.map { it * 1.12 }.toDoubleArray() else base
                renderChord(shifted, durationMs = 260, decay = 8.5, gain = 0.72, overtone2 = 0.34, arpeggioMs = 42)
            }
        }
    }

    /** Plays a distinct sound tailored to a Move Animation preview. */
    fun playMoveAnimPreview(animId: String) {
        vibrate(14L, 62)
        if (!soundEnabled || soundVolume <= 0.01f) return
        scope.launch {
            playPcm("move_anim_$animId", volumeScale = 0.85f) {
                val hash = (animId.hashCode() and 0x7FFFFFFF) % 7
                val baseFreq = 260.0 + hash * 52.0
                when {
                    animId.contains("bounce") || animId.contains("flash") ->
                        renderSequence(listOf(Note(baseFreq, 60, 0.75, glideTo = baseFreq * 1.45, decay = 24.0), Note(baseFreq * 1.25, 90, 0.70, decay = 20.0)))
                    animId.contains("ripple") || animId.contains("echo") || animId.contains("prism") ->
                        renderChord(doubleArrayOf(baseFreq, baseFreq * 1.25, baseFreq * 1.5), 240, 8.0, 0.68, 0.36, 48)
                    animId.contains("spark") || animId.contains("meteor") || animId.contains("starburst") || animId.contains("cosmic") ->
                        renderSequence(listOf(Note(baseFreq * 1.4, 55, 0.72, noiseMix = 0.32, glideTo = baseFreq * 2.1, decay = 20.0), Note(baseFreq * 2.0, 140, 0.76, overtone2 = 0.45, decay = 11.0)))
                    else ->
                        renderSequence(listOf(Note(baseFreq, 95, 0.72, glideTo = baseFreq * 1.22, noiseMix = 0.14, decay = 22.0)))
                }
            }
        }
    }

    /** Plays a distinct sound tailored to a Wall Effect preview. */
    fun playWallEffectPreview(effectId: String) {
        vibrate(22L, 95)
        if (!soundEnabled || soundVolume <= 0.01f) return
        scope.launch {
            playPcm("wall_fx_$effectId", volumeScale = 0.88f) {
                val hash = (effectId.hashCode() and 0x7FFFFFFF) % 6
                val low = 145.0 + hash * 22.0
                val accent = 420.0 + hash * 75.0
                renderSequence(
                    listOf(
                        Note(low, 65, 0.88, noiseMix = 0.36, decay = 26.0, glideTo = low * 0.72),
                        Note(accent, 115, 0.68, overtone2 = 0.38, decay = 16.0)
                    ),
                    gapMs = 12
                )
            }
        }
    }

    fun playTestPreview() {
        vibrate(16L, 70)
        if (!soundEnabled || soundVolume <= 0.01f) return
        val theme = SoundTheme.fromId(soundThemeId)
        scope.launch {
            playCachedCue(SoundCue.PAWN_MOVE, theme)
            delay(160L)
            playCachedCue(SoundCue.WALL_PLACE, theme)
            delay(200L)
            playCachedCue(SoundCue.UNLOCK, theme)
        }
    }

    private fun dispatchCue(cue: SoundCue) {
        if (!soundEnabled || soundVolume <= 0.01f) return
        val theme = SoundTheme.fromId(soundThemeId)
        scope.launch {
            playCachedCue(cue, theme)
        }
    }

    private fun playCachedCue(cue: SoundCue, theme: SoundTheme) {
        playPcm("${theme.id}_${cue.name}", volumeScale = 1f) {
            synthesizeCue(cue, theme)
        }
    }

    private fun playPcm(cacheKey: String, volumeScale: Float, generator: () -> ShortArray) {
        if (activeTracks.get() >= maxConcurrentTracks) return
        val basePcm = pcmCache.getOrPut(cacheKey, generator)
        if (basePcm.isEmpty()) return

        val volume = (soundVolume * volumeScale).coerceIn(0.02f, 1f)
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
                Log.w("SoundManager", "AudioTrack init failed for $cacheKey")
                return
            }

            val written = track.write(scaledPcm, 0, scaledPcm.size, AudioTrack.WRITE_BLOCKING)
            if (written <= 0) {
                Log.w("SoundManager", "AudioTrack write returned $written for $cacheKey")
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
            Log.w("SoundManager", "Ses çalınamadı ($cacheKey): ${e.message}")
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

    private fun synthesizeAura(profile: AuraSoundProfile, subtle: Boolean): ShortArray {
        val durFactor = if (subtle) 0.55 else 1.0
        return if (profile.chordMode && !subtle) {
            renderChord(
                freqs = profile.freqs,
                durationMs = (profile.durationsMs.lastOrNull() ?: 220).coerceAtLeast(180),
                decay = profile.decay,
                gain = 0.78,
                overtone2 = profile.overtone2,
                arpeggioMs = 46
            )
        } else {
            val notes = profile.freqs.mapIndexed { idx, freq ->
                val isLast = idx == profile.freqs.lastIndex
                Note(
                    freq = freq,
                    durationMs = ((profile.durationsMs.getOrElse(idx) { 80 }) * durFactor).toInt().coerceAtLeast(28),
                    gain = if (subtle) 0.58 else 0.80,
                    overtone2 = profile.overtone2,
                    noiseMix = if (subtle) profile.noiseMix * 0.4 else profile.noiseMix,
                    decay = if (subtle) profile.decay * 1.5 else profile.decay,
                    glideTo = if (isLast) profile.glideToLast else null
                )
            }
            renderSequence(notes)
        }
    }

    private fun synthesizeCue(cue: SoundCue, theme: SoundTheme): ShortArray {
        val pitchScale = when (theme) {
            SoundTheme.WOOD -> 1.0
            SoundTheme.CRYSTAL -> 1.55
            SoundTheme.SOFT -> 0.92
            SoundTheme.BRASS -> 1.18
            SoundTheme.NIGHT -> 0.74
            SoundTheme.HARP -> 1.32
        }
        val ot = when (theme) {
            SoundTheme.WOOD -> 0.22
            SoundTheme.CRYSTAL -> 0.48
            SoundTheme.SOFT -> 0.10
            SoundTheme.BRASS -> 0.56
            SoundTheme.NIGHT -> 0.16
            SoundTheme.HARP -> 0.36
        }
        val noise = when (theme) {
            SoundTheme.WOOD -> 0.24
            SoundTheme.CRYSTAL -> 0.04
            SoundTheme.SOFT -> 0.06
            SoundTheme.BRASS -> 0.14
            SoundTheme.NIGHT -> 0.18
            SoundTheme.HARP -> 0.02
        }

        return when (cue) {
            SoundCue.PAWN_MOVE -> renderSequence(
                listOf(Note(290.0 * pitchScale, 75, 0.84, overtone2 = ot, noiseMix = noise, decay = 34.0, glideTo = 175.0 * pitchScale))
            )

            SoundCue.JUMP_OVER -> renderSequence(
                listOf(
                    Note(280.0 * pitchScale, 56, 0.78, overtone2 = ot, noiseMix = noise * 0.7, decay = 32.0, glideTo = 420.0 * pitchScale),
                    Note(500.0 * pitchScale, 98, 0.84, overtone2 = ot, decay = 20.0)
                )
            )

            SoundCue.DIAGONAL_JUMP -> renderSequence(
                listOf(
                    Note(330.0 * pitchScale, 50, 0.76, overtone2 = ot, decay = 32.0),
                    Note(440.0 * pitchScale, 55, 0.78, overtone2 = ot, decay = 28.0),
                    Note(587.33 * pitchScale, 95, 0.84, overtone2 = ot, decay = 20.0)
                )
            )

            SoundCue.WALL_PREVIEW -> renderSequence(
                listOf(Note(390.0 * pitchScale, 36, 0.46, overtone2 = ot * 0.8, noiseMix = noise * 0.5, decay = 58.0))
            )

            SoundCue.WALL_PLACE -> renderSequence(
                listOf(
                    Note(195.0 * pitchScale, 58, 0.90, overtone2 = ot * 0.7, noiseMix = noise * 1.35, decay = 30.0, glideTo = 115.0 * pitchScale),
                    Note(148.0 * pitchScale, 98, 0.86, overtone2 = ot * 0.6, noiseMix = noise * 0.9, decay = 23.0, glideTo = 92.0 * pitchScale)
                )
            )

            SoundCue.WALL_ROTATE -> renderSequence(
                listOf(Note(520.0 * pitchScale, 42, 0.58, overtone2 = ot, noiseMix = noise * 0.7, decay = 52.0, glideTo = 660.0 * pitchScale))
            )

            SoundCue.WALL_CANCEL -> renderSequence(
                listOf(Note(360.0 * pitchScale, 52, 0.52, overtone2 = ot * 0.5, decay = 40.0, glideTo = 210.0 * pitchScale))
            )

            SoundCue.INVALID_MOVE -> renderSequence(
                listOf(
                    Note(180.0, 74, 0.78, overtone2 = 0.35, noiseMix = 0.14, decay = 24.0),
                    Note(132.0, 110, 0.82, overtone2 = 0.32, noiseMix = 0.12, decay = 20.0)
                ),
                gapMs = 24
            )

            SoundCue.MODE_PAWN -> renderSequence(
                listOf(Note(430.0 * pitchScale, 48, 0.56, overtone2 = ot, decay = 44.0, glideTo = 520.0 * pitchScale))
            )

            SoundCue.MODE_WALL -> renderSequence(
                listOf(Note(310.0 * pitchScale, 54, 0.62, overtone2 = ot, noiseMix = noise * 0.7, decay = 38.0, glideTo = 235.0 * pitchScale))
            )

            SoundCue.BUTTON_CLICK -> renderSequence(
                listOf(Note(540.0 * pitchScale, 28, 0.42, overtone2 = ot * 0.5, noiseMix = noise * 0.45, decay = 68.0))
            )

            SoundCue.TAB_PLAY -> renderSequence(listOf(Note(392.0 * pitchScale, 34, 0.45, overtone2 = ot, decay = 58.0)))
            SoundCue.TAB_SOCIAL -> renderSequence(listOf(Note(440.0 * pitchScale, 34, 0.45, overtone2 = ot, decay = 58.0)))
            SoundCue.TAB_LEADERBOARD -> renderSequence(listOf(Note(493.88 * pitchScale, 34, 0.45, overtone2 = ot, decay = 58.0)))
            SoundCue.TAB_PROFILE -> renderSequence(listOf(Note(523.25 * pitchScale, 34, 0.45, overtone2 = ot, decay = 58.0)))
            SoundCue.TAB_SETTINGS -> renderSequence(listOf(Note(587.33 * pitchScale, 34, 0.45, overtone2 = ot, decay = 58.0)))

            SoundCue.SHEET_OPEN -> renderSequence(
                listOf(Note(340.0 * pitchScale, 60, 0.52, overtone2 = ot * 0.7, decay = 36.0, glideTo = 510.0 * pitchScale))
            )

            SoundCue.SHEET_CLOSE -> renderSequence(
                listOf(Note(490.0 * pitchScale, 55, 0.48, overtone2 = ot * 0.7, decay = 38.0, glideTo = 310.0 * pitchScale))
            )

            SoundCue.TOGGLE_ON -> renderSequence(
                listOf(Note(480.0 * pitchScale, 36, 0.50, overtone2 = ot, decay = 48.0), Note(660.0 * pitchScale, 48, 0.56, overtone2 = ot, decay = 42.0))
            )

            SoundCue.TOGGLE_OFF -> renderSequence(
                listOf(Note(560.0 * pitchScale, 36, 0.48, overtone2 = ot, decay = 48.0), Note(370.0 * pitchScale, 50, 0.48, overtone2 = ot, decay = 42.0))
            )

            SoundCue.THEME_APPLY -> renderChord(
                freqs = doubleArrayOf(329.63 * pitchScale, 415.30 * pitchScale, 493.88 * pitchScale),
                durationMs = 240, decay = 9.0, gain = 0.68, overtone2 = ot, arpeggioMs = 38
            )

            SoundCue.BOARD_FLIP -> renderSequence(
                listOf(Note(300.0 * pitchScale, 68, 0.56, noiseMix = noise * 0.6, decay = 28.0, glideTo = 600.0 * pitchScale), Note(420.0 * pitchScale, 62, 0.52, decay = 32.0, glideTo = 260.0 * pitchScale))
            )

            SoundCue.PATH_TOGGLE -> renderSequence(
                listOf(Note(523.25 * pitchScale, 42, 0.50, overtone2 = ot, decay = 44.0), Note(783.99 * pitchScale, 70, 0.52, overtone2 = ot, decay = 30.0))
            )

            SoundCue.HINT -> renderSequence(
                listOf(
                    Note(659.25 * pitchScale, 65, 0.66, overtone2 = ot, decay = 24.0),
                    Note(880.0 * pitchScale, 115, 0.72, overtone2 = ot * 1.1, decay = 15.0)
                )
            )

            SoundCue.UNDO -> renderSequence(
                listOf(
                    Note(523.25 * pitchScale, 50, 0.60, overtone2 = ot, decay = 34.0),
                    Note(349.23 * pitchScale, 82, 0.64, overtone2 = ot, decay = 26.0)
                )
            )

            SoundCue.REPLAY_TICK -> renderSequence(
                listOf(Note(760.0 * pitchScale, 20, 0.34, overtone2 = ot * 0.4, decay = 80.0))
            )

            SoundCue.MATCH_START -> renderChord(
                freqs = doubleArrayOf(261.63 * pitchScale, 329.63 * pitchScale, 392.0 * pitchScale),
                durationMs = 320, decay = 8.6, gain = 0.74, overtone2 = ot, arpeggioMs = 54
            )

            SoundCue.TOURNAMENT_START -> renderChord(
                freqs = doubleArrayOf(293.66 * pitchScale, 369.99 * pitchScale, 440.0 * pitchScale, 587.33 * pitchScale),
                durationMs = 380, decay = 7.4, gain = 0.78, overtone2 = ot, arpeggioMs = 58
            )

            SoundCue.YOUR_TURN -> renderSequence(
                listOf(Note(587.33 * pitchScale, 55, 0.64, overtone2 = ot, decay = 28.0), Note(783.99 * pitchScale, 90, 0.68, overtone2 = ot, decay = 20.0))
            )

            SoundCue.OPPONENT_TURN -> renderSequence(
                listOf(Note(392.0 * pitchScale, 48, 0.42, overtone2 = ot * 0.5, decay = 40.0))
            )

            SoundCue.LOW_TIME_TICK -> renderSequence(
                listOf(Note(920.0, 34, 0.48, noiseMix = 0.10, decay = 65.0))
            )

            SoundCue.LOW_TIME_URGENT -> renderSequence(
                listOf(
                    Note(1080.0, 42, 0.68, overtone2 = 0.25, decay = 48.0),
                    Note(1320.0, 48, 0.58, overtone2 = 0.25, decay = 44.0)
                ),
                gapMs = 18
            )

            SoundCue.TIMEOUT -> renderSequence(
                listOf(
                    Note(440.0, 95, 0.76, overtone2 = 0.34, decay = 18.0),
                    Note(311.13, 180, 0.80, overtone2 = 0.30, decay = 10.0)
                ),
                gapMs = 20
            )

            SoundCue.RESIGN -> renderSequence(
                listOf(
                    Note(293.66, 120, 0.66, overtone2 = 0.20, decay = 12.0),
                    Note(220.0, 240, 0.70, overtone2 = 0.16, decay = 7.0)
                )
            )

            SoundCue.VICTORY -> renderSequence(
                listOf(
                    Note(392.0 * pitchScale.coerceAtMost(1.25), 105, 0.78, overtone2 = ot, decay = 12.0),
                    Note(493.88 * pitchScale.coerceAtMost(1.25), 105, 0.80, overtone2 = ot, decay = 12.0),
                    Note(587.33 * pitchScale.coerceAtMost(1.25), 110, 0.82, overtone2 = ot, decay = 11.0),
                    Note(783.99 * pitchScale.coerceAtMost(1.25), 320, 0.88, overtone2 = ot, decay = 5.5)
                )
            )

            SoundCue.DEFEAT -> renderSequence(
                listOf(
                    Note(329.63, 130, 0.72, overtone2 = 0.20, decay = 10.0),
                    Note(277.18, 145, 0.72, overtone2 = 0.18, decay = 9.0),
                    Note(220.0, 290, 0.76, overtone2 = 0.16, decay = 5.8)
                )
            )

            SoundCue.QUEST_CLAIM -> renderSequence(
                listOf(
                    Note(523.25 * pitchScale.coerceAtMost(1.3), 65, 0.72, overtone2 = ot, decay = 20.0),
                    Note(659.25 * pitchScale.coerceAtMost(1.3), 65, 0.76, overtone2 = ot, decay = 18.0),
                    Note(1046.5 * pitchScale.coerceAtMost(1.3), 180, 0.82, overtone2 = ot, decay = 10.0)
                )
            )

            SoundCue.LEVEL_UP -> renderChord(
                freqs = doubleArrayOf(392.0, 493.88, 587.33, 783.99, 987.77),
                durationMs = 460, decay = 6.2, gain = 0.82, overtone2 = ot, arpeggioMs = 60
            )

            SoundCue.UNLOCK -> renderChord(
                freqs = doubleArrayOf(523.25, 659.25, 783.99, 1046.5),
                durationMs = 420, decay = 7.2, gain = 0.76, overtone2 = ot, arpeggioMs = 65
            )

            SoundCue.TOURNAMENT_WIN -> renderChord(
                freqs = doubleArrayOf(261.63, 329.63, 392.0, 523.25, 659.25, 783.99),
                durationMs = 580, decay = 5.0, gain = 0.86, overtone2 = 0.36, arpeggioMs = 62
            )

            SoundCue.PUZZLE_STEP -> renderSequence(
                listOf(Note(659.25 * pitchScale.coerceAtMost(1.3), 75, 0.70, overtone2 = ot, decay = 22.0))
            )

            SoundCue.PUZZLE_WRONG -> renderSequence(
                listOf(
                    Note(220.0, 70, 0.72, overtone2 = 0.30, decay = 24.0),
                    Note(174.61, 100, 0.74, overtone2 = 0.30, decay = 20.0)
                ),
                gapMs = 20
            )

            SoundCue.PUZZLE_SOLVED -> renderSequence(
                listOf(
                    Note(523.25, 75, 0.72, overtone2 = ot, decay = 18.0),
                    Note(659.25, 75, 0.75, overtone2 = ot, decay = 16.0),
                    Note(783.99, 80, 0.78, overtone2 = ot, decay = 15.0),
                    Note(1046.5, 240, 0.84, overtone2 = ot, decay = 7.5)
                )
            )

            SoundCue.EMOTE -> renderSequence(
                listOf(Note(540.0 * pitchScale.coerceAtMost(1.3), 75, 0.66, overtone2 = ot * 0.7, decay = 28.0, glideTo = 880.0 * pitchScale.coerceAtMost(1.3)))
            )

            SoundCue.COPY_CODE -> renderSequence(
                listOf(Note(880.0, 32, 0.48, overtone2 = ot, decay = 58.0), Note(1174.66, 44, 0.52, overtone2 = ot, decay = 48.0))
            )

            SoundCue.MATCH_FOUND -> renderChord(
                freqs = doubleArrayOf(440.0, 554.37, 659.25, 880.0),
                durationMs = 360, decay = 7.2, gain = 0.78, overtone2 = ot, arpeggioMs = 45
            )

            SoundCue.SOCIAL_PING -> renderSequence(
                listOf(Note(783.99, 55, 0.60, overtone2 = ot, decay = 28.0), Note(1046.5, 85, 0.62, overtone2 = ot, decay = 20.0))
            )

            SoundCue.CONNECTION_OK -> renderSequence(
                listOf(Note(587.33, 55, 0.60, overtone2 = 0.28, decay = 28.0), Note(880.0, 105, 0.66, overtone2 = 0.30, decay = 18.0))
            )

            SoundCue.CONNECTION_ERROR -> renderSequence(
                listOf(
                    Note(233.08, 80, 0.68, overtone2 = 0.36, decay = 22.0),
                    Note(185.0, 120, 0.72, overtone2 = 0.32, decay = 18.0)
                ),
                gapMs = 26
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
