package com.example.games.poker

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Visibility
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.FluxAudioEngine
import com.example.audio.SoundEffect
import com.example.ui.theme.FluxAmber
import com.example.ui.theme.FluxCoral
import com.example.ui.theme.FluxCyan
import com.example.ui.theme.FluxMint
import com.example.ui.theme.FluxPurple
import com.example.ui.theme.GlassFillElevated
import com.example.ui.theme.LiquidGlassBackdrop
import com.example.ui.theme.LiquidGlassButton
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassSecondaryButton
import com.example.ui.theme.LiquidGlassTopBar
import com.example.ui.theme.PokerFeltCenter
import com.example.ui.theme.PokerFeltEdge
import com.example.ui.theme.PokerRailWood
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PokerGameScreen(
    playerConfigs: List<Pair<String, Boolean>>,
    isMuted: Boolean,
    audioEngine: FluxAudioEngine,
    onToggleMute: () -> Unit,
    onOpenHelp: () -> Unit,
    onExitGame: () -> Unit
) {
    var state by remember { mutableStateOf(PokerEngine.startNewGame(playerConfigs)) }
    var selectedCards by remember(state.currentPlayerIndex, state.roundNumber, state.trickCount) {
        mutableStateOf<List<PlayingCard>>(emptyList())
    }
    var showExitConfirm by remember { mutableStateOf(false) }

    val isGameOver = state.street == PokerStreet.GAME_OVER

    BackHandler {
        if (!isGameOver) showExitConfirm = true else onExitGame()
    }

    // Automated Bot Turn
    LaunchedEffect(state.currentPlayerIndex, state.street, state.trickCount, state.waitingForHandoff) {
        if (!isGameOver && !state.waitingForHandoff && state.currentPlayer.isBot) {
            delay(850L)
            val botCards = PokerEngine.chooseBotPlay(state)
            if (botCards.isNotEmpty()) {
                audioEngine.play(SoundEffect.CARD_PLAY)
                state = PokerEngine.playCards(state, botCards)
            } else {
                audioEngine.play(SoundEffect.UI_CLICK)
                state = PokerEngine.passTurn(state)
            }
            if (state.street == PokerStreet.GAME_OVER) {
                audioEngine.play(SoundEffect.VICTORY)
            }
        }
    }

    val previewCombo = remember(selectedCards) { PokerEngine.evaluateCombo(selectedCards) }
    val previewError = remember(state, selectedCards) {
        if (selectedCards.isEmpty()) null else PokerEngine.validatePlay(state, selectedCards)
    }

    LiquidGlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            LiquidGlassTopBar(
                title = "Capsa Banting",
                subtitle = "Big Two • Ronde #${state.roundNumber} (${state.players.size} Pemain)",
                onBack = { if (!isGameOver) showExitConfirm = true else onExitGame() },
                isMuted = isMuted,
                onToggleMute = onToggleMute,
                onHelp = onOpenHelp
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Players Bar (status + remaining cards + Juara rank)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.players.forEachIndexed { idx, p ->
                        val isActive = !isGameOver && idx == state.currentPlayerIndex
                        val hasPassed = idx in state.passedIndices
                        val borderColor = when {
                            p.finishRank != null -> FluxAmber
                            isActive -> FluxCyan
                            hasPassed -> FluxCoral.copy(alpha = 0.6f)
                            else -> Color.White.copy(alpha = 0.2f)
                        }
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    when {
                                        p.finishRank != null -> FluxAmber.copy(alpha = 0.18f)
                                        isActive -> FluxCyan.copy(alpha = 0.22f)
                                        else -> Color.White.copy(alpha = 0.08f)
                                    }
                                )
                                .border(1.3.dp, borderColor, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = p.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (p.isFinished) FluxAmber else TextPrimary,
                                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold
                            )
                            Text(
                                text = if (p.finishRank != null) "JUARA ${p.finishRank}" else "${p.hand.size} kartu",
                                fontSize = 11.sp,
                                color = if (p.finishRank != null) FluxAmber else FluxMint,
                                fontWeight = FontWeight.Bold
                            )
                            if (p.lastActionLabel.isNotBlank() && p.finishRank == null) {
                                Text(
                                    text = p.lastActionLabel,
                                    fontSize = 10.sp,
                                    color = if (hasPassed) FluxCoral else TextSecondary
                                )
                            }
                        }
                    }
                }

                // Emerald Felt Table Center
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(PokerRailWood)
                        .padding(7.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.radialGradient(listOf(PokerFeltCenter, PokerFeltEdge)))
                        .padding(14.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when {
                                    state.mustPlayThreeDiamonds -> "WAJIB 3♦ AWAL"
                                    state.currentCombo == null -> "JALAN BEBAS"
                                    else -> state.currentCombo!!.label
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFEF08A)
                            )
                            if (state.discardedHiddenCard != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    PlayingCardView(isFaceDown = true, card = null, width = 22.dp, height = 32.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "1 dibuang tertutup",
                                        fontSize = 10.sp,
                                        color = Color(0xFFD1FAE5)
                                    )
                                }
                            }
                        }

                        if (state.currentCombo != null) {
                            val ownerName = state.lastPlayByIndex?.let { state.players.getOrNull(it)?.name }.orEmpty()
                            Text(
                                text = "Dimainkan oleh $ownerName:",
                                fontSize = 11.sp,
                                color = Color(0xFFE2F5EA)
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                state.currentCombo!!.cards.forEach { card ->
                                    PlayingCardView(card = card, highlightWin = true, width = 52.dp, height = 74.dp)
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(78.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (state.mustPlayThreeDiamonds) {
                                        "Meja Kosong • Keluarkan kombinasi dengan 3♦ (Wajik)"
                                    } else {
                                        "Meja Kosong • Bebas mulai kombinasi apa saja!"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFE2F5EA),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                )
                            }
                        }

                        Text(
                            text = state.lastActionLog,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE2F5EA),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Game Over Podium OR Handoff OR Active Player Hand & Controls
                if (isGameOver) {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp),
                        accentColor = FluxAmber
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = FluxAmber, modifier = Modifier.size(46.dp))
                            Text(
                                text = "Hasil Akhir Capsa Banting",
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary
                            )
                            state.finishOrder.forEachIndexed { pos, pIdx ->
                                val pl = state.players[pIdx]
                                val medalColor = when (pos) {
                                    0 -> FluxAmber
                                    1 -> FluxCyan
                                    2 -> FluxMint
                                    else -> TextSecondary
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(medalColor.copy(alpha = 0.14f))
                                        .border(1.dp, medalColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Juara ${pos + 1}", fontWeight = FontWeight.ExtraBold, color = medalColor)
                                    Text(pl.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(
                                        text = if (pl.hand.isEmpty()) "Habis!" else "Sisa ${pl.hand.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = medalColor
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                LiquidGlassButton(
                                    text = "Main Lagi",
                                    onClick = {
                                        audioEngine.play(SoundEffect.GAME_START)
                                        selectedCards = emptyList()
                                        state = PokerEngine.startNewGame(
                                            playerConfigs = playerConfigs,
                                            roundNumber = state.roundNumber + 1
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    testTag = "capsa_play_again_button"
                                )
                                LiquidGlassSecondaryButton(
                                    text = "Keluar",
                                    onClick = onExitGame,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                } else if (state.waitingForHandoff) {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp),
                        accentColor = FluxPurple
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Visibility, contentDescription = null, tint = FluxCyan, modifier = Modifier.size(38.dp))
                            Text(
                                text = "Serahkan Perangkat ke ${state.currentPlayer.name}",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Kartu disembunyikan agar lawan tidak mengintip tangan Anda.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            LiquidGlassButton(
                                text = "Lihat Kartu Saya (${state.currentPlayer.hand.size})",
                                onClick = { state = state.copy(waitingForHandoff = false) },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "capsa_reveal_hand_button"
                            )
                        }
                    }
                } else if (state.currentPlayer.isBot) {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp),
                        accentColor = FluxCyan
                    ) {
                        Text(
                            text = "${state.currentPlayer.name} sedang memikirkan kombinasi...",
                            style = MaterialTheme.typography.titleMedium,
                            color = FluxCyan,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp)
                        )
                    }
                } else {
                    // Human Turn Hand + Selection + Action Controls
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp),
                        accentColor = FluxMint
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Kartu ${state.currentPlayer.name} (${state.currentPlayer.hand.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = FluxMint,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "3 < … < A < 2 | ♦ < ♣ < ♥ < ♠",
                                    fontSize = 10.sp,
                                    color = TextSecondary
                                )
                            }

                            // Selected Combo Feedback Pill
                            val statusColor = when {
                                selectedCards.isEmpty() -> TextSecondary
                                previewError == null -> FluxMint
                                else -> FluxCoral
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(statusColor.copy(alpha = 0.14f))
                                    .border(1.dp, statusColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when {
                                        selectedCards.isEmpty() && state.mustPlayThreeDiamonds ->
                                            "Ketuk kartu untuk menyusun kombinasi yang memuat 3♦"
                                        selectedCards.isEmpty() ->
                                            "Ketuk 1–5 kartu di tangan Anda untuk memilih kombinasi"
                                        previewError == null && previewCombo != null ->
                                            "Siap Main: ${previewCombo.label}"
                                        else -> previewError ?: "Kombinasi belum sah"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = statusColor,
                                    textAlign = TextAlign.Center
                                )
                            }

                            // Selectable Hand Cards (sorted 3..2 and Wajik..Sekop)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                state.currentPlayer.hand.forEach { card ->
                                    val isSel = card in selectedCards
                                    PlayingCardView(
                                        card = card,
                                        isSelected = isSel,
                                        width = 48.dp,
                                        height = 70.dp,
                                        modifier = Modifier.clickable {
                                            audioEngine.play(SoundEffect.UI_CLICK)
                                            selectedCards = if (isSel) {
                                                selectedCards - card
                                            } else if (selectedCards.size < 5) {
                                                (selectedCards + card).sorted()
                                            } else {
                                                selectedCards
                                            }
                                        }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LiquidGlassButton(
                                    text = "MAIN",
                                    enabled = selectedCards.isNotEmpty() && previewError == null,
                                    onClick = {
                                        audioEngine.play(SoundEffect.CARD_PLAY)
                                        val next = PokerEngine.playCards(state, selectedCards)
                                        selectedCards = emptyList()
                                        state = next
                                        if (next.street == PokerStreet.GAME_OVER) {
                                            audioEngine.play(SoundEffect.VICTORY)
                                        }
                                    },
                                    accentStart = FluxMint,
                                    accentEnd = FluxCyan,
                                    leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                                    modifier = Modifier.weight(1.3f),
                                    testTag = "capsa_play_button"
                                )
                                LiquidGlassSecondaryButton(
                                    text = "PASS",
                                    enabled = !state.isFreeLead && !state.mustPlayThreeDiamonds,
                                    onClick = {
                                        audioEngine.play(SoundEffect.UI_CLICK)
                                        selectedCards = emptyList()
                                        state = PokerEngine.passTurn(state)
                                    },
                                    accentColor = FluxCoral,
                                    leadingIcon = { Icon(Icons.Rounded.SkipNext, contentDescription = null) },
                                    modifier = Modifier.weight(1f),
                                    testTag = "capsa_pass_button"
                                )
                            }
                            if (selectedCards.isNotEmpty()) {
                                TextButton(
                                    onClick = { selectedCards = emptyList() },
                                    modifier = Modifier.testTag("capsa_clear_selection")
                                ) {
                                    Icon(Icons.Rounded.ClearAll, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Batal Pilih (${selectedCards.size})", color = TextSecondary)
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            containerColor = GlassFillElevated,
            title = { Text("Keluar dari Capsa Banting?", color = TextPrimary) },
            text = { Text("Putaran saat ini akan berakhir.", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showExitConfirm = false
                    audioEngine.play(SoundEffect.GAME_END)
                    onExitGame()
                }) { Text("Keluar", color = FluxCoral) }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) { Text("Batal", color = FluxCyan) }
            }
        )
    }
}
