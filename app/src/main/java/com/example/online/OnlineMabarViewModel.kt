package com.example.online

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.VoiceChannelState
import com.example.audio.WebRtcVoiceService
import com.example.data.GameId
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface OnlineAuthUiState {
    data object SignedOut : OnlineAuthUiState
    data object SigningIn : OnlineAuthUiState
    data class SignedIn(val user: FirebaseUser) : OnlineAuthUiState
}

class OnlineMabarViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = OnlineMabarRepository(application.applicationContext)
    private val auth = FirebaseAuth.getInstance()
    val voice = WebRtcVoiceService(application.applicationContext)
    val voiceState: StateFlow<VoiceChannelState> = voice.state

    private val _authState = MutableStateFlow<OnlineAuthUiState>(
        auth.currentUser?.let { OnlineAuthUiState.SignedIn(it) } ?: OnlineAuthUiState.SignedOut
    )
    val authState: StateFlow<OnlineAuthUiState> = _authState.asStateFlow()

    private val _myRooms = MutableStateFlow<List<OnlineRoom>>(emptyList())
    val myRooms: StateFlow<List<OnlineRoom>> = _myRooms.asStateFlow()

    private val _activeRoom = MutableStateFlow<OnlineRoom?>(null)
    val activeRoom: StateFlow<OnlineRoom?> = _activeRoom.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var roomsJob: Job? = null
    private var activeRoomJob: Job? = null

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        if (user != null) {
            _authState.value = OnlineAuthUiState.SignedIn(user)
            startObservingMyRooms(user.uid)
        } else {
            _authState.value = OnlineAuthUiState.SignedOut
            roomsJob?.cancel()
            activeRoomJob?.cancel()
            voice.leaveVoiceChannel()
            _myRooms.value = emptyList()
            _activeRoom.value = null
        }
    }

    init {
        auth.addAuthStateListener(authListener)
        auth.currentUser?.let { startObservingMyRooms(it.uid) }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun signInWithGoogle(context: Context, playerName: String, avatarIndex: Int) {
        viewModelScope.launch {
            _authState.value = OnlineAuthUiState.SigningIn
            _errorMessage.value = null
            when (val res = FirebaseAuthHelper.signInWithGoogle(context)) {
                is AuthResult.Success -> {
                    _authState.value = OnlineAuthUiState.SignedIn(res.user)
                    val nameToSave = playerName.ifBlank { res.user.displayName ?: "Pemain" }
                    repo.upsertUserProfile(res.user.uid, nameToSave, avatarIndex)
                    startObservingMyRooms(res.user.uid)
                }
                AuthResult.Cancelled -> {
                    _authState.value = OnlineAuthUiState.SignedOut
                }
                is AuthResult.Error -> {
                    _authState.value = OnlineAuthUiState.SignedOut
                    _errorMessage.value = res.message
                }
            }
        }
    }

    fun signOut(context: Context) {
        viewModelScope.launch {
            activeRoomJob?.cancel()
            roomsJob?.cancel()
            voice.leaveVoiceChannel()
            _activeRoom.value = null
            _myRooms.value = emptyList()
            FirebaseAuthHelper.signOut(context)
        }
    }

    fun createRoom(
        gameId: GameId,
        maxPlayers: Int,
        playerName: String,
        avatarIndex: Int,
        micEnabled: Boolean
    ) {
        val user = auth.currentUser ?: return
        viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            repo.upsertUserProfile(user.uid, playerName, avatarIndex)
            val result = repo.createRoom(
                hostUid = user.uid,
                hostName = playerName,
                hostAvatar = avatarIndex,
                micEnabled = micEnabled,
                gameId = gameId,
                maxPlayers = maxPlayers
            )
            _isBusy.value = false
            result.onSuccess { created ->
                openRoom(created.roomCode)
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Gagal membuat ruang mabar."
            }
        }
    }

    fun joinRoom(
        code: String,
        playerName: String,
        avatarIndex: Int,
        micEnabled: Boolean
    ) {
        val user = auth.currentUser ?: return
        viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            repo.upsertUserProfile(user.uid, playerName, avatarIndex)
            val result = repo.joinRoomByCode(
                rawCode = code,
                uid = user.uid,
                playerName = playerName,
                avatarIndex = avatarIndex,
                micEnabled = micEnabled
            )
            _isBusy.value = false
            result.onSuccess { joined ->
                openRoom(joined.roomCode)
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Gagal bergabung ke ruang."
            }
        }
    }

    fun openRoom(roomCode: String) {
        activeRoomJob?.cancel()
        activeRoomJob = viewModelScope.launch {
            repo.observeRoom(roomCode).collect { res ->
                res.onSuccess { room ->
                    if (room == null) {
                        _activeRoom.value = null
                        _errorMessage.value = "Ruang mabar telah ditutup oleh Host."
                    } else {
                        _activeRoom.value = room
                    }
                }.onFailure { err ->
                    _errorMessage.value = err.localizedMessage ?: "Koneksi ruang terganggu."
                }
            }
        }
    }

    fun syncMicStateToActiveRoom(micEnabled: Boolean) {
        voice.setLocalMicEnabled(micEnabled)
        val room = _activeRoom.value ?: return
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            repo.updateMicStatus(room.roomCode, uid, micEnabled)
        }
    }

    fun joinOrSyncVoiceChannel(room: OnlineRoom, micEnabled: Boolean, hasRecordPermission: Boolean) {
        val uid = auth.currentUser?.uid ?: return
        if (!hasRecordPermission) {
            voice.setLocalMicEnabled(false)
            // Still join so player can listen to teammates even before granting mic permission
            voice.joinVoiceChannel(room.roomCode, uid, room.memberUids, micEnabled = false)
            return
        }
        voice.joinVoiceChannel(room.roomCode, uid, room.memberUids, micEnabled = micEnabled)
    }

    fun syncVoiceMutePreferences(mutedIds: Set<String>, muteAllOthers: Boolean) {
        voice.applyRemoteMutePreferences(mutedIds, muteAllOthers)
    }

    fun startOnlineGame() {
        val room = _activeRoom.value ?: return
        val uid = auth.currentUser?.uid ?: return
        if (room.hostUid != uid || room.players.size < 2) return
        val gameId = GameId.entries.firstOrNull { it.routeKey == room.gameId } ?: GameId.CHESS
        val initialJson = OnlineGameSyncCodec.createInitialGameJson(
            gameId = gameId,
            playerNames = room.players.map { it.name }
        )
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.updateGameState(
                roomCode = room.roomCode,
                status = "playing",
                gameStateJson = initialJson,
                turnUid = room.players.first().uid,
                nextVersion = room.version + 1
            )
            _isBusy.value = false
            res.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Gagal memulai permainan."
            }
        }
    }

    fun pushGameState(
        nextJson: String,
        nextTurnUid: String,
        nextStatus: String = "playing"
    ) {
        val room = _activeRoom.value ?: return
        viewModelScope.launch {
            val res = repo.updateGameState(
                roomCode = room.roomCode,
                status = nextStatus,
                gameStateJson = nextJson,
                turnUid = nextTurnUid,
                nextVersion = room.version + 1
            )
            res.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Gagal mengirim giliran."
            }
        }
    }

    fun leaveActiveRoom() {
        val room = _activeRoom.value ?: return
        val uid = auth.currentUser?.uid ?: return
        activeRoomJob?.cancel()
        voice.leaveVoiceChannel()
        _activeRoom.value = null
        viewModelScope.launch {
            repo.leaveOrDeleteRoom(room.roomCode, uid)
        }
    }

    fun detachRoomViewOnly() {
        activeRoomJob?.cancel()
        voice.leaveVoiceChannel()
        _activeRoom.value = null
    }

    private fun startObservingMyRooms(uid: String) {
        roomsJob?.cancel()
        roomsJob = viewModelScope.launch {
            repo.observeMyRooms(uid).collect { res ->
                res.onSuccess { list -> _myRooms.value = list }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        auth.removeAuthStateListener(authListener)
        voice.release()
    }
}
