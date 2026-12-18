package com.example.audio

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.DataChannel
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.MediaStreamTrack
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.RtpTransceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.audio.JavaAudioDeviceModule
import java.util.concurrent.ConcurrentHashMap

enum class VoiceConnectionStatus {
    IDLE,
    CONNECTING,
    CONNECTED,
    ERROR
}

data class VoiceChannelState(
    val status: VoiceConnectionStatus = VoiceConnectionStatus.IDLE,
    val activeRoomCode: String? = null,
    val connectedPeerCount: Int = 0,
    val totalPeerCount: Int = 0,
    val hasTurnConfigured: Boolean = false,
    val statusMessage: String? = null
)

/**
 * Layanan Voice Chat WebRTC audio-only multi-pemain (mesh 2–8 pemain)
 * menggunakan Stream WebRTC Android (`org.webrtc.*`) dengan signaling Cloud Firestore
 * (`rooms/{roomCode}/voiceSignals`), STUN gratis (`stun.l.google.com:19302` & `stun.relay.metered.ca:80`),
 * serta relay TURN/TURNS Metered Global Relay (`global.relay.metered.ca` port 80/443) lewat Secrets.
 */
class WebRtcVoiceService(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val db: FirebaseFirestore =
        FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))

    private var factory: PeerConnectionFactory? = null
    private var audioDeviceModule: JavaAudioDeviceModule? = null
    private var localAudioSource: AudioSource? = null
    private var localAudioTrack: AudioTrack? = null

    private val peerConnections = ConcurrentHashMap<String, PeerConnection>()
    private val remoteAudioTracks = ConcurrentHashMap<String, AudioTrack>()
    private val pendingIceCandidates = ConcurrentHashMap<String, MutableList<IceCandidate>>()
    private val connectedPeers = ConcurrentHashMap.newKeySet<String>()
    private val knownOfferSent = ConcurrentHashMap.newKeySet<String>()

    private var signalListener: ListenerRegistration? = null
    private var currentRoomCode: String? = null
    private var myUid: String? = null
    private var localMicEnabled: Boolean = false
    private var mutedPlayerIds: Set<String> = emptySet()
    private var muteAllOthers: Boolean = false
    private var previousAudioMode: Int = AudioManager.MODE_NORMAL
    private var previousSpeakerOn: Boolean = false
    private var audioFocusConfigured: Boolean = false

    private val turnUser: String = BuildConfig.OPENRELAY_TURN_USERNAME.trim()
    private val turnPass: String = BuildConfig.OPENRELAY_TURN_CREDENTIAL.trim()
    val hasTurnConfigured: Boolean = turnUser.isNotEmpty() && turnPass.isNotEmpty()

    private val _state = MutableStateFlow(
        VoiceChannelState(hasTurnConfigured = hasTurnConfigured)
    )
    val state: StateFlow<VoiceChannelState> = _state.asStateFlow()

    private fun ensureInitialized(): Boolean {
        if (factory != null) return true
        return try {
            val initOptions = PeerConnectionFactory.InitializationOptions
                .builder(appContext)
                .setEnableInternalTracer(false)
                .createInitializationOptions()
            PeerConnectionFactory.initialize(initOptions)

            val adm = JavaAudioDeviceModule.builder(appContext)
                .setUseHardwareAcousticEchoCanceler(true)
                .setUseHardwareNoiseSuppressor(true)
                .createAudioDeviceModule()
            audioDeviceModule = adm

            factory = PeerConnectionFactory.builder()
                .setAudioDeviceModule(adm)
                .createPeerConnectionFactory()

            val audioConstraints = MediaConstraints().apply {
                mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googHighpassFilter", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
            }
            val src = factory!!.createAudioSource(audioConstraints)
            localAudioSource = src
            val track = factory!!.createAudioTrack("flux_local_audio", src)
            track.setEnabled(localMicEnabled)
            localAudioTrack = track
            true
        } catch (t: Throwable) {
            Log.e(TAG, "Gagal inisialisasi WebRTC PeerConnectionFactory", t)
            _state.value = _state.value.copy(
                status = VoiceConnectionStatus.ERROR,
                statusMessage = "Perangkat gagal menyiapkan WebRTC: ${t.localizedMessage ?: "error"}"
            )
            false
        }
    }

    private fun buildIceServers(): List<PeerConnection.IceServer> = buildList {
        add(PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer())
        add(PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer())
        add(PeerConnection.IceServer.builder("stun:stun.relay.metered.ca:80").createIceServer())
        if (hasTurnConfigured) {
            listOf(
                "turn:global.relay.metered.ca:80",
                "turn:global.relay.metered.ca:80?transport=tcp",
                "turn:global.relay.metered.ca:443",
                "turns:global.relay.metered.ca:443?transport=tcp"
            ).forEach { turnUrl ->
                add(
                    PeerConnection.IceServer.builder(turnUrl)
                        .setUsername(turnUser)
                        .setPassword(turnPass)
                        .createIceServer()
                )
            }
        }
    }

    @Synchronized
    fun joinVoiceChannel(
        roomCode: String,
        selfUid: String,
        allPlayerUids: List<String>,
        micEnabled: Boolean
    ) {
        val normalizedRoom = roomCode.trim().uppercase()
        localMicEnabled = micEnabled

        if (currentRoomCode == normalizedRoom && myUid == selfUid && signalListener != null) {
            localAudioTrack?.setEnabled(micEnabled)
            syncPeers(allPlayerUids)
            return
        }

        leaveVoiceChannel()
        currentRoomCode = normalizedRoom
        myUid = selfUid

        if (!ensureInitialized()) return

        configureCommunicationAudio()
        localAudioTrack?.setEnabled(micEnabled)

        val remoteUids = allPlayerUids.filter { it.isNotBlank() && it != selfUid }.distinct()
        _state.value = VoiceChannelState(
            status = if (remoteUids.isEmpty()) VoiceConnectionStatus.CONNECTED else VoiceConnectionStatus.CONNECTING,
            activeRoomCode = normalizedRoom,
            connectedPeerCount = 0,
            totalPeerCount = remoteUids.size,
            hasTurnConfigured = hasTurnConfigured,
            statusMessage = buildStatusMessage(remoteUids.size, 0)
        )

        listenForSignals(normalizedRoom, selfUid)
        syncPeers(allPlayerUids)
    }

    @Synchronized
    fun syncPeers(allPlayerUids: List<String>) {
        val room = currentRoomCode ?: return
        val selfUid = myUid ?: return
        if (factory == null) return

        val remoteSet = allPlayerUids.filter { it.isNotBlank() && it != selfUid }.toSet()

        // Close disconnected peers
        val removed = peerConnections.keys.filter { it !in remoteSet }
        removed.forEach { remoteUid ->
            closePeer(remoteUid)
        }

        // Open new peer connections
        remoteSet.forEach { remoteUid ->
            if (!peerConnections.containsKey(remoteUid)) {
                val pc = createPeerConnection(room, selfUid, remoteUid) ?: return@forEach
                // Deterministic offerer avoids glare/collision when both join at once
                if (selfUid < remoteUid && knownOfferSent.add(remoteUid)) {
                    createAndSendOffer(room, selfUid, remoteUid, pc)
                }
            }
        }
        publishPeerCounts()
    }

    fun setLocalMicEnabled(enabled: Boolean) {
        localMicEnabled = enabled
        localAudioTrack?.setEnabled(enabled)
    }

    fun applyRemoteMutePreferences(mutedIds: Set<String>, muteAll: Boolean) {
        mutedPlayerIds = mutedIds
        muteAllOthers = muteAll
        remoteAudioTracks.forEach { (remoteUid, track) ->
            val shouldMute = muteAll || remoteUid in mutedIds
            try {
                track.setEnabled(!shouldMute)
            } catch (_: Throwable) {
            }
        }
    }

    private fun createPeerConnection(
        roomCode: String,
        selfUid: String,
        remoteUid: String
    ): PeerConnection? {
        val pf = factory ?: return null
        val rtcConfig = PeerConnection.RTCConfiguration(buildIceServers()).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            iceTransportsType = PeerConnection.IceTransportsType.ALL
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
        }

        val pc = pf.createPeerConnection(rtcConfig, object : PeerConnection.Observer {
            override fun onIceCandidate(candidate: IceCandidate?) {
                candidate ?: return
                sendSignal(
                    roomCode = roomCode,
                    fromUid = selfUid,
                    toUid = remoteUid,
                    type = "candidate",
                    payload = candidate.sdp,
                    sdpMid = candidate.sdpMid ?: "",
                    sdpMLineIndex = candidate.sdpMLineIndex
                )
            }

            override fun onConnectionChange(newState: PeerConnection.PeerConnectionState?) {
                when (newState) {
                    PeerConnection.PeerConnectionState.CONNECTED -> {
                        connectedPeers.add(remoteUid)
                        publishPeerCounts()
                    }
                    PeerConnection.PeerConnectionState.DISCONNECTED,
                    PeerConnection.PeerConnectionState.FAILED,
                    PeerConnection.PeerConnectionState.CLOSED -> {
                        connectedPeers.remove(remoteUid)
                        publishPeerCounts()
                    }
                    else -> Unit
                }
            }

            override fun onTrack(transceiver: RtpTransceiver?) {
                val track = transceiver?.receiver?.track()
                if (track is AudioTrack) {
                    remoteAudioTracks[remoteUid] = track
                    val muted = muteAllOthers || remoteUid in mutedPlayerIds
                    track.setEnabled(!muted)
                }
            }

            override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {
                val track = receiver?.track()
                if (track is AudioTrack) {
                    remoteAudioTracks[remoteUid] = track
                    val muted = muteAllOthers || remoteUid in mutedPlayerIds
                    track.setEnabled(!muted)
                }
            }

            override fun onSignalingChange(s: PeerConnection.SignalingState?) {}
            override fun onIceConnectionChange(s: PeerConnection.IceConnectionState?) {}
            override fun onIceConnectionReceivingChange(b: Boolean) {}
            override fun onIceGatheringChange(s: PeerConnection.IceGatheringState?) {}
            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}
            override fun onAddStream(stream: MediaStream?) {
                stream?.audioTracks?.firstOrNull()?.let { track ->
                    remoteAudioTracks[remoteUid] = track
                    val muted = muteAllOthers || remoteUid in mutedPlayerIds
                    track.setEnabled(!muted)
                }
            }
            override fun onRemoveStream(stream: MediaStream?) {}
            override fun onDataChannel(dc: DataChannel?) {}
            override fun onRenegotiationNeeded() {}
        }) ?: return null

        localAudioTrack?.let { track ->
            try {
                pc.addTrack(track, listOf("flux_audio_$selfUid"))
            } catch (t: Throwable) {
                Log.w(TAG, "Gagal menambah audio track lokal ke peer $remoteUid", t)
            }
        }
        peerConnections[remoteUid] = pc
        return pc
    }

    private fun createAndSendOffer(
        roomCode: String,
        selfUid: String,
        remoteUid: String,
        pc: PeerConnection
    ) {
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "false"))
        }
        pc.createOffer(object : SimpleSdpObserver() {
            override fun onCreateSuccess(desc: SessionDescription?) {
                desc ?: return
                pc.setLocalDescription(object : SimpleSdpObserver() {
                    override fun onSetSuccess() {
                        sendSignal(
                            roomCode = roomCode,
                            fromUid = selfUid,
                            toUid = remoteUid,
                            type = "offer",
                            payload = desc.description,
                            sdpMid = "",
                            sdpMLineIndex = -1
                        )
                    }
                    override fun onSetFailure(error: String?) {
                        Log.w(TAG, "setLocalDescription offer gagal: $error")
                    }
                }, desc)
            }

            override fun onCreateFailure(error: String?) {
                Log.w(TAG, "createOffer gagal: $error")
            }
        }, constraints)
    }

    private fun listenForSignals(roomCode: String, selfUid: String) {
        signalListener?.remove()
        signalListener = db.collection("rooms")
            .document(roomCode)
            .collection("voiceSignals")
            .whereEqualTo("toUid", selfUid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    Log.w(TAG, "Listener voiceSignals error: ${error.message}")
                    return@addSnapshotListener
                }
                snap?.documentChanges?.forEach { change ->
                    if (change.type != DocumentChange.Type.ADDED) return@forEach
                    val doc = change.document
                    val fromUid = doc.getString("fromUid") ?: return@forEach
                    val type = doc.getString("type") ?: return@forEach
                    val payload = doc.getString("payload") ?: return@forEach
                    val sdpMid = doc.getString("sdpMid").orEmpty()
                    val sdpMLineIndex = (doc.getLong("sdpMLineIndex") ?: -1L).toInt()

                    handleIncomingSignal(roomCode, selfUid, fromUid, type, payload, sdpMid, sdpMLineIndex)
                    // Consume processed signal document to keep subcollection small
                    doc.reference.delete()
                }
            }
    }

    private fun handleIncomingSignal(
        roomCode: String,
        selfUid: String,
        fromUid: String,
        type: String,
        payload: String,
        sdpMid: String,
        sdpMLineIndex: Int
    ) {
        val pc = peerConnections[fromUid] ?: createPeerConnection(roomCode, selfUid, fromUid) ?: return
        when (type) {
            "offer" -> {
                val offerSdp = SessionDescription(SessionDescription.Type.OFFER, payload)
                pc.setRemoteDescription(object : SimpleSdpObserver() {
                    override fun onSetSuccess() {
                        flushPendingIce(fromUid, pc)
                        val ansConstraints = MediaConstraints().apply {
                            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
                            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "false"))
                        }
                        pc.createAnswer(object : SimpleSdpObserver() {
                            override fun onCreateSuccess(desc: SessionDescription?) {
                                desc ?: return
                                pc.setLocalDescription(object : SimpleSdpObserver() {
                                    override fun onSetSuccess() {
                                        sendSignal(
                                            roomCode = roomCode,
                                            fromUid = selfUid,
                                            toUid = fromUid,
                                            type = "answer",
                                            payload = desc.description,
                                            sdpMid = "",
                                            sdpMLineIndex = -1
                                        )
                                    }
                                }, desc)
                            }
                        }, ansConstraints)
                    }
                }, offerSdp)
            }

            "answer" -> {
                val answerSdp = SessionDescription(SessionDescription.Type.ANSWER, payload)
                pc.setRemoteDescription(object : SimpleSdpObserver() {
                    override fun onSetSuccess() {
                        flushPendingIce(fromUid, pc)
                    }
                }, answerSdp)
            }

            "candidate" -> {
                val candidate = IceCandidate(sdpMid, sdpMLineIndex, payload)
                if (pc.remoteDescription != null) {
                    pc.addIceCandidate(candidate)
                } else {
                    pendingIceCandidates.getOrPut(fromUid) { mutableListOf() }.add(candidate)
                }
            }
        }
    }

    private fun flushPendingIce(remoteUid: String, pc: PeerConnection) {
        val buffered = pendingIceCandidates.remove(remoteUid) ?: return
        buffered.forEach { pc.addIceCandidate(it) }
    }

    private fun sendSignal(
        roomCode: String,
        fromUid: String,
        toUid: String,
        type: String,
        payload: String,
        sdpMid: String,
        sdpMLineIndex: Int
    ) {
        val data = hashMapOf(
            "fromUid" to fromUid,
            "toUid" to toUid,
            "type" to type,
            "payload" to payload,
            "sdpMid" to sdpMid,
            "sdpMLineIndex" to sdpMLineIndex,
            "createdAt" to FieldValue.serverTimestamp()
        )
        db.collection("rooms")
            .document(roomCode)
            .collection("voiceSignals")
            .add(data)
            .addOnFailureListener { e ->
                Log.w(TAG, "Gagal kirim sinyal $type ke $toUid: ${e.message}")
            }
    }

    private fun closePeer(remoteUid: String) {
        connectedPeers.remove(remoteUid)
        knownOfferSent.remove(remoteUid)
        pendingIceCandidates.remove(remoteUid)
        remoteAudioTracks.remove(remoteUid)
        try {
            peerConnections.remove(remoteUid)?.close()
        } catch (_: Throwable) {
        }
    }

    private fun publishPeerCounts() {
        val total = peerConnections.size
        val connected = connectedPeers.size
        val status = when {
            currentRoomCode == null -> VoiceConnectionStatus.IDLE
            total == 0 -> VoiceConnectionStatus.CONNECTED
            connected > 0 -> VoiceConnectionStatus.CONNECTED
            else -> VoiceConnectionStatus.CONNECTING
        }
        _state.value = VoiceChannelState(
            status = status,
            activeRoomCode = currentRoomCode,
            connectedPeerCount = connected,
            totalPeerCount = total,
            hasTurnConfigured = hasTurnConfigured,
            statusMessage = buildStatusMessage(total, connected)
        )
    }

    private fun buildStatusMessage(total: Int, connected: Int): String = when {
        total == 0 -> "Suara WebRTC siap — menunggu teman bergabung."
        connected == total && hasTurnConfigured -> "Voice LIVE ($connected/$total terhubung • STUN + TURN)"
        connected == total -> "Voice LIVE ($connected/$total terhubung • STUN)"
        connected > 0 -> "Menghubungkan suara ($connected/$total terhubung)..."
        hasTurnConfigured -> "Menghubungkan suara WebRTC (STUN + TURN)..."
        else -> "Menghubungkan suara WebRTC (STUN gratis)..."
    }

    private fun configureCommunicationAudio() {
        if (audioFocusConfigured) return
        try {
            previousAudioMode = audioManager.mode
            @Suppress("DEPRECATION")
            previousSpeakerOn = audioManager.isSpeakerphoneOn
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val speaker = audioManager.availableCommunicationDevices
                    .firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                if (speaker != null) {
                    audioManager.setCommunicationDevice(speaker)
                }
            } else {
                @Suppress("DEPRECATION")
                audioManager.isSpeakerphoneOn = true
            }
            audioFocusConfigured = true
        } catch (_: Throwable) {
        }
    }

    private fun restoreAudioMode() {
        if (!audioFocusConfigured) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                audioManager.clearCommunicationDevice()
            } else {
                @Suppress("DEPRECATION")
                audioManager.isSpeakerphoneOn = previousSpeakerOn
            }
            audioManager.mode = previousAudioMode
        } catch (_: Throwable) {
        } finally {
            audioFocusConfigured = false
        }
    }

    @Synchronized
    fun leaveVoiceChannel() {
        signalListener?.remove()
        signalListener = null
        peerConnections.keys.toList().forEach { closePeer(it) }
        currentRoomCode = null
        myUid = null
        localAudioTrack?.setEnabled(false)
        restoreAudioMode()
        _state.value = VoiceChannelState(
            status = VoiceConnectionStatus.IDLE,
            hasTurnConfigured = hasTurnConfigured
        )
    }

    fun release() {
        leaveVoiceChannel()
        try {
            localAudioTrack?.dispose()
            localAudioTrack = null
            localAudioSource?.dispose()
            localAudioSource = null
            audioDeviceModule?.release()
            audioDeviceModule = null
            factory?.dispose()
            factory = null
        } catch (_: Throwable) {
        }
    }

    private open class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(desc: SessionDescription?) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(error: String?) {}
        override fun onSetFailure(error: String?) {}
    }

    companion object {
        private const val TAG = "WebRtcVoiceService"
    }
}
