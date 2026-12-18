package com.example.games.wordguess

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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.FluxAudioEngine
import com.example.audio.SoundEffect
import com.example.data.WordDifficulty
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
import com.example.ui.theme.LiquidGlassSecondaryButton
import com.example.ui.theme.LiquidGlassTopBar
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VisualTimerBar
import kotlinx.coroutines.delay

@Composable
fun WordGuessGameScreen(
    playerNames: List<String>,
    difficulty: WordDifficulty,
    category: WordChainCategory = WordChainCategory.RANDOM,
    isMuted: Boolean,
    audioEngine: FluxAudioEngine,
    onToggleMute: () -> Unit,
    onOpenHelp: () -> Unit,
    onExitGame: () -> Unit
) {
    var state by remember {
        mutableStateOf(
            WordGuessEngine.createInitialState(
                playerNames = playerNames,
                difficulty = difficulty,
                totalRounds = (playerNames.size * 2).coerceAtLeast(4),
                category = category
            )
        )
    }
    var showExitConfirm by remember { mutableStateOf(false) }

    BackHandler {
        if (state.phase != WordPhase.FINAL_RESULTS) showExitConfirm = true else onExitGame()
    }

    // Countdown timer during ACTIVE_TURN
    LaunchedEffect(state.phase, state.currentRound, state.currentPlayerIndex, state.chain.size) {
        if (state.phase == WordPhase.ACTIVE_TURN) {
            while (state.phase == WordPhase.ACTIVE_TURN && state.remainingSeconds > 0) {
                delay(1000L)
                if (state.phase != WordPhase.ACTIVE_TURN) break
                val nextSec = state.remainingSeconds - 1
                if (nextSec in 1..5) audioEngine.play(SoundEffect.TIMER_WARN)
                if (nextSec <= 0) {
                    audioEngine.play(SoundEffect.TIME_UP)
                    state = WordGuessEngine.handlePassOrTimeout(
                        state.copy(remainingSeconds = 0),
                        reason = "kehabisan waktu"
                    )
                } else {
                    state = state.copy(remainingSeconds = nextSec)
                }
            }
        }
    }

    LiquidGlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            LiquidGlassTopBar(
                title = "Tebak Kata",
                subtitle = "${state.activeCategory.label} • Ronde ${state.currentRound}/${state.totalRounds}",
                onBack = {
                    if (state.phase != WordPhase.FINAL_RESULTS) showExitConfirm = true else onExitGame()
                },
                isMuted = isMuted,
                onToggleMute = onToggleMute,
                onHelp = onOpenHelp
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (state.phase) {
                    WordPhase.ACTIVE_TURN -> {
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 560.dp),
                            accentColor = FluxMint
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                VisualTimerBar(
                                    remainingSeconds = state.remainingSeconds,
                                    totalSeconds = state.difficulty.seconds
                                )
                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = "Giliran: ${state.currentPlayer.name}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = FluxCyan
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                // Mandatory Category Badge
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50.dp))
                                        .background(FluxMint.copy(alpha = 0.22f))
                                        .border(1.2.dp, FluxMint.copy(alpha = 0.8f), RoundedCornerShape(50.dp))
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "KATEGORI WAJIB: ${state.activeCategory.label.uppercase()}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = FluxMint
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (state.chain.isEmpty()) {
                                        "Huruf acak (${state.activeCategory.label}):"
                                    } else {
                                        "Sambung huruf terakhir dari '${state.chain.last().word}':"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                // Big Required Letter Badge
                                Box(
                                    modifier = Modifier
                                        .size(88.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(listOf(FluxMint, FluxCyan, FluxBlue))
                                        )
                                        .border(2.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = state.requiredLetter.toString(),
                                        fontSize = 42.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Word Chain History
                                if (state.chain.isNotEmpty()) {
                                    Text(
                                        text = "Rantai Kata (${state.chain.size}):",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextSecondary,
                                        modifier = Modifier.align(Alignment.Start)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LazyRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        contentPadding = PaddingValues(end = 6.dp)
                                    ) {
                                        items(state.chain) { item ->
                                            LiquidGlassCard(
                                                shape = RoundedCornerShape(14.dp),
                                                accentColor = FluxPurple
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text(
                                                        text = item.playerName,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextSecondary
                                                    )
                                                    val styled = buildAnnotatedString {
                                                        if (item.word.length > 1) {
                                                            append(item.word.dropLast(1))
                                                        }
                                                        withStyle(SpanStyle(color = FluxAmber, fontWeight = FontWeight.ExtraBold)) {
                                                            append(item.word.last())
                                                        }
                                                    }
                                                    Text(
                                                        text = styled,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = TextPrimary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                }

                                OutlinedTextField(
                                    value = state.guessInput,
                                    onValueChange = {
                                        state = state.copy(guessInput = it, errorMessage = null, pendingOverrideWord = null)
                                    },
                                    label = { Text("${state.activeCategory.label} awalan '${state.requiredLetter}'...") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("word_chain_input"),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = FluxCyan,
                                        unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f),
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary,
                                        focusedLabelColor = FluxCyan,
                                        unfocusedLabelColor = TextSecondary
                                    )
                                )

                                if (state.errorMessage != null) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = state.errorMessage!!,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = FluxCoral,
                                        textAlign = TextAlign.Center
                                    )
                                    if (state.pendingOverrideWord != null) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        LiquidGlassSecondaryButton(
                                            text = "Terima (Valid)",
                                            onClick = {
                                                val next = WordGuessEngine.submitWord(
                                                    state,
                                                    state.guessInput,
                                                    bypassCategoryDict = true
                                                )
                                                if (next.errorMessage == null) {
                                                    audioEngine.play(SoundEffect.CORRECT_ANSWER)
                                                }
                                                state = next
                                            },
                                            accentColor = FluxMint,
                                            modifier = Modifier.fillMaxWidth(),
                                            testTag = "word_override_valid_button"
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    LiquidGlassButton(
                                        text = "Jawab",
                                        onClick = {
                                            val next = WordGuessEngine.submitWord(state, state.guessInput)
                                            if (next.errorMessage == null) {
                                                audioEngine.play(SoundEffect.CORRECT_ANSWER)
                                            } else {
                                                audioEngine.play(SoundEffect.CARD_PENALTY)
                                            }
                                            state = next
                                        },
                                        accentStart = FluxMint,
                                        accentEnd = FluxCyan,
                                        modifier = Modifier.weight(1.4f),
                                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null) },
                                        testTag = "word_submit_button"
                                    )
                                    LiquidGlassSecondaryButton(
                                        text = "Menyerah",
                                        onClick = {
                                            audioEngine.play(SoundEffect.TIME_UP)
                                            state = WordGuessEngine.handlePassOrTimeout(state, "menyerah")
                                        },
                                        accentColor = FluxCoral,
                                        modifier = Modifier.weight(1f),
                                        leadingIcon = { Icon(Icons.Rounded.SkipNext, contentDescription = null) },
                                        testTag = "word_give_up"
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        ScoreboardPanel(state.players)
                    }

                    WordPhase.ROUND_RESULT -> {
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 560.dp),
                            accentColor = FluxAmber
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Ronde ${state.currentRound} Selesai!",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = FluxAmber
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = state.lastEliminatedOrPassed ?: "",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Total rantai kata: ${state.chain.size} kata (Huruf awal '${state.startingLetter}')",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                ScoreboardPanel(state.players)
                                Spacer(modifier = Modifier.height(16.dp))
                                LiquidGlassButton(
                                    text = if (state.currentRound >= state.totalRounds) "Lihat Pemenang" else "Ronde Berikutnya (Huruf Acak Baru)",
                                    onClick = {
                                        val next = WordGuessEngine.advanceToNextRound(state)
                                        if (next.phase == WordPhase.FINAL_RESULTS) {
                                            audioEngine.play(SoundEffect.VICTORY)
                                        } else {
                                            audioEngine.play(SoundEffect.TURN_START)
                                        }
                                        state = next
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "word_next_round"
                                )
                            }
                        }
                    }

                    WordPhase.FINAL_RESULTS -> {
                        val ranked = state.players.sortedByDescending { it.score }
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 560.dp),
                            accentColor = FluxAmber
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = FluxAmber,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Juara Tebak Kata: ${ranked.first().name}!",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                ScoreboardPanel(ranked)
                                Spacer(modifier = Modifier.height(18.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    LiquidGlassButton(
                                        text = "Main Lagi",
                                        onClick = {
                                            audioEngine.play(SoundEffect.GAME_START)
                                            state = WordGuessEngine.createInitialState(
                                                playerNames = playerNames,
                                                difficulty = difficulty,
                                                totalRounds = (playerNames.size * 2).coerceAtLeast(4),
                                                category = category
                                            )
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
                    }
                }
            }
        }
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            containerColor = GlassFillElevated,
            title = { Text("Keluar dari Tebak Kata?", color = TextPrimary) },
            text = { Text("Skor permainan saat ini akan hilang.", color = TextSecondary) },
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

@Composable
private fun ScoreboardPanel(players: List<WordPlayerScore>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        players.forEachIndexed { idx, p ->
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = if (idx == 0) FluxAmber else FluxPurple
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${idx + 1}. ${p.name}",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "${p.score} poin",
                        style = MaterialTheme.typography.labelMedium,
                        color = FluxCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
