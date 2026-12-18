package com.example.online

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.FluxAudioEngine
import com.example.audio.LocalMicController
import com.example.audio.LocalMicState
import com.example.audio.LocalOnRequestMicToggle
import com.example.audio.MicParticipant
import com.example.audio.MicRosterDialog
import com.example.audio.OnlineMicBadgePill
import com.example.audio.SoundEffect
import com.example.audio.VoiceChannelState
import com.example.data.GameCatalog
import com.example.data.GameId
import com.example.data.UserSettings
import com.example.ui.screens.AvatarBadge
import com.example.ui.theme.FluxAmber
import com.example.ui.theme.FluxCoral
import com.example.ui.theme.FluxCyan
import com.example.ui.theme.FluxMint
import com.example.ui.theme.FluxPink
import com.example.ui.theme.FluxPurple
import com.example.ui.theme.GameCustomIcon
import com.example.ui.theme.LiquidGlassBackdrop
import com.example.ui.theme.LiquidGlassButton
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassChip
import com.example.ui.theme.LiquidGlassSecondaryButton
import com.example.ui.theme.LiquidGlassTopBar
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun OnlineMabarScreen(
    onlineVm: OnlineMabarViewModel,
    settings: UserSettings,
    initialGameId: GameId = GameId.CHESS,
    audioEngine: FluxAudioEngine,
    onToggleMute: () -> Unit,
    onOpenRules: (GameId) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val authState by onlineVm.authState.collectAsStateWithLifecycle()
    val activeRoom by onlineVm.activeRoom.collectAsStateWithLifecycle()
    val myRooms by onlineVm.myRooms.collectAsStateWithLifecycle()
    val isBusy by onlineVm.isBusy.collectAsStateWithLifecycle()
    val errorMessage by onlineVm.errorMessage.collectAsStateWithLifecycle()
    val voiceState by onlineVm.voiceState.collectAsStateWithLifecycle()
    val micState = LocalMicState.current
    val micController = LocalMicController.current

    // Release standalone AudioRecord loop while WebRTC owns the mic inside an online room
    DisposableEffect(activeRoom?.roomCode) {
        val inRoom = activeRoom != null
        if (inRoom) {
            micController?.setWebRtcOwnsMicrophone(true)
        }
        onDispose {
            if (inRoom) {
                micController?.setWebRtcOwnsMicrophone(false)
            }
        }
    }

    // Join & sync WebRTC voice mesh whenever room, member list, or mic permission changes
    LaunchedEffect(activeRoom?.roomCode, activeRoom?.memberUids, micState.hasPermission) {
        val room = activeRoom ?: return@LaunchedEffect
        onlineVm.joinOrSyncVoiceChannel(room, micState.isMicOn, micState.hasPermission)
    }

    // Sync local mic ON/OFF to Firestore presence + WebRTC localAudioTrack
    LaunchedEffect(micState.isMicOn, activeRoom?.roomCode) {
        if (activeRoom != null) {
            onlineVm.syncMicStateToActiveRoom(micState.isMicOn)
        }
    }

    // Sync per-player mute / mute-all-others genuinely onto incoming WebRTC AudioTracks
    LaunchedEffect(micState.mutedPlayerIds, micState.muteAllOthers) {
        onlineVm.syncVoiceMutePreferences(micState.mutedPlayerIds, micState.muteAllOthers)
    }

    val currentUser = (authState as? OnlineAuthUiState.SignedIn)?.user

    if (currentUser != null && activeRoom != null && activeRoom!!.status != "waiting") {
        // Live cross-network synchronized game view!
        OnlineSyncedGamePlayScreen(
            room = activeRoom!!,
            myUid = currentUser.uid,
            isMuted = settings.isMuted,
            voiceState = voiceState,
            audioEngine = audioEngine,
            onToggleMute = onToggleMute,
            onOpenRules = onOpenRules,
            onPushGameState = { json, nextTurnUid, nextStatus ->
                onlineVm.pushGameState(json, nextTurnUid, nextStatus)
            },
            onRestartMatch = {
                onlineVm.startOnlineGame()
            },
            onLeaveRoom = {
                onlineVm.leaveActiveRoom()
            }
        )
        return
    }

    BackHandler {
        if (activeRoom != null) {
            onlineVm.leaveActiveRoom()
        } else {
            onBack()
        }
    }

    LiquidGlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            LiquidGlassTopBar(
                title = "Mabar Online",
                subtitle = "Beda Jaringan via Cloud Firestore",
                onBack = {
                    if (activeRoom != null) onlineVm.leaveActiveRoom() else onBack()
                },
                isMuted = settings.isMuted,
                onToggleMute = onToggleMute,
                extraActions = if (currentUser != null && activeRoom == null) {
                    {
                        IconButton(
                            onClick = { onlineVm.signOut(context) },
                            modifier = Modifier.testTag("online_signout_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = "Keluar akun Google",
                                tint = FluxCoral
                            )
                        }
                    }
                } else null
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (authState) {
                    OnlineAuthUiState.SignedOut, OnlineAuthUiState.SigningIn -> {
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 560.dp),
                            accentColor = FluxCyan
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.Public, contentDescription = null, tint = FluxCyan, modifier = Modifier.size(48.dp))
                                Text(
                                    text = "Masuk untuk Mabar Lintas Jaringan",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = TextPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Masuk dengan akun Google agar dapat membuat ruang kode 6 huruf dan bermain bersama teman dari jaringan internet berbeda.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                                if (errorMessage != null) {
                                    Text(
                                        text = errorMessage!!,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = FluxCoral,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                if (authState == OnlineAuthUiState.SigningIn) {
                                    CircularProgressIndicator(color = FluxCyan)
                                } else {
                                    LiquidGlassButton(
                                        text = "Masuk dengan Google",
                                        onClick = {
                                            audioEngine.play(SoundEffect.UI_CLICK)
                                            onlineVm.signInWithGoogle(context, settings.playerName, settings.avatarIndex)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        leadingIcon = { Icon(Icons.Rounded.Login, contentDescription = null) },
                                        testTag = "online_google_signin_button"
                                    )
                                }
                            }
                        }
                    }

                    is OnlineAuthUiState.SignedIn -> {
                        key(currentUser!!.uid) {
                            if (activeRoom != null) {
                                OnlineWaitingRoomContent(
                                    room = activeRoom!!,
                                    myUid = currentUser.uid,
                                    voiceState = voiceState,
                                    isBusy = isBusy,
                                    errorMessage = errorMessage,
                                    onStartGame = {
                                        audioEngine.play(SoundEffect.GAME_START)
                                        onlineVm.startOnlineGame()
                                    },
                                    onLeaveRoom = {
                                        audioEngine.play(SoundEffect.UI_CLICK)
                                        onlineVm.leaveActiveRoom()
                                    }
                                )
                            } else {
                                OnlineLobbyHubContent(
                                    initialGameId = initialGameId,
                                    settings = settings,
                                    myRooms = myRooms,
                                    isBusy = isBusy,
                                    errorMessage = errorMessage,
                                    onCreateRoom = { gameId, maxP ->
                                        audioEngine.play(SoundEffect.UI_CLICK)
                                        onlineVm.createRoom(
                                            gameId = gameId,
                                            maxPlayers = maxP,
                                            playerName = settings.playerName,
                                            avatarIndex = settings.avatarIndex,
                                            micEnabled = micState.isMicOn
                                        )
                                    },
                                    onJoinRoom = { code ->
                                        audioEngine.play(SoundEffect.UI_CLICK)
                                        onlineVm.joinRoom(
                                            code = code,
                                            playerName = settings.playerName,
                                            avatarIndex = settings.avatarIndex,
                                            micEnabled = micState.isMicOn
                                        )
                                    },
                                    onOpenSavedRoom = { code ->
                                        onlineVm.openRoom(code)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineLobbyHubContent(
    initialGameId: GameId,
    settings: UserSettings,
    myRooms: List<OnlineRoom>,
    isBusy: Boolean,
    errorMessage: String?,
    onCreateRoom: (GameId, Int) -> Unit,
    onJoinRoom: (String) -> Unit,
    onOpenSavedRoom: (String) -> Unit
) {
    var selectedGameId by remember { mutableStateOf(initialGameId) }
    val selectedGame = remember(selectedGameId) { GameCatalog.getById(selectedGameId) }
    var maxPlayers by remember(selectedGameId) { mutableIntStateOf(if (selectedGameId == GameId.CHESS) 2 else 4) }
    var joinCodeInput by remember { mutableStateOf("") }

    // Join Room by Code
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp),
        accentColor = FluxMint
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Gabung Ruang via Kode (Beda Jaringan)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            OutlinedTextField(
                value = joinCodeInput,
                onValueChange = { joinCodeInput = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(8) },
                label = { Text("Masukkan Kode Ruang (6 Huruf/Angka)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("online_join_code_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FluxMint,
                    unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedLabelColor = FluxMint,
                    unfocusedLabelColor = TextSecondary
                )
            )
            if (errorMessage != null) {
                Text(errorMessage, style = MaterialTheme.typography.bodyMedium, color = FluxCoral)
            }
            LiquidGlassButton(
                text = if (isBusy) "Menghubungkan..." else "Gabung Ruang sebagai ${settings.playerName}",
                enabled = !isBusy && joinCodeInput.length >= 6,
                onClick = { onJoinRoom(joinCodeInput) },
                modifier = Modifier.fillMaxWidth(),
                accentStart = FluxMint,
                accentEnd = FluxCyan,
                leadingIcon = { Icon(Icons.Rounded.Login, contentDescription = null) },
                testTag = "online_join_room_button"
            )
        }
    }

    // Create Room
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp),
        accentColor = FluxPurple
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Buat Ruang Mabar Baru", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GameCatalog.items.forEach { item ->
                    val selected = item.id == selectedGameId
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) item.accentStart.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f))
                            .border(
                                1.dp,
                                if (selected) item.accentStart else Color.White.copy(alpha = 0.16f),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { selectedGameId = item.id }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        GameCustomIcon(gameId = item.id, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(item.title, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    }
                }
            }

            if (selectedGame.maxPlayers > 2) {
                val options = if (selectedGameId == GameId.POKER) listOf(3, 4) else listOf(2, 4, 6, 8)
                Text("Maksimal Pemain: $maxPlayers", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    options.forEach { count ->
                        LiquidGlassChip(
                            label = "$count P",
                            selected = maxPlayers == count,
                            onClick = { maxPlayers = count },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Text("Catur dimainkan 2 pemain online.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }

            LiquidGlassButton(
                text = if (isBusy) "Membuat Ruang..." else "Buat Ruang ${selectedGame.title}",
                enabled = !isBusy,
                onClick = { onCreateRoom(selectedGameId, maxPlayers) },
                modifier = Modifier.fillMaxWidth(),
                accentStart = selectedGame.accentStart,
                accentEnd = selectedGame.accentEnd,
                leadingIcon = { Icon(Icons.Rounded.AddCircle, contentDescription = null) },
                testTag = "online_create_room_button"
            )
        }
    }

    if (myRooms.isNotEmpty()) {
        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            accentColor = FluxCyan
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Ruang Aktif Anda", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                myRooms.forEach { r ->
                    val g = GameCatalog.getById(GameId.entries.firstOrNull { it.routeKey == r.gameId } ?: GameId.CHESS)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .clickable { onOpenSavedRoom(r.roomCode) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GameCustomIcon(gameId = g.id, modifier = Modifier.size(30.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${g.title} • Kode: ${r.roomCode}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("${r.players.size}/${r.maxPlayers} pemain • ${r.status}", style = MaterialTheme.typography.labelSmall, color = FluxCyan)
                        }
                        TextButton(onClick = { onOpenSavedRoom(r.roomCode) }) {
                            Text("Masuk", color = FluxMint)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineWaitingRoomContent(
    room: OnlineRoom,
    myUid: String,
    voiceState: VoiceChannelState,
    isBusy: Boolean,
    errorMessage: String?,
    onStartGame: () -> Unit,
    onLeaveRoom: () -> Unit
) {
    val context = LocalContext.current
    val game = remember(room.gameId) {
        GameCatalog.getById(GameId.entries.firstOrNull { it.routeKey == room.gameId } ?: GameId.CHESS)
    }
    var copiedNotice by remember { mutableStateOf(false) }
    var showMicRoster by remember { mutableStateOf(false) }
    val micState = LocalMicState.current
    val micController = LocalMicController.current
    val onToggleOwnMic = LocalOnRequestMicToggle.current
    val onMicCount = remember(room.players) { room.players.count { it.micEnabled } }

    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp),
        accentColor = game.accentStart
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GameCustomIcon(gameId = game.id, modifier = Modifier.size(48.dp))
            Text("Ruang ${game.title}", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(FluxCyan.copy(alpha = 0.16f))
                    .border(1.5.dp, FluxCyan, RoundedCornerShape(16.dp))
                    .clickable {
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cb.setPrimaryClip(ClipData.newPlainText("Kode Ruang Flux Party", room.roomCode))
                        copiedNotice = true
                    }
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = room.roomCode,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin kode ruang", tint = FluxCyan, modifier = Modifier.size(20.dp))
                }
            }

            Text(
                text = if (copiedNotice) "Kode ruang disalin! Bagikan ke teman di jaringan berbeda." else "Bagikan kode di atas agar teman di jaringan lain bisa bergabung.",
                style = MaterialTheme.typography.bodySmall,
                color = if (copiedNotice) FluxMint else TextSecondary,
                textAlign = TextAlign.Center
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Groups, contentDescription = null, tint = FluxCyan, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Pemain (${room.players.size}/${room.maxPlayers})",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                }
                OnlineMicBadgePill(
                    onMicCount = onMicCount,
                    muteAllActive = micState.muteAllOthers,
                    onClick = { showMicRoster = true }
                )
            }

            room.players.forEach { p ->
                val isSelf = p.uid == myUid
                val isMutedByMe = !isSelf && micState.isPlayerMuted(p.uid)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (p.micEnabled && !isMutedByMe) FluxMint.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.07f))
                        .border(
                            1.dp,
                            if (p.micEnabled && !isMutedByMe) FluxMint.copy(alpha = 0.6f) else Color.Transparent,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { showMicRoster = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AvatarBadge(index = p.avatarIndex, modifier = Modifier.size(36.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = p.name + if (isSelf) " (Anda)" else "",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (p.uid == room.hostUid) {
                                Text("Host Ruang", style = MaterialTheme.typography.labelSmall, color = FluxAmber)
                            }
                            Text(
                                text = when {
                                    isMutedByMe -> "DIBISUKAN"
                                    p.micEnabled -> "ON MIC"
                                    else -> "Mic OFF"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isMutedByMe -> FluxCoral
                                    p.micEnabled -> FluxMint
                                    else -> TextMuted
                                }
                            )
                        }
                    }
                    Icon(
                        imageVector = if (p.micEnabled) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                        contentDescription = if (p.micEnabled) "ON MIC" else "Mic mati",
                        tint = if (p.micEnabled) FluxMint else TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (errorMessage != null) {
                Text(errorMessage, style = MaterialTheme.typography.bodyMedium, color = FluxCoral)
            }

            if (room.hostUid == myUid) {
                val minReq = game.minPlayers
                LiquidGlassButton(
                    text = if (room.players.size < minReq) "Menunggu Minimal $minReq Pemain..." else "Mulai Game Online",
                    enabled = !isBusy && room.players.size >= minReq,
                    onClick = onStartGame,
                    modifier = Modifier.fillMaxWidth(),
                    accentStart = game.accentStart,
                    accentEnd = game.accentEnd,
                    leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                    testTag = "online_start_match_button"
                )
            } else {
                Text(
                    text = "Menunggu Host memulai permainan...",
                    style = MaterialTheme.typography.labelLarge,
                    color = FluxCyan
                )
            }

            LiquidGlassSecondaryButton(
                text = "Keluar Ruang",
                onClick = onLeaveRoom,
                accentColor = FluxCoral,
                modifier = Modifier.fillMaxWidth(),
                testTag = "online_leave_room_button"
            )
        }
    }

    if (showMicRoster) {
        MicRosterDialog(
            participants = room.players.map {
                MicParticipant(
                    id = it.uid,
                    name = it.name,
                    isSelf = it.uid == myUid,
                    isMicOn = it.micEnabled,
                    avatarIndex = it.avatarIndex
                )
            },
            micState = micState,
            voiceState = voiceState,
            onToggleOwnMic = { onToggleOwnMic?.invoke() },
            onToggleMutePlayer = { pid -> micController?.toggleMutePlayer(pid) },
            onToggleMuteAllOthers = { micController?.toggleMuteAllOthers() },
            onDismiss = { showMicRoster = false }
        )
    }
}
