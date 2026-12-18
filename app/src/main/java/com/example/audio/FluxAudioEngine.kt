package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.UserSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

enum class SoundEffect {
    UI_CLICK,
    MENU_TRANSITION,
    GAME_START,
    GAME_END,
    VICTORY,
    // Chess (calm, non-distracting)
    CHESS_MOVE,
    CHESS_CAPTURE,
    CHESS_CHECK,
    CHESS_PROMOTE,
    // Word Guess & Draw Guess
    TURN_START,
    TIMER_WARN,
    CORRECT_ANSWER,
    TIME_UP,
    DRAW_START,
    DRAW_END,
    ROUND_RESULT,
    // UNO / Flip / No Mercy
    CARD_DRAW,
    CARD_PLAY,
    CARD_ACTION,
    CARD_REVERSE,
    CARD_WILD,
    CARD_PENALTY,
    ONE_CARD_WARN,
    UNO_CALL,
    FLIP_TO_DARK,
    FLIP_TO_LIGHT,
    PLAYER_ELIMINATED
}

/**
 * Original procedural PCM audio engine for Flux Party.
 * Generates all music notes and sound effects mathematically at runtime (zero external/copyrighted audio assets).
 * Respects mute state, separate music/SFX volumes, lifecycle pause/resume, and handles audio errors safely.
 */
class FluxAudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var musicJob: Job? = null
    private var currentSettings = UserSettings()
    private var isForeground = true
    private var isDarkFlipMood = false

    fun updateSettings(settings: UserSettings) {
        val wasMutedOrZero = currentSettings.isMuted || currentSettings.musicVolume <= 0.01f
        currentSettings = settings
        val shouldPlayMusic = !settings.isMuted && settings.musicVolume > 0.01f && isForeground
        if (!shouldPlayMusic) {
            stopBackgroundMusic()
        } else if (wasMutedOrZero || musicJob == null || musicJob?.isActive != true) {
            startBackgroundMusic()
        }
    }

    fun setDarkFlipMood(dark: Boolean) {
        isDarkFlipMood = dark
    }

    fun onForeground() {
        isForeground = true
        if (!currentSettings.isMuted && currentSettings.musicVolume > 0.01f) {
            startBackgroundMusic()
        }
    }

    fun onBackground() {
        isForeground = false
        stopBackgroundMusic()
    }

    private fun startBackgroundMusic() {
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            // Soft ambient Liquid Glass arpeggio loop (non-intrusive, calm volume)
            val lightScale = doubleArrayOf(261.63, 329.63, 392.00, 493.88, 392.00, 329.63, 293.66, 349.23)
            val darkScale = doubleArrayOf(220.00, 261.63, 311.13, 392.00, 311.13, 261.63, 246.94, 293.66)
            var step = 0
            while (isActive) {
                val vol = currentSettings.musicVolume
                if (!currentSettings.isMuted && isForeground && vol > 0.01f) {
                    val notes = if (isDarkFlipMood) darkScale else lightScale
                    val freq = notes[step % notes.size]
                    playToneSafe(
                        freqStart = freq,
                        freqEnd = freq,
                        durationMs = 260,
                        amplitude = (vol * 0.14f).coerceIn(0f, 0.25f),
                        waveType = WaveType.SINE
                    )
                    step++
                }
                delay(460L)
            }
        }
    }

    private fun stopBackgroundMusic() {
        musicJob?.cancel()
        musicJob = null
    }

    fun play(effect: SoundEffect) {
        if (currentSettings.isMuted || !isForeground) return
        val vol = currentSettings.sfxVolume.coerceIn(0f, 1f)
        if (vol <= 0.01f) return

        scope.launch {
            val amp = (vol * 0.38f).coerceIn(0f, 0.45f)
            when (effect) {
                SoundEffect.UI_CLICK -> playToneSafe(580.0, 640.0, 45, amp * 0.65f, WaveType.SINE)
                SoundEffect.MENU_TRANSITION -> playSequence(listOf(420.0 to 60, 560.0 to 80), amp * 0.65f)
                SoundEffect.GAME_START -> playSequence(listOf(392.0 to 90, 523.25 to 90, 659.25 to 140), amp)
                SoundEffect.GAME_END -> playSequence(listOf(523.25 to 110, 440.0 to 110, 392.0 to 180), amp * 0.85f)
                SoundEffect.VICTORY -> playSequence(listOf(523.25 to 90, 659.25 to 90, 783.99 to 100, 1046.5 to 220), amp)

                SoundEffect.CHESS_MOVE -> playToneSafe(220.0, 170.0, 55, amp * 0.55f, WaveType.TRIANGLE)
                SoundEffect.CHESS_CAPTURE -> playToneSafe(290.0, 130.0, 85, amp * 0.70f, WaveType.TRIANGLE)
                SoundEffect.CHESS_CHECK -> playSequence(listOf(493.88 to 80, 659.25 to 120), amp * 0.70f)
                SoundEffect.CHESS_PROMOTE -> playSequence(listOf(440.0 to 70, 587.33 to 70, 880.0 to 130), amp * 0.75f)

                SoundEffect.TURN_START -> playSequence(listOf(440.0 to 70, 554.37 to 110), amp * 0.80f)
                SoundEffect.TIMER_WARN -> playToneSafe(740.0, 740.0, 55, amp * 0.55f, WaveType.SINE)
                SoundEffect.CORRECT_ANSWER -> playSequence(listOf(587.33 to 80, 783.99 to 140), amp)
                SoundEffect.TIME_UP -> playSequence(listOf(349.23 to 110, 261.63 to 180), amp * 0.8f)

                SoundEffect.DRAW_START -> playSequence(listOf(493.88 to 75, 659.25 to 120), amp * 0.85f)
                SoundEffect.DRAW_END -> playSequence(listOf(659.25 to 80, 493.88 to 120), amp * 0.8f)
                SoundEffect.ROUND_RESULT -> playSequence(listOf(523.25 to 90, 659.25 to 140), amp * 0.85f)

                SoundEffect.CARD_DRAW -> playToneSafe(320.0, 420.0, 55, amp * 0.65f, WaveType.TRIANGLE)
                SoundEffect.CARD_PLAY -> playToneSafe(460.0, 580.0, 65, amp * 0.75f, WaveType.SINE)
                SoundEffect.CARD_ACTION -> playSequence(listOf(523.25 to 65, 698.46 to 105), amp * 0.85f)
                SoundEffect.CARD_REVERSE -> playSequence(listOf(659.25 to 60, 523.25 to 60, 659.25 to 80), amp * 0.80f)
                SoundEffect.CARD_WILD -> playSequence(listOf(440.0 to 65, 554.37 to 65, 659.25 to 65, 880.0 to 120), amp * 0.85f)
                SoundEffect.CARD_PENALTY -> playSequence(listOf(330.0 to 90, 247.0 to 130), amp * 0.85f)
                SoundEffect.ONE_CARD_WARN -> playSequence(listOf(784.0 to 70, 784.0 to 90), amp * 0.8f)
                SoundEffect.UNO_CALL -> playSequence(listOf(659.25 to 80, 987.77 to 160), amp)
                SoundEffect.FLIP_TO_DARK -> playToneSafe(640.0, 240.0, 190, amp * 0.80f, WaveType.SINE)
                SoundEffect.FLIP_TO_LIGHT -> playToneSafe(260.0, 720.0, 190, amp * 0.80f, WaveType.SINE)
                SoundEffect.PLAYER_ELIMINATED -> playSequence(listOf(293.66 to 110, 220.0 to 170), amp * 0.75f)
            }
        }
    }

    private suspend fun playSequence(notes: List<Pair<Double, Int>>, amplitude: Float) {
        for ((freq, dur) in notes) {
            playToneSafe(freq, freq, dur, amplitude, WaveType.SINE)
            delay(18L)
        }
    }

    private enum class WaveType { SINE, TRIANGLE }

    private fun playToneSafe(
        freqStart: Double,
        freqEnd: Double,
        durationMs: Int,
        amplitude: Float,
        waveType: WaveType
    ) {
        var track: AudioTrack? = null
        try {
            val sampleRate = 22050
            val numSamples = (sampleRate * (durationMs / 1000.0)).toInt().coerceAtLeast(1)
            val buffer = ShortArray(numSamples)
            var phase = 0.0
            for (i in 0 until numSamples) {
                val progress = i.toDouble() / numSamples
                val freq = freqStart + (freqEnd - freqStart) * progress
                phase += 2.0 * PI * freq / sampleRate
                // Smooth attack & decay envelope to prevent clicks/pops
                val attack = (i / (sampleRate * 0.012)).coerceAtMost(1.0)
                val release = ((numSamples - i) / (sampleRate * 0.035)).coerceAtMost(1.0)
                val env = attack * release
                val raw = when (waveType) {
                    WaveType.SINE -> sin(phase)
                    WaveType.TRIANGLE -> (2.0 / PI) * kotlin.math.asin(sin(phase))
                }
                buffer[i] = (raw * env * amplitude * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }

            val minBufBytes = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(buffer.size * 2)

            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBufBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(buffer, 0, buffer.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 15L)
        } catch (_: Throwable) {
            // Audio errors must never crash gameplay
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }

    fun release() {
        stopBackgroundMusic()
    }
}
