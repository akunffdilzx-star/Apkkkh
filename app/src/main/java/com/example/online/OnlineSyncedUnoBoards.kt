package com.example.online

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.FluxAudioEngine
import com.example.audio.SoundEffect
import com.example.games.uno.OriginalPartyCard
import com.example.games.uno.PartyCardColor
import com.example.games.uno.UnoEngine
import com.example.games.uno.WildColorPickerDialog
import com.example.games.unoflip.FlipValue
import com.example.games.unoflip.UnoFlipEngine
import com.example.games.unonomercy.NoMercyValue
import com.example.games.unonomercy.UnoNoMercyEngine
import com.example.ui.theme.FluxAmber
import com.example.ui.theme.FluxCoral
import com.example.ui.theme.FluxCyan
import com.example.ui.theme.FluxMint
import com.example.ui.theme.FluxPink
import com.example.ui.theme.FluxPurple
import com.example.ui.theme.GlassFillElevated
import com.example.ui.theme.LiquidGlassButton
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassSecondaryButton
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun OnlineUnoBoard(
    room: OnlineRoom,
    myPlayerIndex: Int,
    audioEngine: FluxAudioEngine,
    onPushState: (String, String, String) -> Unit,
    onRestart: () -> Unit
) {
    val state = remember(room.gameStateJson) {
        OnlineGameSyncCodec.decodeUno(room.gameStateJson, room.players.map { it.name })
    }
    var selectedCardId by remember(room.version, myPlayerIndex) { mutableStateOf<Int?>(null) }
    val isMyTurn = state.currentPlayerIndex == myPlayerIndex && state.winnerIndex == null
    val myPlayer = state.players.getOrNull(myPlayerIndex) ?: return

    fun pushUno(next: com.example.games.uno.UnoGameState) {
        val nextUid = room.players.getOrNull(next.currentPlayerIndex)?.uid.orEmpty()
        val status = if (next.winnerIndex != null) "finished" else "playing"
        onPushState(OnlineGameSyncCodec.encodeUno(next), nextUid, status)
    }

    LiquidGlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp), accentColor = state.activeColor.color) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.winnerIndex != null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.EmojiEvents, null, tint = FluxAmber, modifier = Modifier.size(44.dp))
                    Text("${state.players[state.winnerIndex].name} Menang UNO!", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                    if (myPlayerIndex == 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LiquidGlassButton(text = "Main Lagi", onClick = onRestart, modifier = Modifier.fillMaxWidth())
                    }
                }
                return@Column
            }

            // Opponents hand count strip
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.players.forEachIndexed { idx, p ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (idx == state.currentPlayerIndex) FluxCyan.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("${p.name}: ${p.hand.size} kartu", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OriginalPartyCard(cornerLabel = "FLUX", centerLabel = "FLUX", cardColor = PartyCardColor.WILD, isBack = true, width = 76.dp, height = 112.dp)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(state.activeColor.color).border(1.5.dp, Color.White, CircleShape))
                    Text(state.activeColor.displayName, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    if (state.pendingDrawPenalty > 0) {
                        Text("Penalti +${state.pendingDrawPenalty}", style = MaterialTheme.typography.labelMedium, color = FluxPink)
                    }
                }
                OriginalPartyCard(
                    cornerLabel = state.topCard.value.shortLabel,
                    centerLabel = state.topCard.value.shortLabel,
                    subLabel = state.topCard.value.label,
                    cardColor = if (state.topCard.isWild()) state.activeColor else state.topCard.color,
                    width = 76.dp,
                    height = 112.dp
                )
            }

            Text(state.lastActionLog, style = MaterialTheme.typography.bodySmall, color = TextSecondary)

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                myPlayer.hand.forEach { card ->
                    val playable = isMyTurn && UnoEngine.canPlayCard(state, card)
                    OriginalPartyCard(
                        cornerLabel = card.value.shortLabel,
                        centerLabel = card.value.shortLabel,
                        subLabel = card.value.label,
                        cardColor = card.color,
                        playable = playable,
                        isSelected = card.id == selectedCardId,
                        width = 76.dp,
                        height = 112.dp,
                        onClick = if (playable) {
                            { selectedCardId = if (selectedCardId == card.id) null else card.id }
                        } else null
                    )
                }
            }

            if (isMyTurn && myPlayer.hand.size <= 2 && !myPlayer.calledUno) {
                LiquidGlassButton(
                    text = "TERIAK UNO! (Lupa = +2 Kartu)",
                    onClick = {
                        audioEngine.play(SoundEffect.UNO_CALL)
                        pushUno(UnoEngine.callUno(state).copy(waitingForHandoff = false))
                    },
                    accentStart = FluxCoral,
                    accentEnd = FluxPink,
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Rounded.Campaign, null) }
                )
            }
            val chosen = myPlayer.hand.firstOrNull { it.id == selectedCardId }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassButton(
                    text = "Mainkan Kartu",
                    enabled = isMyTurn && chosen != null && UnoEngine.canPlayCard(state, chosen),
                    onClick = {
                        chosen?.let { c ->
                            audioEngine.play(SoundEffect.CARD_PLAY)
                            val next = UnoEngine.playCard(state, c.id).copy(waitingForHandoff = false)
                            selectedCardId = null
                            pushUno(next)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    leadingIcon = { Icon(Icons.Rounded.PlayArrow, null) }
                )
                LiquidGlassSecondaryButton(
                    text = if (state.pendingDrawPenalty > 0) "Ambil +${state.pendingDrawPenalty}" else "Ambil Kartu",
                    enabled = isMyTurn,
                    onClick = {
                        audioEngine.play(SoundEffect.CARD_DRAW)
                        val next = UnoEngine.drawAction(state).copy(waitingForHandoff = false)
                        selectedCardId = null
                        pushUno(next)
                    },
                    modifier = Modifier.weight(1f),
                    leadingIcon = { Icon(Icons.Rounded.AddCard, null) }
                )
            }
        }
    }

    if (state.waitingForColorChoice && isMyTurn) {
        WildColorPickerDialog(colors = UnoEngine.classicColors) { color ->
            pushUno(UnoEngine.selectWildColor(state, color).copy(waitingForHandoff = false))
        }
    }
}

