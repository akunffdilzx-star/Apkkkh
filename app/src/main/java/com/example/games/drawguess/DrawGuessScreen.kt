package com.example.games.drawguess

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.material.icons.rounded.AutoFixNormal
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audio.FluxAudioEngine
import com.example.audio.SoundEffect
import com.example.data.PartyWordBank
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
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VisualTimerBar
import kotlinx.coroutines.delay

private val CanvasPaperColor = Color(0xFFF8FAFC)

@Composable
fun DrawGuessGameScreen(
    playerNames: List<String>,
    mode: DrawGuessMode,
    isMuted: Boolean,
    audioEngine: FluxAudioEngine,
    onToggleMute: () -> Unit,
    onOpenHelp: () -> Unit,
    onExitGame: () -> Unit,
    topBarExtraActions: (@Composable RowScope.() -> Unit)? = null
) {
    var state by remember {
        mutableStateOf(DrawGuessEngine.createInitialState(playerNames, mode, totalRounds = 15))
    }
    var activeColor by remember { mutableStateOf(Color(0xFF0F172A)) }
    var isEraserActive by remember { mutableStateOf(false) }
    var activeBrushSize by remember { mutableFloatStateOf(10f) }
    var activeStrokePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var showExitConfirm by remember { mutableStateOf(false) }

    val fullPalette = listOf(
        Color(0xFF0F172A), // Hitam
        Color(0xFF64748B), // Abu-abu
        Color(0xFFEF4444), // Merah
        Color(0xFFF97316), // Oranye
        Color(0xFFEAB308), // Kuning
        Color(0xFF22C55E), // Hijau
        Color(0xFF06B6D4), // Cyan
        Color(0xFF3B82F6), // Biru
        Color(0xFF6366F1), // Indigo
        Color(0xFF8B5CF6), // Ungu
        Color(0xFFEC4899), // Pink
        Color(0xFF92400E)  // Cokelat
    )
    val effectiveStrokeColor = if (isEraserActive) CanvasPaperColor else activeColor

    BackHandler {
        if (state.phase != DrawPhase.FINAL_RESULTS) showExitConfirm = true else onExitGame()
    }

    // 50-second Drawing Timer per player
    LaunchedEffect(state.phase, state.currentRound, state.drawerIndex) {
        if (state.phase == DrawPhase.DRAWING) {
            while (state.phase == DrawPhase.DRAWING && state.drawingSecondsLeft > 0) {
                delay(1000L)
                if (state.phase != DrawPhase.DRAWING) break
                val nextSec = state.drawingSecondsLeft - 1
                if (nextSec in 1..5) audioEngine.play(SoundEffect.TIMER_WARN)
                if (nextSec <= 0) {
                    audioEngine.play(SoundEffect.DRAW_END)
                    state = DrawGuessEngine.finishCurrentPlayerDrawing(state.copy(drawingSecondsLeft = 0))
                } else {
                    state = state.copy(drawingSecondsLeft = nextSec)
                }
            }
        }
    }

    // 40-second Guessing Timer per drawing
    LaunchedEffect(state.phase, state.currentRound, state.guessingDrawingIndex) {
        if (state.phase == DrawPhase.GUESSING) {
            while (state.phase == DrawPhase.GUESSING && state.guessingSecondsLeft > 0) {
                delay(1000L)
                if (state.phase != DrawPhase.GUESSING) break
                val nextSec = state.guessingSecondsLeft - 1
                if (nextSec in 1..5) audioEngine.play(SoundEffect.TIMER_WARN)
                if (nextSec <= 0) {
                    audioEngine.play(SoundEffect.TIME_UP)
                    state = DrawGuessEngine.handleGuessTimeout(state)
                } else {
                    state = state.copy(guessingSecondsLeft = nextSec)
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
                title = "Tebak Gambar",
                subtitle = "Ronde ${state.currentRound}/${state.totalRounds} • ${mode.label}",
                onBack = { if (state.phase != DrawPhase.FINAL_RESULTS) showExitConfirm = true else onExitGame() },
                isMuted = isMuted,
                onToggleMute = onToggleMute,
                onHelp = onOpenHelp,
                extraActions = topBarExtraActions
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (state.phase) {
                    DrawPhase.HANDOFF_TO_PROMPT -> {
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 560.dp),
                            accentColor = FluxPurple
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Pilih Kata (${state.promptPickerIndex + 1}/${state.players.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = FluxPurple
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(state.promptPicker.name, style = MaterialTheme.typography.displaySmall, color = TextPrimary)
                                if (mode == DrawGuessMode.TWO_TEAMS) {
                                    Text(
                                        text = if (state.promptPicker.teamIndex == 0) "Tim Aurora" else "Tim Neon",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (state.promptPicker.teamIndex == 0) FluxCyan else FluxPink
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Semua pemain wajib memilih kata rahasia masing-masing sebelum fase menggambar 50 detik dimulai.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                LiquidGlassButton(
                                    text = "Saya ${state.promptPicker.name}, Pilih Kata",
                                    onClick = {
                                        audioEngine.play(SoundEffect.TURN_START)
                                        state = state.copy(phase = DrawPhase.CHOOSE_PROMPT)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    leadingIcon = { Icon(Icons.Rounded.Visibility, contentDescription = null) },
                                    testTag = "draw_prompt_handoff_confirm"
                                )
                            }
                        }
                    }

                    DrawPhase.CHOOSE_PROMPT -> {
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 560.dp),
                            accentColor = FluxPurple
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Pilih 1 dari 3 Gambar (${state.promptPicker.name})",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Sistem memilih 3 objek acak (hewan, benda, makanan, dll.). Pilih salah satu untuk digambar!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                                state.promptChoices.forEachIndexed { idx, prompt ->
                                    val cat = PartyWordBank.drawCategoryFor(prompt)
                                    LiquidGlassButton(
                                        text = "$prompt  •  $cat",
                                        onClick = {
                                            audioEngine.play(SoundEffect.UI_CLICK)
                                            state = DrawGuessEngine.selectPromptForCurrentPlayer(state, prompt)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        accentStart = if (idx % 2 == 0) FluxBlue else FluxPurple,
                                        accentEnd = FluxCyan,
                                        testTag = "draw_prompt_choice_$idx"
                                    )
                                }
                            }
                        }
                    }

                    DrawPhase.HANDOFF_TO_DRAWER -> {
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 560.dp),
                            accentColor = FluxCyan
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Giliran Menggambar (${state.drawerIndex + 1}/${state.players.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = FluxCyan
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(state.drawer.name, style = MaterialTheme.typography.displaySmall, color = TextPrimary)
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Serahkan perangkat ke ${state.drawer.name}. Anda punya 50 detik untuk menggambar kata pilihan Anda. Fase tebak dimulai setelah semua pemain selesai menggambar!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                LiquidGlassButton(
                                    text = "Mulai Menggambar (50 Detik)",
                                    onClick = {
                                        audioEngine.play(SoundEffect.DRAW_START)
                                        isEraserActive = false
                                        state = DrawGuessEngine.startDrawingForCurrentPlayer(state)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    leadingIcon = { Icon(Icons.Rounded.Brush, contentDescription = null) },
                                    testTag = "draw_handoff_confirm"
                                )
                            }
                        }
                    }

                    DrawPhase.DRAWING -> {
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 560.dp),
                            accentColor = FluxCyan
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                VisualTimerBar(
                                    remainingSeconds = state.drawingSecondsLeft,
                                    totalSeconds = DrawGuessEngine.DRAW_DURATION_SECONDS
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                val targetCat = PartyWordBank.drawCategoryFor(state.currentPromptForDrawer)
                                Text(
                                    text = "${state.drawer.name} • Gambar: ${state.currentPromptForDrawer} ($targetCat)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = FluxAmber
                                )
                                Text(
                                    text = "Jaga layar rahasia! Gambar selesai menunggu semua pemain selesai atau waktu 50 detik habis.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                // Interactive Drawing Canvas
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1.1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(CanvasPaperColor)
                                        .border(2.dp, FluxCyan.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                                        .testTag("draw_canvas")
                                ) {
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .pointerInput(effectiveStrokeColor, activeBrushSize) {
                                                detectTapGestures { offset ->
                                                    val dotStroke = DrawStroke(
                                                        points = listOf(offset, Offset(offset.x + 0.5f, offset.y + 0.5f)),
                                                        color = effectiveStrokeColor,
                                                        strokeWidth = activeBrushSize
                                                    )
                                                    state = state.copy(currentStrokes = state.currentStrokes + dotStroke)
                                                }
                                            }
                                            .pointerInput(effectiveStrokeColor, activeBrushSize) {
                                                detectDragGestures(
                                                    onDragStart = { start ->
                                                        activeStrokePoints = listOf(start)
                                                    },
                                                    onDrag = { change, _ ->
                                                        change.consume()
                                                        activeStrokePoints = activeStrokePoints + change.position
                                                    },
                                                    onDragEnd = {
                                                        if (activeStrokePoints.isNotEmpty()) {
                                                            val s = DrawStroke(activeStrokePoints, effectiveStrokeColor, activeBrushSize)
                                                            state = state.copy(currentStrokes = state.currentStrokes + s)
                                                            activeStrokePoints = emptyList()
                                                        }
                                                    },
                                                    onDragCancel = {
                                                        activeStrokePoints = emptyList()
                                                    }
                                                )
                                            }
                                    ) {
                                        for (stroke in state.currentStrokes) {
                                            drawStrokePath(stroke.points, stroke.color, stroke.strokeWidth)
                                        }
                                        if (activeStrokePoints.isNotEmpty()) {
                                            drawStrokePath(activeStrokePoints, effectiveStrokeColor, activeBrushSize)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Full Color Palette (12 colors scrollable smoothly)
                                Text("Semua Warna", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    fullPalette.forEach { c ->
                                        val selected = !isEraserActive && c == activeColor
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(c)
                                                .border(
                                                    width = if (selected) 3.dp else 1.dp,
                                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.45f),
                                                    shape = CircleShape
                                                )
                                                .clickable {
                                                    activeColor = c
                                                    isEraserActive = false
                                                    audioEngine.play(SoundEffect.UI_CLICK)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = "Warna dipilih",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                // Pen Size Selector + Hapus (Eraser)
                                Text("Ukuran Pen & Alat", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        "Tipis" to 5f,
                                        "Sedang" to 12f,
                                        "Tebal" to 22f,
                                        "Jumbo" to 34f
                                    ).forEach { (label, sizeVal) ->
                                        LiquidGlassChip(
                                            label = label,
                                            selected = activeBrushSize == sizeVal,
                                            onClick = { activeBrushSize = sizeVal },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                // Hapus (Eraser), Undo, Hapus Semua
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    LiquidGlassChip(
                                        label = "Hapus",
                                        selected = isEraserActive,
                                        onClick = {
                                            isEraserActive = !isEraserActive
                                            audioEngine.play(SoundEffect.UI_CLICK)
                                        },
                                        accentColor = FluxPink,
                                        modifier = Modifier.weight(1f)
                                    )
                                    LiquidGlassSecondaryButton(
                                        text = "Undo",
                                        onClick = {
                                            if (state.currentStrokes.isNotEmpty()) {
                                                state = state.copy(currentStrokes = state.currentStrokes.dropLast(1))
                                                audioEngine.play(SoundEffect.UI_CLICK)
                                            }
                                        },
                                        enabled = state.currentStrokes.isNotEmpty(),
                                        modifier = Modifier.weight(1f),
                                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        testTag = "draw_undo_button"
                                    )
                                    LiquidGlassSecondaryButton(
                                        text = "Hapus Semua",
                                        onClick = {
                                            state = state.copy(currentStrokes = emptyList())
                                            audioEngine.play(SoundEffect.UI_CLICK)
                                        },
                                        enabled = state.currentStrokes.isNotEmpty(),
                                        accentColor = FluxCoral,
                                        modifier = Modifier.weight(1.25f),
                                        leadingIcon = { Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        testTag = "draw_clear_button"
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                LiquidGlassButton(
                                    text = "Selesai Gambar",
                                    onClick = {
                                        audioEngine.play(SoundEffect.DRAW_END)
                                        state = DrawGuessEngine.finishCurrentPlayerDrawing(state)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    leadingIcon = { Icon(Icons.Rounded.AutoFixNormal, contentDescription = null) },
                                    testTag = "draw_finish_button"
                                )
                            }
                        }
                    }

                    DrawPhase.WAIT_FOR_ALL_DRAWERS -> {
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
                                Icon(Icons.Rounded.HourglassTop, contentDescription = null, tint = FluxAmber, modifier = Modifier.size(44.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "${state.drawer.name} Selesai Menggambar!",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = TextPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Progres menggambar: ${state.completedDrawings.size} dari ${state.players.size} pemain selesai.\nMenunggu semua pemain selesai menggambar / waktu habis sebelum fase menjawab dimulai.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                LiquidGlassButton(
                                    text = "Lanjut ke Pemain Berikutnya",
                                    onClick = {
                                        audioEngine.play(SoundEffect.UI_CLICK)
                                        state = DrawGuessEngine.proceedToNextDrawer(state)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "draw_wait_next_drawer"
                                )
                            }
                        }
                    }

                    DrawPhase.GUESSING -> {
                        val currentDrawing = state.currentGuessDrawing
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 560.dp),
                            accentColor = FluxPink
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                VisualTimerBar(
                                    remainingSeconds = state.guessingSecondsLeft,
                                    totalSeconds = DrawGuessEngine.GUESS_DURATION_SECONDS
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Fase Jawab (${state.guessingDrawingIndex + 1}/${state.completedDrawings.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = FluxCyan
                                    )
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(FluxPurple.copy(alpha = 0.28f))
                                            .border(1.dp, FluxPurple, RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Pembuat: ${currentDrawing?.drawerName.orEmpty()}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))

                                // Artwork + creator attribution visible during Guessing Phase
                                DrawingPreviewCanvas(strokes = currentDrawing?.strokes.orEmpty())

                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = if (mode == DrawGuessMode.TWO_TEAMS) {
                                        "Pilih Penebak (${currentDrawing?.drawerName} & timnya dilarang menebak):"
                                    } else {
                                        "Pilih Penebak (${currentDrawing?.drawerName} tidak boleh menebak gambar sendiri):"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    state.eligibleGuessers.forEach { (idx, player) ->
                                        LiquidGlassChip(
                                            label = player.name,
                                            selected = state.selectedGuesserIndex == idx,
                                            onClick = { state = state.copy(selectedGuesserIndex = idx) }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = state.guessInput,
                                    onValueChange = { state = state.copy(guessInput = it, errorMessage = null) },
                                    label = { Text("Masukkan Jawaban Tebakan") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("draw_guess_input"),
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
                                    Text(state.errorMessage!!, style = MaterialTheme.typography.bodyMedium, color = FluxCoral)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                LiquidGlassButton(
                                    text = "Kirim Tebakan",
                                    onClick = {
                                        val next = DrawGuessEngine.submitGuess(
                                            state = state,
                                            guesserIndex = state.selectedGuesserIndex,
                                            guess = state.guessInput
                                        )
                                        if (next.phase == DrawPhase.DRAWING_RESULT) {
                                            audioEngine.play(SoundEffect.CORRECT_ANSWER)
                                        } else {
                                            audioEngine.play(SoundEffect.CARD_PENALTY)
                                        }
                                        state = next
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "draw_submit_guess"
                                )
                            }
                        }
                    }

                    DrawPhase.DRAWING_RESULT -> {
                        val drawing = state.currentGuessDrawing
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 560.dp),
                            accentColor = if (state.guessedByPlayerName != null) FluxMint else FluxCoral
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (state.guessedByPlayerName != null) {
                                        "Berhasil Ditebak oleh ${state.guessedByPlayerName}!"
                                    } else {
                                        "Waktu Menebak 40 Detik Habis!"
                                    },
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = if (state.guessedByPlayerName != null) FluxMint else FluxCoral,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Jawaban: ${drawing?.secretPrompt.orEmpty()}", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                Text("Pembuat Gambar: ${drawing?.drawerName.orEmpty()}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                if (state.roundPointsAwarded > 0) {
                                    Text(
                                        text = "+${state.roundPointsAwarded} poin penebak • +${state.roundPointsAwarded / 2} poin pembuat",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = FluxCyan
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                DrawingPreviewCanvas(strokes = drawing?.strokes.orEmpty())
                                Spacer(modifier = Modifier.height(14.dp))
                                val hasMoreDrawings = state.guessingDrawingIndex + 1 < state.completedDrawings.size
                                LiquidGlassButton(
                                    text = if (hasMoreDrawings) {
                                        "Tebak Gambar Berikutnya (${state.guessingDrawingIndex + 2}/${state.completedDrawings.size})"
                                    } else {
                                        "Lihat Skor Ronde ${state.currentRound}"
                                    },
                                    onClick = {
                                        audioEngine.play(SoundEffect.ROUND_RESULT)
                                        state = DrawGuessEngine.advanceAfterDrawingResult(state)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "draw_next_drawing_result"
                                )
                            }
                        }
                    }

                    DrawPhase.ROUND_RESULT -> {
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 560.dp),
                            accentColor = FluxCyan
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Klasemen Ronde ${state.currentRound}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = FluxCyan
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                DrawScoreboard(state.players, state.mode)
                                Spacer(modifier = Modifier.height(14.dp))
                                LiquidGlassButton(
                                    text = if (state.currentRound >= state.totalRounds) "Lihat Klasemen Akhir" else "Lanjut Ronde ${state.currentRound + 1}",
                                    onClick = {
                                        val next = DrawGuessEngine.advanceRound(state)
                                        if (next.phase == DrawPhase.FINAL_RESULTS) {
                                            audioEngine.play(SoundEffect.VICTORY)
                                        } else {
                                            audioEngine.play(SoundEffect.ROUND_RESULT)
                                        }
                                        state = next
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "draw_next_round"
                                )
                            }
                        }
                    }

                    DrawPhase.FINAL_RESULTS -> {
                        val ranked = state.players.sortedByDescending { it.score }
                        val team0Score = state.players.filter { it.teamIndex == 0 }.sumOf { it.score }
                        val team1Score = state.players.filter { it.teamIndex == 1 }.sumOf { it.score }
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
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = FluxAmber, modifier = Modifier.size(46.dp))
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (mode == DrawGuessMode.TWO_TEAMS) {
                                        when {
                                            team0Score > team1Score -> "Tim Aurora Menang! ($team0Score - $team1Score)"
                                            team1Score > team0Score -> "Tim Neon Menang! ($team1Score - $team0Score)"
                                            else -> "Hasil Seri ($team0Score - $team1Score)!"
                                        }
                                    } else {
                                        "Juara Tebak Gambar: ${ranked.first().name}!"
                                    },
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                DrawScoreboard(ranked, state.mode)
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    LiquidGlassButton(
                                        text = "Main Lagi",
                                        onClick = {
                                            audioEngine.play(SoundEffect.GAME_START)
                                            state = DrawGuessEngine.createInitialState(playerNames, mode, 15)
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
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            containerColor = GlassFillElevated,
            title = { Text("Keluar dari Tebak Gambar?", color = TextPrimary) },
            text = { Text("Progres 15 ronde saat ini akan hilang.", color = TextSecondary) },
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
fun DrawingPreviewCanvas(strokes: List<DrawStroke>) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.25f)
            .clip(RoundedCornerShape(16.dp))
            .background(CanvasPaperColor)
            .border(1.5.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            for (s in strokes) {
                drawStrokePath(s.points, s.color, s.strokeWidth)
            }
        }
        if (strokes.isEmpty()) {
            Text(
                text = "(Belum ada goresan)",
                color = Color(0xFF64748B),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStrokePath(
    points: List<Offset>,
    color: Color,
    strokeWidth: Float
) {
    if (points.isEmpty()) return
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (i in 1 until points.size) {
            lineTo(points[i].x, points[i].y)
        }
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

@Composable
private fun DrawScoreboard(players: List<DrawPlayer>, mode: DrawGuessMode) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (mode == DrawGuessMode.TWO_TEAMS) {
            val aurora = players.filter { it.teamIndex == 0 }.sumOf { it.score }
            val neon = players.filter { it.teamIndex == 1 }.sumOf { it.score }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassCard(modifier = Modifier.weight(1f), accentColor = FluxCyan) {
                    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Tim Aurora", style = MaterialTheme.typography.labelLarge, color = FluxCyan)
                        Text("$aurora pts", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                }
                LiquidGlassCard(modifier = Modifier.weight(1f), accentColor = FluxPink) {
                    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Tim Neon", style = MaterialTheme.typography.labelLarge, color = FluxPink)
                        Text("$neon pts", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                }
            }
        }

        players.forEach { p ->
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = if (p.teamIndex == 0) FluxCyan else FluxPink
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(p.name, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                    Text("${p.score} pts", style = MaterialTheme.typography.labelMedium, color = FluxCyan, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
