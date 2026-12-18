package com.example.online

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.AutoFixNormal
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.data.PartyWordBank
import com.example.games.chess.ChessEngine
import com.example.games.chess.ChessMove
import com.example.games.chess.ChessPieceVector
import com.example.games.chess.ChessStatus
import com.example.games.chess.PieceColor
import com.example.games.chess.PieceType
import com.example.games.chess.Square
import com.example.games.drawguess.DrawGuessEngine
import com.example.games.drawguess.DrawPhase
import com.example.games.drawguess.DrawStroke
import com.example.games.drawguess.DrawingPreviewCanvas
import com.example.games.poker.PlayingCard
import com.example.games.poker.PlayingCardView
import com.example.games.poker.PokerEngine
import com.example.games.poker.PokerStreet
import com.example.games.wordguess.WordGuessEngine
import com.example.games.wordguess.WordPhase
import com.example.ui.screens.AvatarBadge
import com.example.ui.theme.ChessLastMoveHighlight
import com.example.ui.theme.ChessSelectedHighlight
import com.example.ui.theme.ChessWoodDark
import com.example.ui.theme.ChessWoodFrame
import com.example.ui.theme.ChessWoodFrameBevel
import com.example.ui.theme.ChessWoodLight
import com.example.ui.theme.FluxAmber
import com.example.ui.theme.FluxBlue
import com.example.ui.theme.FluxCoral
import com.example.ui.theme.FluxCyan
import com.example.ui.theme.FluxMint
import com.example.ui.theme.FluxPink
import com.example.ui.theme.FluxPurple
import com.example.ui.theme.GlassFillElevated
import com.example.ui.theme.LiquidGlassBackdrop
import com.example.ui.theme.LiquidGlassButton
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassChip
import com.example.ui.theme.LiquidGlassSecondaryButton
import com.example.ui.theme.LiquidGlassTopBar
import com.example.ui.theme.PokerFeltCenter
import com.example.ui.theme.PokerFeltEdge
import com.example.ui.theme.PokerRailWood
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun OnlineSyncedGamePlayScreen(
    room: OnlineRoom,
    myUid: String,
    isMuted: Boolean,
    voiceState: VoiceChannelState? = null,
    audioEngine: FluxAudioEngine,
    onToggleMute: () -> Unit,
    onOpenRules: (GameId) -> Unit,
    onPushGameState: (nextJson: String, nextTurnUid: String, nextStatus: String) -> Unit,
    onRestartMatch: () -> Unit,
    onLeaveRoom: () -> Unit
) {
    val gameId = remember(room.gameId) {
        GameId.entries.firstOrNull { it.routeKey == room.gameId } ?: GameId.CHESS
    }
    val gameItem = remember(gameId) { GameCatalog.getById(gameId) }
    val myPlayerIndex = remember(room.players, myUid) {
        room.players.indexOfFirst { it.uid == myUid }.coerceAtLeast(0)
    }
    var showLeaveDialog by remember { mutableStateOf(false) }
    var showMicRoster by remember { mutableStateOf(false) }
    val micState = LocalMicState.current
    val micController = LocalMicController.current
    val onToggleOwnMic = LocalOnRequestMicToggle.current
    val onMicCount = remember(room.players) { room.players.count { it.micEnabled } }

    BackHandler { showLeaveDialog = true }

    LiquidGlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            LiquidGlassTopBar(
                title = "${gameItem.title} Online",
                subtitle = "Ruang ${room.roomCode} • ${room.players.size} Pemain",
                onBack = { showLeaveDialog = true },
                isMuted = isMuted,
                onToggleMute = onToggleMute,
                onHelp = { onOpenRules(gameId) },
                extraActions = {
                    OnlineMicBadgePill(
                        onMicCount = onMicCount,
                        muteAllActive = micState.muteAllOthers,
                        onClick = { showMicRoster = true }
                    )
                }
            )

            // Live Online Players & Mic Status Strip (tap any player to view/mute!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                room.players.forEach { p ->
                    val isTurn = p.uid == room.turnUid
                    val isSelf = p.uid == myUid
                    val isMutedByMe = !isSelf && micState.isPlayerMuted(p.uid)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                when {
                                    isTurn -> FluxCyan.copy(alpha = 0.24f)
                                    p.micEnabled && !isMutedByMe -> FluxMint.copy(alpha = 0.16f)
                                    else -> Color.White.copy(alpha = 0.08f)
                                }
                            )
                            .border(
                                1.dp,
                                when {
                                    isTurn -> FluxCyan
                                    p.micEnabled && !isMutedByMe -> FluxMint
                                    else -> Color.White.copy(alpha = 0.16f)
                                },
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { showMicRoster = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AvatarBadge(index = p.avatarIndex, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = p.name + if (isSelf) " (Anda)" else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        if (isMutedByMe) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = "Pemain dibisukan",
                                tint = FluxCoral,
                                modifier = Modifier.size(14.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (p.micEnabled) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                                contentDescription = if (p.micEnabled) "ON MIC" else "Mic mati",
                                tint = if (p.micEnabled) FluxMint else TextMuted,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (gameId) {
                    GameId.CHESS -> OnlineChessBoard(
                        room = room,
                        myPlayerIndex = myPlayerIndex,
                        audioEngine = audioEngine,
                        onPushState = onPushGameState,
                        onRestart = onRestartMatch
                    )

                    GameId.WORD_GUESS -> OnlineWordChainBoard(
                        room = room,
                        myPlayerIndex = myPlayerIndex,
                        audioEngine = audioEngine,
                        onPushState = onPushGameState,
                        onRestart = onRestartMatch
                    )

                    GameId.UNO -> OnlineUnoBoard(
                        room = room,
                        myPlayerIndex = myPlayerIndex,
                        audioEngine = audioEngine,
                        onPushState = onPushGameState,
                        onRestart = onRestartMatch
                    )

                    GameId.UNO_FLIP -> OnlineUnoFlipBoard(
                        room = room,
                        myPlayerIndex = myPlayerIndex,
                        audioEngine = audioEngine,
                        onPushState = onPushGameState,
                        onRestart = onRestartMatch
                    )

                    GameId.UNO_NO_MERCY -> OnlineUnoNoMercyBoard(
                        room = room,
                        myPlayerIndex = myPlayerIndex,
                        audioEngine = audioEngine,
                        onPushState = onPushGameState,
                        onRestart = onRestartMatch
                    )

                    GameId.DRAW_GUESS -> OnlineDrawGuessBoard(
                        room = room,
                        myPlayerIndex = myPlayerIndex,
                        audioEngine = audioEngine,
                        onPushState = onPushGameState,
                        onRestart = onRestartMatch
                    )

                    GameId.POKER -> OnlinePokerBoard(
                        room = room,
                        myPlayerIndex = myPlayerIndex,
                        audioEngine = audioEngine,
                        onPushState = onPushGameState,
                        onRestart = onRestartMatch
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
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

    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            containerColor = GlassFillElevated,
            title = { Text("Keluar dari Ruang Online?", color = TextPrimary) },
            text = { Text("Anda akan keluar dari ruang ${room.roomCode}.", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showLeaveDialog = false
                    onLeaveRoom()
                }) { Text("Keluar", color = FluxCoral) }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) { Text("Batal", color = FluxCyan) }
            }
        )
    }
}

@Composable
private fun OnlineChessBoard(
    room: OnlineRoom,
    myPlayerIndex: Int,
    audioEngine: FluxAudioEngine,
    onPushState: (String, String, String) -> Unit,
    onRestart: () -> Unit
) {
    val state = remember(room.gameStateJson) { OnlineGameSyncCodec.decodeChess(room.gameStateJson) }
    val myColor = if (myPlayerIndex == 0) PieceColor.WHITE else PieceColor.BLACK
    val isMyTurn = state.turn == myColor &&
        (state.status == ChessStatus.IN_PROGRESS || state.status == ChessStatus.CHECK)

    var selectedSquare by remember(room.version) { mutableStateOf<Square?>(null) }
    var legalMovesForSelected by remember(room.version) { mutableStateOf<List<ChessMove>>(emptyList()) }
    var pendingPromo by remember { mutableStateOf<List<ChessMove>?>(null) }

    val turnUid = if (state.turn == PieceColor.WHITE) {
        room.players.getOrNull(0)?.uid.orEmpty()
    } else {
        room.players.getOrNull(1)?.uid ?: room.players.firstOrNull()?.uid.orEmpty()
    }

    fun applyOnlineMove(move: ChessMove) {
        val next = ChessEngine.applyMove(state, move)
        if (next.status == ChessStatus.CHECKMATE || next.status == ChessStatus.STALEMATE) {
            audioEngine.play(SoundEffect.VICTORY)
        } else if (next.status == ChessStatus.CHECK) {
            audioEngine.play(SoundEffect.CHESS_CHECK)
        } else if (move.captured != null) {
            audioEngine.play(SoundEffect.CHESS_CAPTURE)
        } else {
            audioEngine.play(SoundEffect.CHESS_MOVE)
        }
        selectedSquare = null
        legalMovesForSelected = emptyList()
        val nextTurnUid = if (next.turn == PieceColor.WHITE) {
            room.players.getOrNull(0)?.uid.orEmpty()
        } else {
            room.players.getOrNull(1)?.uid ?: room.players.firstOrNull()?.uid.orEmpty()
        }
        val nextStatus = if (next.status == ChessStatus.CHECKMATE || next.status == ChessStatus.STALEMATE || next.status == ChessStatus.DRAW_INSUFFICIENT_MATERIAL) "finished" else "playing"
        onPushState(OnlineGameSyncCodec.encodeChess(next), nextTurnUid, nextStatus)
    }

    LiquidGlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp), accentColor = FluxCyan) {
        Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = when {
                    state.status == ChessStatus.CHECKMATE -> "Skakmat! Pemenang: ${if (state.winner == PieceColor.WHITE) "Putih" else "Hitam"}"
                    state.status == ChessStatus.STALEMATE -> "Seri (Pat)"
                    isMyTurn -> "Giliran Anda (${if (myColor == PieceColor.WHITE) "Putih" else "Hitam"})"
                    else -> "Menunggu Lawan..."
                },
                style = MaterialTheme.typography.titleMedium,
                color = if (isMyTurn) FluxMint else FluxAmber
            )
            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF704825), ChessWoodFrame, Color(0xFF422710))))
                    .border(2.dp, Color(0xFF9C6F44), RoundedCornerShape(16.dp))
                    .padding(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .border(2.dp, ChessWoodFrameBevel)
                ) {
                    for (r in 0..7) {
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            for (c in 0..7) {
                                val sq = Square(r, c)
                                val piece = state.board[r][c]
                                val isDark = (r + c) % 2 == 1
                                val isSelected = selectedSquare == sq
                                val isLastMoveSq = state.lastMove?.from == sq || state.lastMove?.to == sq
                                val isCheckedKing = (state.status == ChessStatus.CHECK || state.status == ChessStatus.CHECKMATE) &&
                                    piece?.type == PieceType.KING && piece.color == state.turn
                                val targetMove = legalMovesForSelected.firstOrNull { it.to == sq }
                                val baseSq = if (isDark) ChessWoodDark else ChessWoodLight
                                val bg = when {
                                    isSelected -> ChessSelectedHighlight.copy(alpha = 0.85f)
                                    isLastMoveSq -> androidx.compose.ui.graphics.lerp(baseSq, ChessLastMoveHighlight, 0.55f)
                                    else -> baseSq
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .background(bg)
                                        .then(
                                            if (isCheckedKing) {
                                                Modifier.background(
                                                    Brush.radialGradient(
                                                        listOf(Color(0xFFFF1E42), Color(0xCCBE123C), Color.Transparent)
                                                    )
                                                )
                                            } else Modifier
                                        )
                                        .clickable(enabled = isMyTurn) {
                                            if (targetMove != null) {
                                                val promos = legalMovesForSelected.filter { it.to == sq && it.promotion != null }
                                                if (promos.isNotEmpty()) {
                                                    pendingPromo = promos
                                                } else {
                                                    applyOnlineMove(targetMove)
                                                }
                                            } else if (piece != null && piece.color == myColor) {
                                                selectedSquare = sq
                                                legalMovesForSelected = ChessEngine.legalMovesFrom(state, sq)
                                            } else {
                                                selectedSquare = null
                                                legalMovesForSelected = emptyList()
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (piece != null) {
                                        ChessPieceVector(piece = piece, modifier = Modifier.fillMaxSize(0.92f))
                                    }
                                    if (targetMove != null) {
                                        if (piece != null) {
                                            Box(modifier = Modifier.fillMaxSize(0.90f).border(3.5.dp, Color(0x66000000), CircleShape))
                                        } else {
                                            Box(modifier = Modifier.size(13.dp).clip(CircleShape).background(Color(0x52000000)))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (room.hostUid == room.players.getOrNull(myPlayerIndex)?.uid &&
                (state.status == ChessStatus.CHECKMATE || state.status == ChessStatus.STALEMATE)
            ) {
                Spacer(modifier = Modifier.height(12.dp))
                LiquidGlassButton(text = "Main Lagi Online", onClick = onRestart, modifier = Modifier.fillMaxWidth())
            }
        }
    }

    if (pendingPromo != null) {
        AlertDialog(
            onDismissRequest = { pendingPromo = null },
            containerColor = GlassFillElevated,
            title = { Text("Pilih Promosi Pion", color = TextPrimary) },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT).forEach { pt ->
                        val move = pendingPromo!!.firstOrNull { it.promotion == pt }
                        if (move != null) {
                            LiquidGlassChip(label = pt.name.take(1), selected = false, onClick = {
                                pendingPromo = null
                                applyOnlineMove(move)
                            })
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }
}

@Composable
private fun OnlineWordChainBoard(
    room: OnlineRoom,
    myPlayerIndex: Int,
    audioEngine: FluxAudioEngine,
    onPushState: (String, String, String) -> Unit,
    onRestart: () -> Unit
) {
    val state = remember(room.gameStateJson) {
        OnlineGameSyncCodec.decodeWordGuess(room.gameStateJson, room.players.map { it.name })
    }
    val isMyTurn = state.currentPlayerIndex == myPlayerIndex && state.phase == WordPhase.ACTIVE_TURN
    var wordInput by remember(room.version) { mutableStateOf("") }
    var localError by remember(room.version) { mutableStateOf<String?>(null) }
    var showOverrideBtn by remember(room.version) { mutableStateOf(false) }

    LiquidGlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp), accentColor = FluxMint) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (state.phase) {
                WordPhase.ACTIVE_TURN -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Ronde ${state.currentRound}/${state.totalRounds}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = if (isMyTurn) "Giliran Anda!" else "Giliran ${state.currentPlayer.name}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isMyTurn) FluxMint else FluxAmber
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50.dp))
                            .background(FluxMint.copy(alpha = 0.2f))
                            .border(1.dp, FluxMint.copy(alpha = 0.75f), RoundedCornerShape(50.dp))
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "KATEGORI WAJIB: ${state.activeCategory.label.uppercase()}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = FluxMint
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(FluxMint.copy(alpha = 0.14f))
                            .border(1.dp, FluxMint.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Awali Kata (${state.activeCategory.label}) Huruf:", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Text(state.requiredLetter.toString(), style = MaterialTheme.typography.displaySmall, color = FluxMint, fontWeight = FontWeight.ExtraBold)
                    }

                    if (state.chain.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            state.chain.forEach { e ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text("${e.word.uppercase()} (${e.endLetter})", style = MaterialTheme.typography.labelMedium, color = FluxCyan)
                                }
                            }
                        }
                    }

                    if (isMyTurn) {
                        OutlinedTextField(
                            value = wordInput,
                            onValueChange = {
                                wordInput = it.take(30)
                                localError = null
                                showOverrideBtn = false
                            },
                            label = { Text("${state.activeCategory.label} awalan '${state.requiredLetter}'") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = FluxMint,
                                unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f),
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )
                        if (localError != null) {
                            Text(localError!!, style = MaterialTheme.typography.bodySmall, color = FluxCoral)
                            if (showOverrideBtn) {
                                LiquidGlassSecondaryButton(
                                    text = "Terima (Valid)",
                                    onClick = {
                                        val next = WordGuessEngine.submitWord(state, wordInput, bypassCategoryDict = true)
                                        if (next.errorMessage == null) {
                                            audioEngine.play(SoundEffect.CORRECT_ANSWER)
                                            val nextUid = room.players.getOrNull(next.currentPlayerIndex)?.uid.orEmpty()
                                            onPushState(OnlineGameSyncCodec.encodeWordGuess(next), nextUid, "playing")
                                        }
                                    },
                                    accentColor = FluxMint,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassButton(
                                text = "Kirim Kata",
                                onClick = {
                                    val next = WordGuessEngine.submitWord(state, wordInput)
                                    if (next.errorMessage != null) {
                                        localError = next.errorMessage
                                        showOverrideBtn = next.pendingOverrideWord != null
                                        audioEngine.play(SoundEffect.CARD_PENALTY)
                                    } else {
                                        audioEngine.play(SoundEffect.CORRECT_ANSWER)
                                        val nextUid = room.players.getOrNull(next.currentPlayerIndex)?.uid.orEmpty()
                                        onPushState(OnlineGameSyncCodec.encodeWordGuess(next), nextUid, "playing")
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                accentStart = FluxMint,
                                accentEnd = FluxCyan
                            )
                            LiquidGlassSecondaryButton(
                                text = "Lewati",
                                onClick = {
                                    val next = WordGuessEngine.handlePassOrTimeout(state, reason = "Melewati giliran")
                                    val nextUid = room.players.getOrNull(next.currentPlayerIndex)?.uid.orEmpty()
                                    onPushState(OnlineGameSyncCodec.encodeWordGuess(next), nextUid, "playing")
                                },
                                accentColor = FluxCoral
                            )
                        }
                    } else {
                        Text("Menunggu ${state.currentPlayer.name} mengirim kata...", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }

                WordPhase.ROUND_RESULT, WordPhase.FINAL_RESULTS -> {
                    Text(
                        text = if (state.phase == WordPhase.FINAL_RESULTS) "Skor Akhir Sambung Kata" else "Ronde ${state.currentRound} Selesai",
                        style = MaterialTheme.typography.headlineSmall,
                        color = FluxCyan
                    )
                    state.players.sortedByDescending { it.score }.forEach { p ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(p.name, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                            Text("${p.score} pts", style = MaterialTheme.typography.labelLarge, color = FluxMint)
                        }
                    }
                    if (myPlayerIndex == 0) {
                        if (state.phase == WordPhase.ROUND_RESULT) {
                            LiquidGlassButton(
                                text = "Lanjut Ronde ${state.currentRound + 1}",
                                onClick = {
                                    val next = WordGuessEngine.advanceToNextRound(state)
                                    val nextUid = room.players.getOrNull(next.currentPlayerIndex)?.uid.orEmpty()
                                    val status = if (next.phase == WordPhase.FINAL_RESULTS) "finished" else "playing"
                                    onPushState(OnlineGameSyncCodec.encodeWordGuess(next), nextUid, status)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            LiquidGlassButton(text = "Main Lagi", onClick = onRestart, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineDrawGuessBoard(
    room: OnlineRoom,
    myPlayerIndex: Int,
    audioEngine: FluxAudioEngine,
    onPushState: (String, String, String) -> Unit,
    onRestart: () -> Unit
) {
    val state = remember(room.gameStateJson) {
        OnlineGameSyncCodec.decodeDrawGuess(room.gameStateJson, room.players.map { it.name })
    }
    var localStrokes by remember(room.version, state.drawerIndex, state.phase) { mutableStateOf<List<DrawStroke>>(emptyList()) }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var activeColor by remember { mutableStateOf(Color(0xFF0F172A)) }
    var isEraser by remember { mutableStateOf(false) }
    var brushSize by remember { mutableFloatStateOf(10f) }
    var guessInput by remember(room.version, state.guessingDrawingIndex) { mutableStateOf("") }
    var guessError by remember(room.version, state.guessingDrawingIndex) { mutableStateOf<String?>(null) }
    val palette = listOf(Color(0xFF0F172A), Color(0xFFEF4444), Color(0xFFF97316), Color(0xFFEAB308), Color(0xFF22C55E), Color(0xFF06B6D4), Color(0xFF3B82F6), Color(0xFF8B5CF6), Color(0xFFEC4899))

    LiquidGlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp), accentColor = FluxCyan) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (state.phase) {
                DrawPhase.HANDOFF_TO_PROMPT, DrawPhase.CHOOSE_PROMPT -> {
                    val isMyPick = state.promptPickerIndex == myPlayerIndex
                    Text("Pilih Kata Rahasia (${state.promptPickerIndex + 1}/${state.players.size})", style = MaterialTheme.typography.titleMedium, color = FluxPurple)
                    if (isMyPick) {
                        state.promptChoices.forEach { word ->
                            val cat = PartyWordBank.drawCategoryFor(word)
                            LiquidGlassButton(
                                text = "$word  •  $cat",
                                onClick = {
                                    audioEngine.play(SoundEffect.UI_CLICK)
                                    val next = DrawGuessEngine.selectPromptForCurrentPlayer(state, word)
                                    val nextUid = if (next.phase == DrawPhase.HANDOFF_TO_DRAWER) {
                                        room.players.getOrNull(next.drawerIndex)?.uid.orEmpty()
                                    } else {
                                        room.players.getOrNull(next.promptPickerIndex)?.uid.orEmpty()
                                    }
                                    onPushState(OnlineGameSyncCodec.encodeDrawGuess(next), nextUid, "playing")
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Text("Menunggu ${state.promptPicker.name} memilih kata...", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }

                DrawPhase.HANDOFF_TO_DRAWER, DrawPhase.DRAWING, DrawPhase.WAIT_FOR_ALL_DRAWERS -> {
                    val normalizedDrawerState = if (state.phase == DrawPhase.WAIT_FOR_ALL_DRAWERS) {
                        DrawGuessEngine.proceedToNextDrawer(state)
                    } else state
                    val isMyDraw = normalizedDrawerState.drawerIndex == myPlayerIndex
                    Text("Giliran Menggambar: ${normalizedDrawerState.drawer.name}", style = MaterialTheme.typography.titleMedium, color = FluxCyan)
                    if (isMyDraw) {
                        Text("Gambar Kata: ${normalizedDrawerState.currentPromptForDrawer}", style = MaterialTheme.typography.titleSmall, color = FluxAmber)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1.1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFFF8FAFC))
                                .border(2.dp, FluxCyan, RoundedCornerShape(14.dp))
                        ) {
                            val drawColor = if (isEraser) Color(0xFFF8FAFC) else activeColor
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(drawColor, brushSize) {
                                        detectTapGestures { off ->
                                            localStrokes = localStrokes + DrawStroke(listOf(off, Offset(off.x + 0.5f, off.y + 0.5f)), drawColor, brushSize)
                                        }
                                    }
                                    .pointerInput(drawColor, brushSize) {
                                        detectDragGestures(
                                            onDragStart = { activePoints = listOf(it) },
                                            onDrag = { ch, _ -> ch.consume(); activePoints = activePoints + ch.position },
                                            onDragEnd = {
                                                if (activePoints.isNotEmpty()) {
                                                    localStrokes = localStrokes + DrawStroke(activePoints, drawColor, brushSize)
                                                    activePoints = emptyList()
                                                }
                                            }
                                        )
                                    }
                            ) {
                                fun drawList(pts: List<Offset>, col: Color, w: Float) {
                                    if (pts.isEmpty()) return
                                    val path = Path().apply { moveTo(pts.first().x, pts.first().y); pts.drop(1).forEach { lineTo(it.x, it.y) } }
                                    drawPath(path, col, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round))
                                }
                                localStrokes.forEach { drawList(it.points, it.color, it.strokeWidth) }
                                if (activePoints.isNotEmpty()) drawList(activePoints, drawColor, brushSize)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            palette.forEach { col ->
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(col)
                                        .border(if (!isEraser && activeColor == col) 3.dp else 1.dp, Color.White, CircleShape)
                                        .clickable { activeColor = col; isEraser = false },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!isEraser && activeColor == col) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            LiquidGlassChip(label = "Hapus", selected = isEraser, onClick = { isEraser = !isEraser }, modifier = Modifier.weight(1f))
                            LiquidGlassSecondaryButton(text = "Undo", onClick = { localStrokes = localStrokes.dropLast(1) }, enabled = localStrokes.isNotEmpty(), modifier = Modifier.weight(1f), leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Undo, null, modifier = Modifier.size(16.dp)) })
                            LiquidGlassSecondaryButton(text = "Hapus Semua", onClick = { localStrokes = emptyList() }, enabled = localStrokes.isNotEmpty(), modifier = Modifier.weight(1.2f), leadingIcon = { Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(16.dp)) })
                        }
                        LiquidGlassButton(
                            text = "Selesai Gambar",
                            onClick = {
                                audioEngine.play(SoundEffect.DRAW_END)
                                val withStrokes = normalizedDrawerState.copy(currentStrokes = localStrokes)
                                val finished = DrawGuessEngine.finishCurrentPlayerDrawing(withStrokes)
                                val pushed = if (finished.phase == DrawPhase.WAIT_FOR_ALL_DRAWERS) DrawGuessEngine.proceedToNextDrawer(finished) else finished
                                val nextUid = if (pushed.phase == DrawPhase.GUESSING) {
                                    room.players.firstOrNull()?.uid.orEmpty()
                                } else {
                                    room.players.getOrNull(pushed.drawerIndex)?.uid.orEmpty()
                                }
                                onPushState(OnlineGameSyncCodec.encodeDrawGuess(pushed), nextUid, "playing")
                            },
                            modifier = Modifier.fillMaxWidth(),
                            leadingIcon = { Icon(Icons.Rounded.AutoFixNormal, null) }
                        )
                    } else {
                        Text("Menunggu ${normalizedDrawerState.drawer.name} menyelesaikan gambar...", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }

                DrawPhase.GUESSING -> {
                    val d = state.currentGuessDrawing
                    val isCreator = d?.drawerIndex == myPlayerIndex
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Tebak Gambar (${state.guessingDrawingIndex + 1}/${state.completedDrawings.size})", style = MaterialTheme.typography.titleMedium, color = FluxPink)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Person, null, tint = FluxCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pembuat: ${d?.drawerName.orEmpty()}", style = MaterialTheme.typography.labelLarge, color = FluxCyan)
                        }
                    }
                    DrawingPreviewCanvas(strokes = d?.strokes.orEmpty())
                    if (isCreator) {
                        Text("Ini gambar Anda — Anda tidak boleh menebak gambar sendiri.", style = MaterialTheme.typography.bodyMedium, color = FluxAmber)
                    } else {
                        OutlinedTextField(
                            value = guessInput,
                            onValueChange = { guessInput = it; guessError = null },
                            label = { Text("Tulis Jawaban") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FluxCyan, unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f), focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                        )
                        if (guessError != null) Text(guessError!!, style = MaterialTheme.typography.bodySmall, color = FluxCoral)
                        LiquidGlassButton(
                            text = "Kirim Tebakan",
                            onClick = {
                                val next = DrawGuessEngine.submitGuess(state, myPlayerIndex, guessInput)
                                if (next.errorMessage != null) {
                                    guessError = next.errorMessage
                                    audioEngine.play(SoundEffect.CARD_PENALTY)
                                } else {
                                    audioEngine.play(SoundEffect.CORRECT_ANSWER)
                                    onPushState(OnlineGameSyncCodec.encodeDrawGuess(next), room.players.first().uid, "playing")
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                DrawPhase.DRAWING_RESULT, DrawPhase.ROUND_RESULT, DrawPhase.FINAL_RESULTS -> {
                    val d = state.currentGuessDrawing
                    Text(
                        text = if (state.guessedByPlayerName != null) "${state.guessedByPlayerName} Menebak Tepat!" else "Klasemen Tebak Gambar",
                        style = MaterialTheme.typography.headlineSmall,
                        color = FluxMint,
                        textAlign = TextAlign.Center
                    )
                    if (d != null && state.phase == DrawPhase.DRAWING_RESULT) {
                        Text("Jawaban: ${d.secretPrompt} • Pembuat: ${d.drawerName}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }
                    state.players.sortedByDescending { it.score }.forEach { p ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(p.name, color = TextPrimary)
                            Text("${p.score} pts", color = FluxCyan, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (myPlayerIndex == 0) {
                        when (state.phase) {
                            DrawPhase.DRAWING_RESULT -> LiquidGlassButton(
                                text = "Lanjut",
                                onClick = {
                                    val next = DrawGuessEngine.advanceAfterDrawingResult(state)
                                    onPushState(OnlineGameSyncCodec.encodeDrawGuess(next), room.players.first().uid, "playing")
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            DrawPhase.ROUND_RESULT -> LiquidGlassButton(
                                text = if (state.currentRound >= state.totalRounds) "Hasil Akhir" else "Ronde Berikutnya",
                                onClick = {
                                    val next = DrawGuessEngine.advanceRound(state)
                                    val status = if (next.phase == DrawPhase.FINAL_RESULTS) "finished" else "playing"
                                    onPushState(OnlineGameSyncCodec.encodeDrawGuess(next), room.players.first().uid, status)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            DrawPhase.FINAL_RESULTS -> LiquidGlassButton(text = "Main Lagi", onClick = onRestart, modifier = Modifier.fillMaxWidth())
                            else -> Unit
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnlinePokerBoard(
    room: OnlineRoom,
    myPlayerIndex: Int,
    audioEngine: FluxAudioEngine,
    onPushState: (String, String, String) -> Unit,
    onRestart: () -> Unit
) {
    val state = remember(room.gameStateJson) {
        OnlineGameSyncCodec.decodePoker(room.gameStateJson, room.players.map { it.name })
    }
    var selectedCards by remember(room.version) { mutableStateOf<List<PlayingCard>>(emptyList()) }
    val myPlayer = state.players.getOrNull(myPlayerIndex)
    val isGameOver = state.street == PokerStreet.GAME_OVER
    val isMyTurn = !isGameOver && state.currentPlayerIndex == myPlayerIndex

    val previewCombo = remember(selectedCards) { PokerEngine.evaluateCombo(selectedCards) }
    val previewError = remember(state, selectedCards) {
        if (selectedCards.isEmpty()) null else PokerEngine.validatePlay(state, selectedCards)
    }

    fun pushCapsa(next: com.example.games.poker.PokerGameState) {
        val nextUid = room.players.getOrNull(next.currentPlayerIndex)?.uid ?: room.players.firstOrNull()?.uid.orEmpty()
        val status = if (next.street == PokerStreet.GAME_OVER) "finished" else "playing"
        onPushState(OnlineGameSyncCodec.encodePoker(next), nextUid, status)
    }

    LiquidGlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 580.dp), accentColor = FluxMint) {
        Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Capsa Banting • Ronde #${state.roundNumber}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(
                    text = if (state.mustPlayThreeDiamonds) "Wajib 3♦" else state.currentCombo?.label ?: "Jalan Bebas",
                    style = MaterialTheme.typography.labelLarge,
                    color = FluxAmber
                )
            }

            // Emerald felt center
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(PokerRailWood)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.radialGradient(listOf(PokerFeltCenter, PokerFeltEdge)))
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.currentCombo != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.currentCombo!!.cards.forEach { card ->
                            PlayingCardView(card = card, highlightWin = true, width = 48.dp, height = 70.dp)
                        }
                    }
                } else {
                    Text(
                        text = if (state.mustPlayThreeDiamonds) "Keluarkan kombinasi dengan 3♦ (3 Wajik)" else "Meja Kosong • Bebas Mulai!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFE2F5EA),
                        textAlign = TextAlign.Center
                    )
                }
                Text(state.lastActionLog, style = MaterialTheme.typography.bodySmall, color = Color(0xFFE2F5EA), textAlign = TextAlign.Center)
            }

            // Players bar
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                state.players.forEachIndexed { idx, p ->
                    val active = !isGameOver && idx == state.currentPlayerIndex
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) FluxCyan.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f))
                            .border(1.dp, if (active) FluxCyan else Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(p.name, style = MaterialTheme.typography.labelMedium, color = if (p.finishRank != null) FluxAmber else TextPrimary)
                        Text(
                            text = if (p.finishRank != null) "JUARA ${p.finishRank}" else "${p.hand.size} kartu",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (p.finishRank != null) FluxAmber else FluxMint
                        )
                        if (p.lastActionLabel.isNotBlank() && p.finishRank == null) {
                            Text(p.lastActionLabel, fontSize = 10.sp, color = TextSecondary)
                        }
                    }
                }
            }

            if (isGameOver) {
                Text("Hasil Akhir Capsa Banting", style = MaterialTheme.typography.titleMedium, color = FluxAmber)
                state.finishOrder.forEachIndexed { pos, pIdx ->
                    val pl = state.players.getOrNull(pIdx) ?: return@forEachIndexed
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Juara ${pos + 1}", fontWeight = FontWeight.Bold, color = FluxAmber)
                        Text(pl.name, color = TextPrimary)
                        Text(if (pl.hand.isEmpty()) "Habis!" else "Sisa ${pl.hand.size}", color = FluxMint)
                    }
                }
                if (myPlayerIndex == 0) {
                    LiquidGlassButton(text = "Main Lagi Online", onClick = onRestart, modifier = Modifier.fillMaxWidth())
                }
            } else if (myPlayer != null) {
                Text(
                    text = if (isMyTurn) "Giliran Anda! (${myPlayer.hand.size} kartu)" else "Menunggu ${state.currentPlayer.name}...",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isMyTurn) FluxMint else FluxAmber
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    myPlayer.hand.forEach { c ->
                        val isSel = c in selectedCards
                        PlayingCardView(
                            card = c,
                            isSelected = isSel,
                            width = 46.dp,
                            height = 68.dp,
                            modifier = Modifier.clickable(enabled = isMyTurn) {
                                audioEngine.play(SoundEffect.UI_CLICK)
                                selectedCards = if (isSel) {
                                    selectedCards - c
                                } else if (selectedCards.size < 5) {
                                    (selectedCards + c).sorted()
                                } else selectedCards
                            }
                        )
                    }
                }
                if (isMyTurn) {
                    if (selectedCards.isNotEmpty()) {
                        Text(
                            text = if (previewError == null && previewCombo != null) "Siap Main: ${previewCombo.label}" else previewError ?: "",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (previewError == null) FluxMint else FluxCoral,
                            textAlign = TextAlign.Center
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LiquidGlassButton(
                            text = "MAIN",
                            enabled = selectedCards.isNotEmpty() && previewError == null,
                            onClick = {
                                audioEngine.play(SoundEffect.CARD_PLAY)
                                val next = PokerEngine.playCards(state, selectedCards, requireHandoff = false)
                                selectedCards = emptyList()
                                pushCapsa(next)
                            },
                            leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                            modifier = Modifier.weight(1.3f)
                        )
                        LiquidGlassSecondaryButton(
                            text = "PASS",
                            enabled = !state.isFreeLead && !state.mustPlayThreeDiamonds,
                            onClick = {
                                audioEngine.play(SoundEffect.UI_CLICK)
                                selectedCards = emptyList()
                                pushCapsa(PokerEngine.passTurn(state, requireHandoff = false))
                            },
                            accentColor = FluxCoral,
                            leadingIcon = { Icon(Icons.Rounded.SkipNext, contentDescription = null) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (selectedCards.isNotEmpty()) {
                        TextButton(onClick = { selectedCards = emptyList() }) {
                            Icon(Icons.Rounded.ClearAll, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Batal Pilih", color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}
