package com.example.games.unoflip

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
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import com.example.ui.theme.FluxPink
import com.example.audio.FluxAudioEngine
import com.example.audio.SoundEffect
import com.example.games.uno.OriginalPartyCard
import com.example.games.uno.PartyCardColor
import com.example.games.uno.WildColorPickerDialog
import com.example.ui.theme.DarkFlipPink
import com.example.ui.theme.DarkFlipTeal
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
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun UnoFlipGameScreen(
    playerConfigs: List<Pair<String, Boolean>>,
    isMuted: Boolean,
    audioEngine: FluxAudioEngine,
    onToggleMute: () -> Unit,
    onOpenHelp: () -> Unit,
    onExitGame: () -> Unit
) {
    var state by remember { mutableStateOf(UnoFlipEngine.startNewGame(playerConfigs)) }
    var selectedCardId by remember { mutableStateOf<Int?>(null) }
    var showExitConfirm by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { audioEngine.setDarkFlipMood(false) }
    }

    LaunchedEffect(state.isDarkSide) {
        audioEngine.setDarkFlipMood(state.isDarkSide)
    }

    LaunchedEffect(state.currentPlayerIndex, state.waitingForHandoff, state.flipAnimationCount) {
        selectedCardId = null
    }

    BackHandler {
        if (state.winnerIndex == null) showExitConfirm = true else onExitGame()
    }

    fun playFlipSfx(prev: UnoFlipState, next: UnoFlipState) {
        when {
            next.winnerIndex != null -> audioEngine.play(SoundEffect.VICTORY)
            next.isDarkSide != prev.isDarkSide -> audioEngine.play(
                if (next.isDarkSide) SoundEffect.FLIP_TO_DARK else SoundEffect.FLIP_TO_LIGHT
            )
            next.topCard.activeFace(next.isDarkSide).isWild() && next.topCard.id != prev.topCard.id ->
                audioEngine.play(SoundEffect.CARD_WILD)
            next.topCard.id != prev.topCard.id -> audioEngine.play(SoundEffect.CARD_PLAY)
            else -> audioEngine.play(SoundEffect.CARD_DRAW)
        }
    }

    LaunchedEffect(state.currentPlayerIndex, state.winnerIndex, state.waitingForHandoff, state.flipAnimationCount) {
        if (state.winnerIndex == null && !state.waitingForHandoff && state.currentPlayer.isBot) {
            delay(740L)
            val prev = state
            val next = UnoFlipEngine.chooseBotAction(prev)
            playFlipSfx(prev, next)
            state = next
        }
    }

    LiquidGlassBackdrop(darkFlipShift = state.isDarkSide) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            LiquidGlassTopBar(
                title = "UNO Flip",
                subtitle = if (state.isDarkSide) "Sisi Gelap Aktif • Penalti Tinggi" else "Sisi Terang Aktif",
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
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp),
                    accentColor = if (state.isDarkSide) DarkFlipPink else FluxCyan
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Flip,
                                contentDescription = null,
                                tint = if (state.isDarkSide) DarkFlipPink else FluxCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (state.isDarkSide) "SISI GELAP (Dark Side)" else "SISI TERANG (Light Side)",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = if (state.direction > 0) "↻" else "↺",
                            style = MaterialTheme.typography.titleLarge,
                            color = if (state.isDarkSide) DarkFlipTeal else FluxCyan
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.players.indices.toList()) { idx ->
                        val p = state.players[idx]
                        val isTurn = idx == state.currentPlayerIndex && state.winnerIndex == null
                        LiquidGlassCard(
                            shape = RoundedCornerShape(16.dp),
                            accentColor = if (isTurn) (if (state.isDarkSide) DarkFlipPink else FluxCyan) else FluxPurple
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(p.name, style = MaterialTheme.typography.labelLarge, color = if (isTurn) FluxCyan else TextPrimary)
                                Text("${p.hand.size} kartu", style = MaterialTheme.typography.labelMedium, color = if (p.hand.size == 1) FluxCoral else TextSecondary)
                                if (p.hand.size == 1) {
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

                val topFace = state.topCard.activeFace(state.isDarkSide)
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
                                        val next = UnoFlipEngine.drawAction(prev)
                                        playFlipSfx(prev, next)
                                        selectedCardId = null
                                        state = next
                                    },
                                    testTag = "uno_flip_draw_pile"
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Tumpukan Ambil", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                OriginalPartyCard(
                                    cornerLabel = topFace.value.shortLabel,
                                    centerLabel = topFace.value.shortLabel,
                                    subLabel = topFace.value.label.takeIf { it.length > 2 },
                                    cardColor = if (topFace.isWild()) state.activeColor else topFace.color,
                                    isDarkStyle = state.isDarkSide,
                                    flipRotationY = if (state.flipAnimationCount % 2 == 1) 360f else 0f,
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
                                        state = UnoFlipEngine.startNewGame(playerConfigs)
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
                        accentColor = DarkFlipPink
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Giliran Pemain Berikutnya", style = MaterialTheme.typography.labelLarge, color = FluxCyan)
                            Text(state.currentPlayer.name, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Serahkan perangkat ke ${state.currentPlayer.name} agar sisi kartu tetap rahasia.",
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
                            Text("${state.currentPlayer.name} sedang bermain...", style = MaterialTheme.typography.titleMedium, color = TextSecondary)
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
                                text = "Kartu ${current.name} (${if (state.isDarkSide) "Sisi Gelap" else "Sisi Terang"})",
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
                                    state = UnoFlipEngine.callUno(state)
                                },
                                accentStart = FluxCoral,
                                accentEnd = FluxPink,
                                leadingIcon = { Icon(Icons.Rounded.Campaign, contentDescription = null) },
                                testTag = "uno_flip_call_button"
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
                            val face = card.activeFace(state.isDarkSide)
                            val oppositeFace = card.activeFace(!state.isDarkSide)
                            val playable = UnoFlipEngine.canPlayCard(state, card)
                            val isSelected = selectedCardId == card.id
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                OriginalPartyCard(
                                    cornerLabel = face.value.shortLabel,
                                    centerLabel = face.value.shortLabel,
                                    subLabel = face.value.label.takeIf { it.length > 2 },
                                    cardColor = face.color,
                                    isDarkStyle = state.isDarkSide,
                                    playable = playable,
                                    isSelected = isSelected,
                                    flipRotationY = if (state.flipAnimationCount % 2 == 1) 360f else 0f,
                                    onClick = {
                                        if (playable) {
                                            selectedCardId = if (isSelected) null else card.id
                                            audioEngine.play(SoundEffect.UI_CLICK)
                                        }
                                    },
                                    testTag = "uno_flip_card_${card.id}"
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "Balik: ${oppositeFace.value.shortLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    val selectedCard = state.currentPlayer.hand.firstOrNull { it.id == selectedCardId }
                    val canPlaySelected = selectedCard != null && UnoFlipEngine.canPlayCard(state, selectedCard)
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
                                    val next = UnoFlipEngine.playCard(prev, selectedCard.id)
                                    playFlipSfx(prev, next)
                                    selectedCardId = null
                                    state = next
                                }
                            },
                            enabled = canPlaySelected,
                            accentStart = if (state.isDarkSide) DarkFlipPink else FluxMint,
                            accentEnd = if (state.isDarkSide) DarkFlipTeal else FluxCyan,
                            modifier = Modifier.weight(1.25f),
                            leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                            testTag = "uno_flip_play_selected"
                        )
                        LiquidGlassSecondaryButton(
                            text = "Ambil Kartu",
                            onClick = {
                                val prev = state
                                val next = UnoFlipEngine.drawAction(prev)
                                playFlipSfx(prev, next)
                                selectedCardId = null
                                state = next
                            },
                            accentColor = FluxAmber,
                            modifier = Modifier.weight(1f),
                            leadingIcon = { Icon(Icons.Rounded.AddCard, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            testTag = "uno_flip_draw_button"
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (state.waitingForColorChoice) {
        WildColorPickerDialog(
            title = if (state.isDarkSide) "Pilih Warna Sisi Gelap" else "Pilih Warna Sisi Terang",
            colors = UnoFlipEngine.activePalette(state.isDarkSide),
            onSelect = { color ->
                audioEngine.play(SoundEffect.CARD_WILD)
                val prev = state
                val next = UnoFlipEngine.selectWildColor(prev, color)
                playFlipSfx(prev, next)
                selectedCardId = null
                state = next
            }
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            containerColor = GlassFillElevated,
            title = { Text("Keluar dari UNO Flip?", color = TextPrimary) },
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
