package com.example.audio

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.compose.runtime.compositionLocalOf
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sqrt

data class MicParticipant(
    val id: String,
    val name: String,
    val isSelf: Boolean,
    val isMicOn: Boolean,
    val avatarIndex: Int = 0
)

data class MicState(
    val isMicOn: Boolean = false,
    val hasPermission: Boolean = false,
    val inputLevel: Float = 0f,
    val statusMessage: String? = null,
    val mutedPlayerIds: Set<String> = emptySet(),
    val muteAllOthers: Boolean = false
) {
    fun isPlayerMuted(playerId: String): Boolean = muteAllOthers || playerId in mutedPlayerIds
}

val LocalMicState = compositionLocalOf { MicState() }
val LocalOnRequestMicToggle = compositionLocalOf<(() -> Unit)?> { null }
val LocalMicController = compositionLocalOf<MicController?> { null }

/**
 * Manages microphone on/off state, real-time audio input level via Android AudioRecord
 * when RECORD_AUDIO permission is granted, and local per-player / mute-all-others preferences.
 * Note: cross-network live voice audio streaming requires a dedicated WebRTC/TURN relay server.
 */
class MicController(private val appContext: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var captureJob: Job? = null
    @Volatile
    private var webRtcOwnsMic: Boolean = false

    private val _state = MutableStateFlow(
        MicState(hasPermission = checkPermission(appContext))
    )
    val state: StateFlow<MicState> = _state.asStateFlow()

    /**
     * When WebRTC voice is active in an online room, pause standalone AudioRecord
     * capture so JavaAudioDeviceModule can exclusively use the hardware microphone.
     */
    fun setWebRtcOwnsMicrophone(owned: Boolean) {
        if (webRtcOwnsMic == owned) return
        webRtcOwnsMic = owned
        if (owned) {
            captureJob?.cancel()
            captureJob = null
            if (_state.value.isMicOn) {
                _state.value = _state.value.copy(
                    inputLevel = 0.25f,
                    statusMessage = "Voice WebRTC Aktif"
                )
            }
        } else if (_state.value.isMicOn) {
            startLocalLevelCapture()
        }
    }

    fun refreshPermission() {
        _state.value = _state.value.copy(hasPermission = checkPermission(appContext))
    }

    fun toggleMutePlayer(playerId: String) {
        val current = _state.value
        val nextSet = if (playerId in current.mutedPlayerIds) {
            current.mutedPlayerIds - playerId
        } else {
            current.mutedPlayerIds + playerId
        }
        _state.value = current.copy(
            mutedPlayerIds = nextSet,
            muteAllOthers = if (playerId !in nextSet) false else current.muteAllOthers
        )
    }

    fun toggleMuteAllOthers() {
        val current = _state.value
        val nextAll = !current.muteAllOthers
        _state.value = current.copy(muteAllOthers = nextAll)
    }

    fun onPermissionResult(granted: Boolean) {
        _state.value = _state.value.copy(
            hasPermission = granted,
            statusMessage = if (granted) null else "Izin mikrofon ditolak."
        )
        if (granted) {
            enableMic()
        } else {
            disableMic()
        }
    }

    @SuppressLint("MissingPermission")
    fun enableMic() {
        if (!checkPermission(appContext)) {
            _state.value = _state.value.copy(
                hasPermission = false,
                isMicOn = false,
                inputLevel = 0f
            )
            return
        }
        if (_state.value.isMicOn && captureJob?.isActive == true) return

        _state.value = _state.value.copy(
            isMicOn = true,
            hasPermission = true,
            inputLevel = if (webRtcOwnsMic) 0.25f else _state.value.inputLevel,
            statusMessage = if (webRtcOwnsMic) "Voice WebRTC Aktif" else "Mikrofon Aktif"
        )

        if (webRtcOwnsMic) {
            captureJob?.cancel()
            captureJob = null
            return
        }

        startLocalLevelCapture()
    }

    @SuppressLint("MissingPermission")
    private fun startLocalLevelCapture() {
        captureJob?.cancel()
        captureJob = scope.launch {
            val sampleRate = 16000
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) return@launch

            var recorder: AudioRecord? = null
            try {
                recorder = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf * 2
                )
                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    _state.value = _state.value.copy(
                        isMicOn = true,
                        inputLevel = 0.08f
                    )
                    return@launch
                }
                recorder.startRecording()
                val buffer = ShortArray(minBuf)
                while (isActive && _state.value.isMicOn) {
                    val read = recorder.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        var sum = 0.0
                        for (i in 0 until read) {
                            val s = buffer[i].toDouble()
                            sum += s * s
                        }
                        val rms = sqrt(sum / read)
                        val normalized = (rms / 7000.0).toFloat().coerceIn(0f, 1f)
                        _state.value = _state.value.copy(inputLevel = normalized)
                    }
                }
            } catch (_: Throwable) {
                // Keep Mic state graceful on devices/emulators without physical mic hardware
            } finally {
                try {
                    recorder?.stop()
                } catch (_: Throwable) {
                }
                try {
                    recorder?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun disableMic() {
        captureJob?.cancel()
        captureJob = null
        _state.value = _state.value.copy(
            isMicOn = false,
            inputLevel = 0f,
            statusMessage = null
        )
    }

    fun onBackground() {
        if (_state.value.isMicOn) {
            disableMic()
        }
    }

    fun release() {
        disableMic()
        scope.cancel()
    }

    companion object {
        fun checkPermission(context: Context): Boolean {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        }
    }
}
