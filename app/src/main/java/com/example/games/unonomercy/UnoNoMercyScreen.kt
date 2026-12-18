package com.example.games.unonomercy

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Warning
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audio.FluxAudioEngine
import com.example.audio.SoundEffect
import com.example.games.uno.OriginalPartyCard
import com.example.games.uno.PartyCardColor
import com.example.games.uno.WildColorPickerDialog
import com.example.ui.theme.FluxAmber
import com.example.ui.theme.FluxCoral
import com.example.ui.theme.FluxCyan
import com.example.ui.theme.FluxMint
import com.example.ui.theme.FluxPink
import com.example.ui.theme.FluxPurple
import com.example.ui.theme.GlassFillElevated
import com.example.ui.theme.LiquidGlassBackdrop
import com.example.ui.theme.LiquidGlassButton
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassSecondaryButton
import com.example.ui.theme.LiquidGlassTopBar
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun UnoNoMercyGameScreen(
    playerConfigs: List<Pair<String, Boolean>>,
    config: NoMercyConfig,
    isMuted: Boolean,
    audioEngine: FluxAudioEngine,
    onToggleMute: () -> Unit,
    onOpenHelp: () -> Unit,
    onExitGame: () -> Unit
) {
    var state by remember { mutableStateOf(UnoNoMercyEngine.startNewGame(playerConfigs, config)) }
    var selectedCardId by remember { mutableStateOf<Int?>(null) }
    var showExitConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(state.currentPlayerIndex, state.waitingForHandoff) {
        selectedCardId = null
    }

    BackHandler {
        if (state.winnerIndex == null) showExitConfirm = true else onExitGame()
    }

    fun playNoMercySfx(prev: UnoNoMercyState, next: UnoNoMercyState) {
        when {
            next.winnerIndex != null -> audioEngine.play(SoundEffect.VICTORY)
            next.lastEliminatedName != null && next.lastEliminatedName != prev.lastEliminatedName ->
                audioEngine.play(SoundEffect.PLAYER_ELIMINATED)
            next.pendingPenalty > prev.pendingPenalty -> audioEngine.play(SoundEffect.CARD_PENALTY)
            next.topCard.isWild() && next.topCard.id != prev.topCard.id -> audioEngine.play(SoundEffect.CARD_WILD)
            next.topCard.id != prev.topCard.id -> audioEngine.play(SoundEffect.CARD_ACTION)
            else -> audioEngine.play(SoundEffect.CARD_DRAW)
        }
    }

    LaunchedEffect(state.currentPlayerIndex, state.winnerIndex, state.waitingForHandoff) {
        if (state.winnerIndex == null && !state.waitingForHandoff && state.currentPlayer.isBot) {
            delay(760L)
            val prev = state
            val next = UnoNoMercyEngine.chooseBotAction(prev)
            playNoMercySfx(prev, next)
            state = next
        }
    }

    LiquidGlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            LiquidGlassTopBar(
                title = "UNO No Mercy",
                subtitle = "Batas Eliminasi: ${config.mercyLimit} Kartu • ${if (state.direction > 0) "↻" else "↺"}",
                onBack = { if (state.winnerIndex == null) showExitConfirm = true else onExitGame() },
                isMuted = isMuted,
                onToggleMute = onToggleMute,
                onHelp = onOpenHelp
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (state.pendingPenalty > 0) {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp),
                        accentColor = FluxCoral
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = FluxCoral)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Penalti Tumpukan Aktif: +${state.pendingPenalty} kartu! Mainkan ≥+${state.pendingMinDrawPower} atau Ambil Penalti.",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.players.indices.toList()) { idx ->
                        val p = state.players[idx]
                        val isTurn = idx == state.currentPlayerIndex && state.winnerIndex == null
                        val nearLimit = !p.isEliminated && p.hand.size >= config.mercyLimit - 5
                        LiquidGlassCard(
                            shape = RoundedCornerShape(16.dp),
                            accentColor = when {
                                p.isEliminated -> TextMuted
                                nearLimit -> FluxCoral
                                isTurn -> FluxPink
                                else -> FluxPurple
                            }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = p.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (p.isEliminated) TextMuted else if (isTurn) FluxCyan else TextPrimary
                                )
                                Text(
                                    text = if (p.isEliminated) "ELIMINASI" else "${p.hand.size}/${config.mercyLimit}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = when {
                                        p.isEliminated -> FluxCoral
                                        nearLimit -> FluxAmber
                                        else -> TextSecondary
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                                if (!p.isEliminated && p.hand.size == 1) {
                                    Text(
                                        text = if (p.calledUno) "UNO!" else "SISA 1!",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FluxAmber,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp),
                    accentColor = state.activeColor.color
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                OriginalPartyCard(
                                    cornerLabel = "",
                                    centerLabel = "",
                                    cardColor = PartyCardColor.WILD,
                                    isBack = true,
                                    playable = !state.currentPlayer.isBot && !state.waitingForHandoff && state.winnerIndex == null,
                                    onClick = {
                                        val prev = state
                                        val next = UnoNoMercyEngine.drawOrAcceptPenalty(prev)
                                        playNoMercySfx(prev, next)
                                        selectedCardId = null
                                        state = next
                                    },
                                    testTag = "nomercy_draw_pile"
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Tumpukan Ambil", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                OriginalPartyCard(
                                    cornerLabel = state.topCard.value.shortLabel,
                                    centerLabel = state.topCard.value.shortLabel,
                                    subLabel = state.topCard.value.label.takeIf { it.length > 2 },
                                    cardColor = if (state.topCard.isWild()) state.activeColor else state.topCard.color,
                                    width = 88.dp,
                                    height = 128.dp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(state.activeColor.color)
                                            .border(1.dp, Color.White, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Warna: ${state.activeColor.displayName}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = state.lastActionLog,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val winnerIdx = state.winnerIndex
                if (winnerIdx != null) {
                    val winner = state.players[winnerIdx]
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp),
                        accentColor = FluxMint
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = FluxAmber, modifier = Modifier.size(44.dp))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("${winner.name} Menang!", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                LiquidGlassButton(
                                    text = "Main Lagi",
                                    onClick = {
                                        audioEngine.play(SoundEffect.GAME_START)
                                        selectedCardId = null
                                        state = UnoNoMercyEngine.startNewGame(playerConfigs, config)
                                    },
                                    modifier = Modifier.weight(1f)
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
                            .widthIn(max = 560.dp),
                        accentColor = FluxPink
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Giliran Pemain Berikutnya", style = MaterialTheme.typography.labelLarge, color = FluxCyan)
                            Text(state.currentPlayer.name, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Serahkan perangkat ke ${state.currentPlayer.name} sebelum membuka kartu.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            LiquidGlassButton(
                                text = "Lihat Kartu Saya",
                                onClick = {
                                    audioEngine.play(SoundEffect.UI_CLICK)
                                    state = state.copy(waitingForHandoff = false)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                leadingIcon = { Icon(Icons.Rounded.Visibility, contentDescription = null) }
                            )
                        }
                    }
                } else if (state.currentPlayer.isBot) {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp),
                        accentColor = FluxPurple
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                            Text("${state.currentPlayer.name} sedang menghitung langkah...", style = MaterialTheme.typography.titleMedium, color = TextSecondary)
                        }
                    }
                } else {
                    val current = state.currentPlayer
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Kartu ${current.name} (${current.hand.size}/${config.mercyLimit})",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Wajib tekan UNO! saat sisa 1 kartu (lupa = +2).",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        if (current.hand.size <= 2 && !current.calledUno) {
                            Spacer(modifier = Modifier.width(8.dp))
                            LiquidGlassButton(
                                text = "UNO!",
                                onClick = {
                                    audioEngine.play(SoundEffect.UNO_CALL)
                                    state = UnoNoMercyEngine.callUno(state)
                                },
                                accentStart = FluxCoral,
                                accentEnd = FluxPink,
                                leadingIcon = { Icon(Icons.Rounded.Campaign, contentDescription = null) },
                                testTag = "nomercy_call_button"
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 18.dp)
                    ) {
                        items(state.currentPlayer.hand, key = { it.id }) { card ->
                            val playable = UnoNoMercyEngine.canPlayCard(state, card)
                            val isSelected = selectedCardId == card.id
                            OriginalPartyCard(
                                cornerLabel = card.value.shortLabel,
                                centerLabel = card.value.shortLabel,
                                subLabel = card.value.label.takeIf { it.length > 2 },
                                cardColor = card.color,
                                playable = playable,
                                isSelected = isSelected,
                                onClick = {
                                    if (playable) {
                                        selectedCardId = if (isSelected) null else card.id
                                        audioEngine.play(SoundEffect.UI_CLICK)
                                    }
                                },
                                testTag = "nomercy_card_${card.id}"
                            )
                        }
                    }

                    val selectedCard = state.currentPlayer.hand.firstOrNull { it.id == selectedCardId }
                    val canPlaySelected = selectedCard != null && UnoNoMercyEngine.canPlayCard(state, selectedCard)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiquidGlassButton(
                            text = if (canPlaySelected) "Mainkan Kartu" else "Pilih Kartu",
                            onClick = {
                                if (canPlaySelected && selectedCard != null) {
                                    val prev = state
                                    val next = UnoNoMercyEngine.playCard(prev, selectedCard.id)
                                    playNoMercySfx(prev, next)
                                    selectedCardId = null
                                    state = next
                                }
                            },
                            enabled = canPlaySelected,
                            accentStart = FluxPink,
                            accentEnd = FluxPurple,
                            modifier = Modifier.weight(1.25f),
                            leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                            testTag = "nomercy_play_selected"
                        )
                        LiquidGlassSecondaryButton(
                            text = if (state.pendingPenalty > 0) "Ambil +${state.pendingPenalty}" else "Ambil Kartu",
                            onClick = {
                                val prev = state
                                val next = UnoNoMercyEngine.drawOrAcceptPenalty(prev)
                                playNoMercySfx(prev, next)
                                selectedCardId = null
                                state = next
                            },
                            accentColor = if (state.pendingPenalty > 0) FluxCoral else FluxAmber,
                            modifier = Modifier.weight(1f),
                            leadingIcon = { Icon(Icons.Rounded.AddCard, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            testTag = "nomercy_draw_button"
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (state.waitingForColorChoice) {
        WildColorPickerDialog(
            colors = UnoNoMercyEngine.colors,
            onSelect = { color ->
                audioEngine.play(SoundEffect.CARD_WILD)
                val prev = state
                val next = UnoNoMercyEngine.selectWildColor(prev, color)
                playNoMercySfx(prev, next)
                selectedCardId = null
                state = next
            }
        )
    }

    if (state.waitingForSwapTarget) {
        val targets = state.players.indices.filter {
            it != state.currentPlayerIndex && !state.players[it].isEliminated
        }
        AlertDialog(
            onDismissRequest = {},
            containerColor = GlassFillElevated,
            title = { Text("Tukar Tangan dengan Siapa?", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    targets.forEach { idx ->
                        val p = state.players[idx]
                        LiquidGlassSecondaryButton(
                            text = "${p.name} (${p.hand.size} kartu)",
                            onClick = {
                                audioEngine.play(SoundEffect.CARD_ACTION)
                                state = UnoNoMercyEngine.selectSwapTarget(state, idx)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {}
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            containerColor = GlassFillElevated,
            title = { Text("Keluar dari UNO No Mercy?", color = TextPrimary) },
            text = { Text("Progres kartu ronde ini akan hilang.", color = TextSecondary) },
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
