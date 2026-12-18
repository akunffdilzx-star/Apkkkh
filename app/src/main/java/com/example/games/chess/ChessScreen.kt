package com.example.games.chess

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.FluxAudioEngine
import com.example.audio.SoundEffect
import com.example.ui.theme.ChessGreenDark
import com.example.ui.theme.ChessGreenLight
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
import com.example.ui.theme.FluxPurple
import com.example.ui.theme.GlassFillElevated
import com.example.ui.theme.LiquidGlassBackdrop
import com.example.ui.theme.LiquidGlassButton
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassChip
import com.example.ui.theme.LiquidGlassSecondaryButton
import com.example.ui.theme.LiquidGlassTopBar
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

enum class ChessBoardTheme(val label: String) {
    CLASSIC_WOOD("Kayu Klasik"),
    TOURNAMENT_GREEN("Hijau Turnamen"),
    BLUE_GLASS("Kaca Biru")
}

@Composable
fun ChessGameScreen(
    whiteName: String,
    blackName: String,
    vsBot: Boolean,
    isMuted: Boolean,
    audioEngine: FluxAudioEngine,
    onToggleMute: () -> Unit,
    onOpenHelp: () -> Unit,
    onExitGame: () -> Unit
) {
    var historyStack by remember { mutableStateOf(listOf(ChessEngine.initialBoardState())) }
    val currentState = historyStack.last()

    var selectedSquare by remember { mutableStateOf<Square?>(null) }
    var pendingPromotionMoves by remember { mutableStateOf<List<ChessMove>?>(null) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var showRestartConfirm by remember { mutableStateOf(false) }
    var isBotThinking by remember { mutableStateOf(false) }
    var boardTheme by remember { mutableStateOf(ChessBoardTheme.CLASSIC_WOOD) }

    val legalMovesForSelected = remember(currentState, selectedSquare) {
        selectedSquare?.let { ChessEngine.legalMovesFrom(currentState, it) }.orEmpty()
    }

    val capturedByWhite = remember(currentState.moveHistory) {
        currentState.moveHistory.mapNotNull { it.captured }.filter { it.color == PieceColor.BLACK }
    }
    val capturedByBlack = remember(currentState.moveHistory) {
        currentState.moveHistory.mapNotNull { it.captured }.filter { it.color == PieceColor.WHITE }
    }

    val isGameFinished = currentState.status == ChessStatus.CHECKMATE ||
        currentState.status == ChessStatus.STALEMATE ||
        currentState.status == ChessStatus.DRAW_INSUFFICIENT_MATERIAL

    BackHandler {
        if (historyStack.size > 1 && !isGameFinished) showExitConfirm = true else onExitGame()
    }

    fun commitMove(move: ChessMove) {
        val next = ChessEngine.applyMove(currentState, move)
        historyStack = historyStack + next
        selectedSquare = null
        pendingPromotionMoves = null

        when {
            next.status == ChessStatus.CHECKMATE -> audioEngine.play(SoundEffect.VICTORY)
            next.status == ChessStatus.STALEMATE || next.status == ChessStatus.DRAW_INSUFFICIENT_MATERIAL ->
                audioEngine.play(SoundEffect.GAME_END)
            next.status == ChessStatus.CHECK -> audioEngine.play(SoundEffect.CHESS_CHECK)
            move.promotion != null -> audioEngine.play(SoundEffect.CHESS_PROMOTE)
            move.captured != null -> audioEngine.play(SoundEffect.CHESS_CAPTURE)
            else -> audioEngine.play(SoundEffect.CHESS_MOVE)
        }
    }

    LaunchedEffect(currentState, vsBot) {
        if (vsBot && !isGameFinished && currentState.turn == PieceColor.BLACK) {
            isBotThinking = true
            delay(360L)
            val botMove = withContext(Dispatchers.Default) {
                ChessEngine.chooseBotMove(currentState)
            }
            isBotThinking = false
            if (botMove != null) commitMove(botMove)
        }
    }

    LiquidGlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            LiquidGlassTopBar(
                title = "Catur",
                subtitle = when (currentState.status) {
                    ChessStatus.CHECK -> "SKAK! Giliran ${if (currentState.turn == PieceColor.WHITE) whiteName else blackName}"
                    ChessStatus.CHECKMATE -> "SKAKMAT!"
                    ChessStatus.STALEMATE -> "Seri (Pat)"
                    ChessStatus.DRAW_INSUFFICIENT_MATERIAL -> "Seri"
                    else -> if (isBotThinking) "Bot sedang berpikir..." else "Giliran ${if (currentState.turn == PieceColor.WHITE) whiteName else blackName}"
                },
                onBack = {
                    if (historyStack.size > 1 && !isGameFinished) showExitConfirm = true else onExitGame()
                },
                isMuted = isMuted,
                onToggleMute = onToggleMute,
                onHelp = onOpenHelp
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Black Player Bar (Top)
                PlayerBoardBar(
                    name = blackName,
                    isWhite = false,
                    isActive = !isGameFinished && currentState.turn == PieceColor.BLACK,
                    isBot = vsBot,
                    inCheck = (currentState.status == ChessStatus.CHECK || currentState.status == ChessStatus.CHECKMATE) &&
                        currentState.turn == PieceColor.BLACK,
                    capturedPieces = capturedByBlack
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Theme Switcher: Kayu Klasik / Hijau Turnamen / Kaca Biru
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ChessBoardTheme.entries.forEach { t ->
                        LiquidGlassChip(
                            label = t.label,
                            selected = boardTheme == t,
                            onClick = { boardTheme = t },
                            accentColor = when (t) {
                                ChessBoardTheme.CLASSIC_WOOD -> ChessWoodDark
                                ChessBoardTheme.TOURNAMENT_GREEN -> ChessGreenDark
                                ChessBoardTheme.BLUE_GLASS -> FluxCyan
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Authentic Tournament 8x8 Chessboard Frame
                val frameBg = when (boardTheme) {
                    ChessBoardTheme.CLASSIC_WOOD -> Brush.linearGradient(
                        listOf(Color(0xFF704825), ChessWoodFrame, Color(0xFF422710))
                    )
                    ChessBoardTheme.TOURNAMENT_GREEN -> Brush.linearGradient(
                        listOf(Color(0xFF33472B), Color(0xFF23331C), Color(0xFF192613))
                    )
                    ChessBoardTheme.BLUE_GLASS -> Brush.linearGradient(
                        listOf(Color(0xFF1A2850), Color(0xFF0E1733), Color(0xFF0B122A))
                    )
                }
                val lightSqColor = when (boardTheme) {
                    ChessBoardTheme.CLASSIC_WOOD -> ChessWoodLight
                    ChessBoardTheme.TOURNAMENT_GREEN -> ChessGreenLight
                    ChessBoardTheme.BLUE_GLASS -> Color(0xFFDEE3E6)
                }
                val darkSqColor = when (boardTheme) {
                    ChessBoardTheme.CLASSIC_WOOD -> ChessWoodDark
                    ChessBoardTheme.TOURNAMENT_GREEN -> ChessGreenDark
                    ChessBoardTheme.BLUE_GLASS -> Color(0xFF5D8AA8)
                }
                val coordFrameText = when (boardTheme) {
                    ChessBoardTheme.CLASSIC_WOOD -> Color(0xFFF3E2C7)
                    ChessBoardTheme.TOURNAMENT_GREEN -> Color(0xFFDDEBD0)
                    ChessBoardTheme.BLUE_GLASS -> Color(0xFFCBD5E1)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(frameBg)
                        .border(2.dp, if (boardTheme == ChessBoardTheme.CLASSIC_WOOD) Color(0xFF9C6F44) else Color.White.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
                        .padding(start = 4.dp, top = 8.dp, end = 8.dp, bottom = 4.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            // Rank labels (8..1) etched along left frame
                            Column(
                                modifier = Modifier
                                    .width(18.dp)
                                    .aspectRatio(1f / 8f),
                                verticalArrangement = Arrangement.SpaceAround,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                for (row in 0..7) {
                                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${8 - row}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = coordFrameText
                                        )
                                    }
                                }
                            }

                            // 8x8 Grid with crisp inner bevel
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .border(2.dp, ChessWoodFrameBevel)
                            ) {
                                for (row in 0..7) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                    ) {
                                        for (col in 0..7) {
                                            val sq = Square(row, col)
                                            val piece = currentState.board[row][col]
                                            val isLight = (row + col) % 2 == 0
                                            val isSelected = selectedSquare == sq
                                            val movesToHere = legalMovesForSelected.filter { it.to == sq }
                                            val isLegalDest = movesToHere.isNotEmpty()
                                            val isLastMoveSq = currentState.lastMove?.from == sq || currentState.lastMove?.to == sq
                                            val isCheckedKing = (currentState.status == ChessStatus.CHECK || currentState.status == ChessStatus.CHECKMATE) &&
                                                piece?.type == PieceType.KING &&
                                                piece.color == currentState.turn

                                            val baseSqColor = if (isLight) lightSqColor else darkSqColor
                                            val tileColor = when {
                                                isSelected -> ChessSelectedHighlight.copy(alpha = 0.85f)
                                                isLastMoveSq -> androidx.compose.ui.graphics.lerp(baseSqColor, ChessLastMoveHighlight, 0.55f)
                                                else -> baseSqColor
                                            }
                                            val innerCoordColor = if (isLight) darkSqColor else lightSqColor

                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxSize()
                                                    .background(tileColor)
                                                    .then(
                                                        if (isCheckedKing) {
                                                            Modifier.background(
                                                                Brush.radialGradient(
                                                                    colors = listOf(Color(0xFFFF1E42), Color(0xCCBE123C), Color.Transparent)
                                                                )
                                                            )
                                                        } else Modifier
                                                    )
                                                    .testTag("chess_sq_${sq.algebraic()}")
                                                    .semantics {
                                                        contentDescription = "Petak ${sq.algebraic()}" +
                                                            (piece?.let { " ${it.color.name} ${it.type.name}" } ?: " kosong")
                                                    }
                                                    .clickable(enabled = !isGameFinished && !isBotThinking) {
                                                        if (isLegalDest) {
                                                            if (movesToHere.size > 1 && movesToHere.any { it.promotion != null }) {
                                                                pendingPromotionMoves = movesToHere
                                                            } else {
                                                                commitMove(movesToHere.first())
                                                            }
                                                        } else if (piece != null && piece.color == currentState.turn) {
                                                            selectedSquare = if (isSelected) null else sq
                                                            audioEngine.play(SoundEffect.UI_CLICK)
                                                        } else {
                                                            selectedSquare = null
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                // Subtle corner coordinate like Lichess/Chess.com
                                                if (col == 7 && row % 2 == 0) {
                                                    Text(
                                                        text = "${8 - row}",
                                                        fontSize = 8.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = innerCoordColor.copy(alpha = 0.6f),
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .padding(end = 2.dp, top = 1.dp)
                                                    )
                                                }
                                                if (piece != null) {
                                                    ChessPieceVector(
                                                        piece = piece,
                                                        modifier = Modifier.padding(1.dp)
                                                    )
                                                }

                                                if (isLegalDest) {
                                                    if (piece != null) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxSize(0.90f)
                                                                .border(4.dp, Color(0x66000000), CircleShape)
                                                        )
                                                    } else {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(13.dp)
                                                                .clip(CircleShape)
                                                                .background(Color(0x52000000))
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // File labels (a..h) etched along bottom frame
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, top = 3.dp)
                        ) {
                            for (col in 0..7) {
                                Text(
                                    text = "${'a' + col}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = coordFrameText,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // White Player Bar (Bottom)
                PlayerBoardBar(
                    name = whiteName,
                    isWhite = true,
                    isActive = !isGameFinished && currentState.turn == PieceColor.WHITE,
                    isBot = false,
                    inCheck = (currentState.status == ChessStatus.CHECK || currentState.status == ChessStatus.CHECKMATE) &&
                        currentState.turn == PieceColor.WHITE,
                    capturedPieces = capturedByWhite
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Action Bar: Undo & Restart
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val canUndo = if (vsBot) historyStack.size >= 3 else historyStack.size >= 2
                    LiquidGlassSecondaryButton(
                        text = "Undo",
                        onClick = {
                            if (canUndo && !isBotThinking) {
                                val drop = if (vsBot && currentState.turn == PieceColor.WHITE) 2 else 1
                                historyStack = historyStack.dropLast(drop.coerceAtMost(historyStack.size - 1))
                                selectedSquare = null
                                audioEngine.play(SoundEffect.UI_CLICK)
                            }
                        },
                        enabled = canUndo && !isBotThinking,
                        modifier = Modifier.weight(1f),
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        testTag = "chess_undo_button"
                    )

                    LiquidGlassSecondaryButton(
                        text = "Mulai Ulang",
                        onClick = { if (historyStack.size > 1) showRestartConfirm = true },
                        accentColor = FluxAmber,
                        modifier = Modifier.weight(1f),
                        leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        testTag = "chess_restart_button"
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Move History Strip
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp),
                    accentColor = FluxPurple
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Riwayat Langkah (${currentState.moveHistory.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        if (currentState.moveHistory.isEmpty()) {
                            Text(
                                text = "Ketuk bidak putih untuk melihat langkah yang tersedia.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        } else {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(end = 8.dp)
                            ) {
                                itemsIndexed(currentState.moveHistory) { idx, move ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.White.copy(alpha = 0.09f))
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "${idx + 1}. ${move.notation()}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (isGameFinished) {
                    Spacer(modifier = Modifier.height(12.dp))
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp),
                        accentColor = FluxMint
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = FluxAmber, modifier = Modifier.size(38.dp))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = when (currentState.status) {
                                    ChessStatus.CHECKMATE -> {
                                        val win = if (currentState.winner == PieceColor.WHITE) whiteName else blackName
                                        "Skakmat! $win Menang!"
                                    }
                                    ChessStatus.STALEMATE -> "Hasil Seri (Pat)"
                                    else -> "Hasil Seri (Materi Tidak Cukup)"
                                },
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                LiquidGlassButton(
                                    text = "Main Lagi",
                                    onClick = {
                                        historyStack = listOf(ChessEngine.initialBoardState())
                                        selectedSquare = null
                                        audioEngine.play(SoundEffect.GAME_START)
                                    },
                                    modifier = Modifier.weight(1f),
                                    testTag = "chess_play_again"
                                )
                                LiquidGlassSecondaryButton(
                                    text = "Keluar",
                                    onClick = onExitGame,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    val promoChoices = pendingPromotionMoves
    if (promoChoices != null) {
        AlertDialog(
            onDismissRequest = { pendingPromotionMoves = null },
            containerColor = GlassFillElevated,
            title = { Text("Promosi Pion", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pilih bidak promosi:", color = TextSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        promoChoices.forEach { m ->
                            val label = when (m.promotion) {
                                PieceType.QUEEN -> "Menteri"
                                PieceType.ROOK -> "Benteng"
                                PieceType.BISHOP -> "Gajah"
                                PieceType.KNIGHT -> "Kuda"
                                else -> ""
                            }
                            LiquidGlassSecondaryButton(
                                text = label,
                                onClick = { commitMove(m) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    if (showRestartConfirm) {
        AlertDialog(
            onDismissRequest = { showRestartConfirm = false },
            containerColor = GlassFillElevated,
            title = { Text("Mulai Ulang Catur?", color = TextPrimary) },
            text = { Text("Progres papan catur saat ini akan dihapus.", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showRestartConfirm = false
                    historyStack = listOf(ChessEngine.initialBoardState())
                    selectedSquare = null
                    audioEngine.play(SoundEffect.GAME_START)
                }) { Text("Mulai Ulang", color = FluxCoral) }
            },
            dismissButton = {
                TextButton(onClick = { showRestartConfirm = false }) { Text("Batal", color = TextSecondary) }
            }
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            containerColor = GlassFillElevated,
            title = { Text("Keluar dari Permainan?", color = TextPrimary) },
            text = { Text("Progres pertandingan catur saat ini akan hilang.", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showExitConfirm = false
                    audioEngine.play(SoundEffect.GAME_END)
                    onExitGame()
                }) { Text("Keluar", color = FluxCoral) }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) { Text("Lanjutkan Main", color = FluxCyan) }
            }
        )
    }
}

@Composable
private fun PlayerBoardBar(
    name: String,
    isWhite: Boolean,
    isActive: Boolean,
    isBot: Boolean,
    inCheck: Boolean,
    capturedPieces: List<ChessPiece>
) {
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp),
        shape = RoundedCornerShape(16.dp),
        accentColor = when {
            inCheck -> FluxCoral
            isActive -> FluxCyan
            else -> FluxPurple
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(
                            if (isWhite) {
                                Brush.verticalGradient(listOf(Color.White, Color(0xFFCBD5E1)))
                            } else {
                                Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF090F20)))
                            }
                        )
                        .border(1.5.dp, if (isActive) FluxCyan else Color.White.copy(alpha = 0.4f), CircleShape)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isActive) FluxCyan else TextPrimary
                        )
                        if (isBot) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.Rounded.SmartToy, contentDescription = "Bot", tint = FluxCyan, modifier = Modifier.size(15.dp))
                        }
                        if (inCheck) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("SKAK!", style = MaterialTheme.typography.labelSmall, color = FluxCoral, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        text = if (isWhite) "Putih" else "Hitam",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            // Captured mini pieces
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                capturedPieces.takeLast(8).forEach { cap ->
                    Box(modifier = Modifier.size(18.dp)) {
                        ChessPieceVector(piece = cap)
                    }
                }
            }
        }
    }
}
