package com.example.audio

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.HeadsetOff
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.screens.AvatarBadge
import com.example.ui.theme.FluxCoral
import com.example.ui.theme.FluxCyan
import com.example.ui.theme.FluxMint
import com.example.ui.theme.GlassFillElevated
import com.example.ui.theme.LiquidGlassSecondaryButton
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MicRosterDialog(
    participants: List<MicParticipant>,
    micState: MicState,
    voiceState: VoiceChannelState? = null,
    onToggleOwnMic: () -> Unit,
    onToggleMutePlayer: (String) -> Unit,
    onToggleMuteAllOthers: () -> Unit,
    onDismiss: () -> Unit
) {
    val activeCount = participants.count { it.isMicOn }
    val pulseTransition = rememberInfiniteTransition(label = "mic_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "pulse"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassFillElevated,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Mic, contentDescription = null, tint = FluxMint, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Status Mic ($activeCount ON MIC)",
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Own Mic + Mute All Others controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassSecondaryButton(
                        text = if (micState.isMicOn) "Mic: ON" else "Mic: OFF",
                        onClick = onToggleOwnMic,
                        accentColor = if (micState.isMicOn) FluxMint else FluxCoral,
                        modifier = Modifier.weight(1f),
                        leadingIcon = {
                            Icon(
                                imageVector = if (micState.isMicOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                                contentDescription = null,
                                tint = if (micState.isMicOn) FluxMint else FluxCoral,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        testTag = "roster_toggle_own_mic"
                    )
                    if (participants.any { !it.isSelf }) {
                        LiquidGlassSecondaryButton(
                            text = if (micState.muteAllOthers) "Buka Semua" else "Bisukan Lain",
                            onClick = onToggleMuteAllOthers,
                            accentColor = if (micState.muteAllOthers) FluxCoral else FluxCyan,
                            modifier = Modifier.weight(1.2f),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.HeadsetOff,
                                    contentDescription = null,
                                    tint = if (micState.muteAllOthers) FluxCoral else FluxCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            testTag = "roster_mute_all_button"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                participants.forEach { p ->
                    val isPlayerMuted = !p.isSelf && micState.isPlayerMuted(p.id)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (p.isMicOn) FluxMint.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.06f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (p.isMicOn) FluxMint.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (p.isMicOn) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .scale(pulseScale)
                                        .clip(CircleShape)
                                        .background(FluxMint.copy(alpha = 0.25f))
                                )
                            }
                            AvatarBadge(index = p.avatarIndex, modifier = Modifier.size(32.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = p.name + if (p.isSelf) " (Anda)" else "",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (p.isMicOn) FluxMint else TextMuted)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = when {
                                        isPlayerMuted -> "DIBISUKAN OLEH ANDA"
                                        p.isMicOn -> "ON MIC"
                                        else -> "OFF"
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        isPlayerMuted -> FluxCoral
                                        p.isMicOn -> FluxMint
                                        else -> TextMuted
                                    }
                                )
                            }
                        }
                        if (!p.isSelf) {
                            IconButton(
                                onClick = { onToggleMutePlayer(p.id) },
                                modifier = Modifier.testTag("mute_player_${p.id}")
                            ) {
                                Icon(
                                    imageVector = if (isPlayerMuted) {
                                        Icons.AutoMirrored.Rounded.VolumeOff
                                    } else {
                                        Icons.AutoMirrored.Rounded.VolumeUp
                                    },
                                    contentDescription = if (isPlayerMuted) {
                                        "Dengarkan suara ${p.name}"
                                    } else {
                                        "Bisukan suara ${p.name}"
                                    },
                                    tint = if (isPlayerMuted) FluxCoral else FluxCyan
                                )
                            }
                        }
                    }
                }

                if (voiceState != null) {
                    val badgeColor = when (voiceState.status) {
                        VoiceConnectionStatus.CONNECTED -> FluxMint
                        VoiceConnectionStatus.CONNECTING -> FluxCyan
                        VoiceConnectionStatus.ERROR -> FluxCoral
                        VoiceConnectionStatus.IDLE -> TextMuted
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(badgeColor.copy(alpha = 0.14f))
                            .border(1.dp, badgeColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = voiceState.statusMessage ?: "WebRTC Siap",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = badgeColor
                            )
                            if (!voiceState.hasTurnConfigured) {
                                Text(
                                    text = "Mode STUN gratis aktif. Untuk jaminan tembus WiFi/4G berbeda, isi OPENRELAY_TURN_USERNAME & OPENRELAY_TURN_CREDENTIAL dari akun gratis Metered OpenRelay di panel Secrets.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Mode lokal: status & level mic aktif. Voice chat WebRTC langsung otomatis aktif saat bermain di Mabar Online.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup", color = FluxCyan)
            }
        }
    )
}

@Composable
fun OnlineMicBadgePill(
    onMicCount: Int,
    muteAllActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(48.dp)
            .testTag("online_mic_roster_pill"),
        shape = RoundedCornerShape(14.dp),
        color = when {
            muteAllActive -> FluxCoral.copy(alpha = 0.22f)
            onMicCount > 0 -> FluxMint.copy(alpha = 0.20f)
            else -> Color.White.copy(alpha = 0.08f)
        }
    ) {
        Row(
            modifier = Modifier
                .border(
                    1.dp,
                    when {
                        muteAllActive -> FluxCoral
                        onMicCount > 0 -> FluxMint
                        else -> Color.White.copy(alpha = 0.2f)
                    },
                    RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (muteAllActive) Icons.Rounded.HeadsetOff else Icons.Rounded.Mic,
                contentDescription = "Lihat siapa yang ON MIC",
                tint = when {
                    muteAllActive -> FluxCoral
                    onMicCount > 0 -> FluxMint
                    else -> TextSecondary
                },
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = if (muteAllActive) "Bisu" else "$onMicCount Mic",
                style = MaterialTheme.typography.labelMedium,
                color = if (muteAllActive) FluxCoral else if (onMicCount > 0) FluxMint else TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