@Composable
fun OnlineUnoFlipBoard(
    room: OnlineRoom,
    myPlayerIndex: Int,
    audioEngine: FluxAudioEngine,
    onPushState: (String, String, String) -> Unit,
    onRestart: () -> Unit
) {
    val state = remember(room.gameStateJson) {
        OnlineGameSyncCodec.decodeUnoFlip(room.gameStateJson, room.players.map { it.name })
    }
    var selectedCardId by remember(room.version, myPlayerIndex) { mutableStateOf<Int?>(null) }
    val isMyTurn = state.currentPlayerIndex == myPlayerIndex && state.winnerIndex == null
    val myPlayer = state.players.getOrNull(myPlayerIndex) ?: return

    fun pushFlip(next: com.example.games.unoflip.UnoFlipState) {
        val nextUid = room.players.getOrNull(next.currentPlayerIndex)?.uid.orEmpty()
        val status = if (next.winnerIndex != null) "finished" else "playing"
        onPushState(OnlineGameSyncCodec.encodeUnoFlip(next), nextUid, status)
    }

    LiquidGlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp), accentColor = if (state.isDarkSide) FluxPink else FluxCyan) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.winnerIndex != null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.EmojiEvents, null, tint = FluxAmber, modifier = Modifier.size(44.dp))
                    Text("${state.players[state.winnerIndex].name} Menang UNO Flip!", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                    if (myPlayerIndex == 0) LiquidGlassButton(text = "Main Lagi", onClick = onRestart, modifier = Modifier.fillMaxWidth())
                }
                return@Column
            }

            val topFace = state.topCard.activeFace(state.isDarkSide)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                OriginalPartyCard(cornerLabel = "FLUX", centerLabel = "FLIP", cardColor = PartyCardColor.WILD, isDarkStyle = state.isDarkSide, isBack = true, width = 76.dp, height = 112.dp)
                Text(if (state.isDarkSide) "SISI GELAP" else "SISI TERANG", style = MaterialTheme.typography.labelLarge, color = if (state.isDarkSide) FluxPink else FluxCyan, fontWeight = FontWeight.Bold)
                OriginalPartyCard(
                    cornerLabel = topFace.value.shortLabel,
                    centerLabel = topFace.value.shortLabel,
                    subLabel = topFace.value.label,
                    cardColor = if (topFace.isWild()) state.activeColor else topFace.color,
                    isDarkStyle = state.isDarkSide,
                    width = 76.dp,
                    height = 112.dp
                )
            }
            Text(state.lastActionLog, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                myPlayer.hand.forEach { card ->
                    val face = card.activeFace(state.isDarkSide)
                    val playable = isMyTurn && UnoFlipEngine.canPlayCard(state, card)
                    OriginalPartyCard(
                        cornerLabel = face.value.shortLabel,
                        centerLabel = face.value.shortLabel,
                        subLabel = face.value.label,
                        cardColor = face.color,
                        isDarkStyle = state.isDarkSide,
                        playable = playable,
                        isSelected = card.id == selectedCardId,
                        width = 76.dp,
                        height = 112.dp,
                        onClick = if (playable) {
                            { selectedCardId = if (selectedCardId == card.id) null else card.id }
                        } else null
                    )
                }
            }
            if (isMyTurn && myPlayer.hand.size <= 2 && !myPlayer.calledUno) {
                LiquidGlassButton(
                    text = "TERIAK UNO! (Lupa = +2 Kartu)",
                    onClick = {
                        audioEngine.play(SoundEffect.UNO_CALL)
                        pushFlip(UnoFlipEngine.callUno(state).copy(waitingForHandoff = false))
                    },
                    accentStart = FluxCoral,
                    accentEnd = FluxPink,
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Rounded.Campaign, null) }
                )
            }
            val chosen = myPlayer.hand.firstOrNull { it.id == selectedCardId }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassButton(
                    text = "Mainkan Kartu",
                    enabled = isMyTurn && chosen != null && UnoFlipEngine.canPlayCard(state, chosen),
                    onClick = {
                        chosen?.let { c ->
                            audioEngine.play(if (c.activeFace(state.isDarkSide).value == FlipValue.FLIP) SoundEffect.CARD_ACTION else SoundEffect.CARD_PLAY)
                            val next = UnoFlipEngine.playCard(state, c.id).copy(waitingForHandoff = false)
                            selectedCardId = null
                            pushFlip(next)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                LiquidGlassSecondaryButton(
                    text = "Ambil Kartu",
                    enabled = isMyTurn,
                    onClick = {
                        audioEngine.play(SoundEffect.CARD_DRAW)
                        val next = UnoFlipEngine.drawAction(state).copy(waitingForHandoff = false)
                        selectedCardId = null
                        pushFlip(next)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
    if (state.waitingForColorChoice && isMyTurn) {
        WildColorPickerDialog(colors = UnoFlipEngine.activePalette(state.isDarkSide)) { color ->
            pushFlip(UnoFlipEngine.selectWildColor(state, color).copy(waitingForHandoff = false))
        }
    }
}

@Composable
fun OnlineUnoNoMercyBoard(
    room: OnlineRoom,
    myPlayerIndex: Int,
    audioEngine: FluxAudioEngine,
    onPushState: (String, String, String) -> Unit,
    onRestart: () -> Unit
) {
    val state = remember(room.gameStateJson) {
        OnlineGameSyncCodec.decodeUnoNoMercy(room.gameStateJson, room.players.map { it.name })
    }
    var selectedCardId by remember(room.version, myPlayerIndex) { mutableStateOf<Int?>(null) }
    val isMyTurn = state.currentPlayerIndex == myPlayerIndex && state.winnerIndex == null
    val myPlayer = state.players.getOrNull(myPlayerIndex) ?: return

    fun pushMercy(next: com.example.games.unonomercy.UnoNoMercyState) {
        val nextUid = room.players.getOrNull(next.currentPlayerIndex)?.uid.orEmpty()
        val status = if (next.winnerIndex != null) "finished" else "playing"
        onPushState(OnlineGameSyncCodec.encodeUnoNoMercy(next), nextUid, status)
    }

    LiquidGlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp), accentColor = FluxPurple) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.winnerIndex != null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.EmojiEvents, null, tint = FluxAmber, modifier = Modifier.size(44.dp))
                    Text("${state.players[state.winnerIndex].name} Bertahan Terakhir!", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                    if (myPlayerIndex == 0) LiquidGlassButton(text = "Main Lagi", onClick = onRestart, modifier = Modifier.fillMaxWidth())
                }
                return@Column
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                OriginalPartyCard(cornerLabel = "FLUX", centerLabel = "MERCY", cardColor = PartyCardColor.WILD, isDarkStyle = true, isBack = true, width = 76.dp, height = 112.dp)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(state.activeColor.displayName, style = MaterialTheme.typography.labelLarge, color = FluxCyan)
                    if (state.pendingPenalty > 0) Text("Penalti +${state.pendingPenalty}", style = MaterialTheme.typography.labelLarge, color = FluxPink)
                }
                OriginalPartyCard(
                    cornerLabel = state.topCard.value.shortLabel,
                    centerLabel = state.topCard.value.shortLabel,
                    subLabel = state.topCard.value.label,
                    cardColor = if (state.topCard.isWild()) state.activeColor else state.topCard.color,
                    isDarkStyle = true,
                    width = 76.dp,
                    height = 112.dp
                )
            }
            Text(state.lastActionLog, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                myPlayer.hand.forEach { card ->
                    val playable = isMyTurn && UnoNoMercyEngine.canPlayCard(state, card)
                    OriginalPartyCard(
                        cornerLabel = card.value.shortLabel,
                        centerLabel = card.value.shortLabel,
                        subLabel = card.value.label,
                        cardColor = card.color,
                        isDarkStyle = true,
                        playable = playable,
                        isSelected = card.id == selectedCardId,
                        width = 76.dp,
                        height = 112.dp,
                        onClick = if (playable) {
                            { selectedCardId = if (selectedCardId == card.id) null else card.id }
                        } else null
                    )
                }
            }
            if (isMyTurn && myPlayer.hand.size <= 2 && !myPlayer.calledUno) {
                LiquidGlassButton(
                    text = "TERIAK UNO! (Lupa = +2 Kartu)",
                    onClick = {
                        audioEngine.play(SoundEffect.UNO_CALL)
                        pushMercy(UnoNoMercyEngine.callUno(state).copy(waitingForHandoff = false))
                    },
                    accentStart = FluxCoral,
                    accentEnd = FluxPink,
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Rounded.Campaign, null) }
                )
            }
            val chosen = myPlayer.hand.firstOrNull { it.id == selectedCardId }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassButton(
                    text = "Mainkan Kartu",
                    enabled = isMyTurn && chosen != null && UnoNoMercyEngine.canPlayCard(state, chosen),
                    onClick = {
                        chosen?.let { c ->
                            audioEngine.play(if (c.value == NoMercyValue.WILD_DRAW_TEN) SoundEffect.CARD_PENALTY else SoundEffect.CARD_PLAY)
                            val next = UnoNoMercyEngine.playCard(state, c.id).copy(waitingForHandoff = false)
                            selectedCardId = null
                            pushMercy(next)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                LiquidGlassSecondaryButton(
                    text = if (state.pendingPenalty > 0) "Terima +${state.pendingPenalty}" else "Ambil Kartu",
                    enabled = isMyTurn,
                    onClick = {
                        audioEngine.play(SoundEffect.CARD_DRAW)
                        val next = UnoNoMercyEngine.drawOrAcceptPenalty(state).copy(waitingForHandoff = false)
                        selectedCardId = null
                        pushMercy(next)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
    if (state.waitingForColorChoice && isMyTurn) {
        WildColorPickerDialog(colors = UnoNoMercyEngine.colors) { color ->
            pushMercy(UnoNoMercyEngine.selectWildColor(state, color).copy(waitingForHandoff = false))
        }
    }
    if (state.waitingForSwapTarget && isMyTurn) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = GlassFillElevated,
            title = { Text("Tukar Tangan (Kartu 7)", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.players.forEachIndexed { idx, p ->
                        if (idx != state.currentPlayerIndex && !p.isEliminated) {
                            LiquidGlassButton(
                                text = "${p.name} (${p.hand.size} kartu)",
                                onClick = { pushMercy(UnoNoMercyEngine.selectSwapTarget(state, idx).copy(waitingForHandoff = false)) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }
}
