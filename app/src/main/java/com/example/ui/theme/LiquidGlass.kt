package com.example.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.example.audio.LocalMicState
import com.example.audio.LocalOnRequestMicToggle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Animated ambient Liquid Glass backdrop featuring soft glowing orbs in Blue, Purple, Cyan, and Pink.
 * Respects [LocalLightweightGlass] so users on lower-end devices can disable blur without losing clarity.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    darkFlipShift: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val lightweight = LocalLightweightGlass.current
    val transition = rememberInfiniteTransition(label = "aurora_orbs")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift"
    )

    val topOrbColor by animateColorAsState(
        targetValue = if (darkFlipShift) DarkFlipPink else FluxBlue,
        animationSpec = tween(500),
        label = "top_orb"
    )
    val midOrbColor by animateColorAsState(
        targetValue = if (darkFlipShift) DarkFlipPurple else FluxPurple,
        animationSpec = tween(500),
        label = "mid_orb"
    )
    val botOrbColor by animateColorAsState(
        targetValue = if (darkFlipShift) DarkFlipTeal else FluxCyan,
        animationSpec = tween(500),
        label = "bot_orb"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = if (darkFlipShift) {
                        listOf(Color(0xFF130720), Color(0xFF1A0D2E), Color(0xFF0A0618))
                    } else {
                        listOf(MidnightBase, MidnightIndigo, MidnightViolet)
                    }
                )
            )
    ) {
        val blurModifier = if (!lightweight && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.blur(42.dp)
        } else {
            Modifier
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(blurModifier)
        ) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(topOrbColor.copy(alpha = 0.65f), topOrbColor.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(w * (0.16f + 0.10f * drift), h * 0.12f),
                    radius = w * 0.68f
                ),
                center = Offset(w * (0.16f + 0.10f * drift), h * 0.12f),
                radius = w * 0.68f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(midOrbColor.copy(alpha = 0.58f), midOrbColor.copy(alpha = 0.15f), Color.Transparent),
                    center = Offset(w * (0.86f - 0.12f * drift), h * 0.36f),
                    radius = w * 0.64f
                ),
                center = Offset(w * (0.86f - 0.12f * drift), h * 0.36f),
                radius = w * 0.64f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(FluxPink.copy(alpha = 0.48f), FluxPink.copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(w * (0.20f + 0.14f * drift), h * 0.68f),
                    radius = w * 0.60f
                ),
                center = Offset(w * (0.20f + 0.14f * drift), h * 0.68f),
                radius = w * 0.60f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(botOrbColor.copy(alpha = 0.54f), botOrbColor.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(w * (0.80f - 0.08f * drift), h * 0.88f),
                    radius = w * 0.62f
                ),
                center = Offset(w * (0.80f - 0.08f * drift), h * 0.88f),
                radius = w * 0.62f
            )
        }

        // Subtle luminous caustic ribbons for liquid depth
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.08f), Color.Transparent),
                    start = Offset(0f, h * 0.25f),
                    end = Offset(w, h * 0.05f)
                ),
                start = Offset(-w * 0.1f, h * 0.25f),
                end = Offset(w * 1.1f, h * 0.02f),
                strokeWidth = 90f
            )
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, FluxCyan.copy(alpha = 0.08f), Color.Transparent),
                    start = Offset(0f, h * 0.72f),
                    end = Offset(w, h * 0.48f)
                ),
                start = Offset(-w * 0.1f, h * 0.75f),
                end = Offset(w * 1.1f, h * 0.46f),
                strokeWidth = 110f
            )
        }

        content()
    }
}

/**
 * Translucent Liquid Glass panel with multi-stop refractive rim, diagonal specular caustic sheen,
 * and subtle lower-edge internal glow.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    accentColor: Color = FluxCyan,
    fillColor: Color = GlassFillDark,
    elevation: Dp = 10.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val lightweight = LocalLightweightGlass.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.972f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "glass_press"
    )

    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.78f),
            accentColor.copy(alpha = 0.55f),
            Color.White.copy(alpha = 0.16f),
            FluxPink.copy(alpha = 0.30f),
            Color.White.copy(alpha = 0.42f)
        )
    )

    val topGlassFill = if (lightweight) Color(0xE0131C3A) else Color.White.copy(alpha = 0.22f)
    val midGlassFill = if (lightweight) fillColor.copy(alpha = 0.90f) else fillColor.copy(alpha = 0.28f)
    val botGlassFill = if (lightweight) fillColor.copy(alpha = 0.94f) else Color.White.copy(alpha = 0.08f)

    Box(
        modifier = modifier
            .scale(scale)
            .shadow(
                elevation = if (lightweight) 4.dp else elevation,
                shape = shape,
                ambientColor = accentColor.copy(alpha = 0.36f),
                spotColor = Color.Black.copy(alpha = 0.45f)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(topGlassFill, midGlassFill, botGlassFill),
                    start = Offset.Zero,
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            )
            .drawBehind {
                if (!lightweight) {
                    // Subtle accent tint bloom inside glass corners
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = 0.18f), Color.Transparent),
                            center = Offset(size.width * 0.12f, size.height * 0.08f),
                            radius = size.maxDimension * 0.75f
                        ),
                        center = Offset(size.width * 0.12f, size.height * 0.08f),
                        radius = size.maxDimension * 0.75f
                    )
                    // Crisp diagonal liquid-glass specular sheen
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.24f),
                                Color.White.copy(alpha = 0.06f),
                                Color.Transparent
                            ),
                            start = Offset.Zero,
                            end = Offset(size.width * 0.65f, size.height * 0.55f)
                        )
                    )
                    // Lower edge internal refraction band
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.09f)
                            ),
                            startY = size.height * 0.76f,
                            endY = size.height
                        )
                    )
                }
            }
            .border(width = 1.25.dp, brush = borderBrush, shape = shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(color = accentColor),
                        role = Role.Button,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            ),
        content = content
    )
}

/**
 * Primary vibrant Liquid Glass pill/rounded button with specular inner bevel and minimum 48.dp touch target.
 */
@Composable
fun LiquidGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentStart: Color = FluxBlue,
    accentEnd: Color = FluxPurple,
    leadingIcon: (@Composable () -> Unit)? = null,
    testTag: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "btn_scale"
    )

    val shape = RoundedCornerShape(18.dp)
    val bgBrush = if (enabled) {
        Brush.linearGradient(
            colors = listOf(accentStart.copy(alpha = 0.92f), accentEnd.copy(alpha = 0.88f))
        )
    } else {
        Brush.horizontalGradient(
            listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.07f))
        )
    }

    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .scale(scale)
            .height(50.dp)
            .shadow(
                elevation = if (enabled) 10.dp else 0.dp,
                shape = shape,
                ambientColor = accentEnd.copy(alpha = 0.50f),
                spotColor = accentStart.copy(alpha = 0.50f)
            )
            .clip(shape)
            .background(bgBrush)
            .drawBehind {
                if (enabled) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.34f),
                                Color.White.copy(alpha = 0.06f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = size.height * 0.55f
                        )
                    )
                }
            }
            .border(
                width = 1.2.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.80f), Color.White.copy(alpha = 0.18f))
                ),
                shape = shape
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = Color.White),
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (enabled) Color.White else TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LiquidGlassSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color = FluxCyan,
    leadingIcon: (@Composable () -> Unit)? = null,
    testTag: String? = null
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .height(48.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (enabled) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f),
        border = BorderStroke(
            width = 1.1.dp,
            brush = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = if (enabled) 0.65f else 0.18f),
                    accentColor.copy(alpha = if (enabled) 0.55f else 0.10f)
                )
            )
        )
    ) {
        Row(
            modifier = Modifier
                .drawBehind {
                    if (enabled) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.18f), Color.Transparent),
                                startY = 0f,
                                endY = size.height * 0.5f
                            )
                        )
                    }
                }
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) TextPrimary else TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LiquidGlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = FluxCyan
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accentColor.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.12f),
        border = BorderStroke(
            width = if (selected) 1.4.dp else 1.dp,
            brush = Brush.linearGradient(
                if (selected) listOf(Color.White.copy(alpha = 0.8f), accentColor)
                else listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.12f))
            )
        )
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LiquidGlassTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onHelp: (() -> Unit)? = null,
    extraActions: (@Composable RowScope.() -> Unit)? = null
) {
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = RoundedCornerShape(22.dp),
        fillColor = GlassFillElevated,
        elevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("topbar_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali",
                        tint = TextPrimary
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(8.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (extraActions != null) {
                extraActions()
            }

            val micState = LocalMicState.current
            val onRequestMicToggle = LocalOnRequestMicToggle.current
            if (onRequestMicToggle != null) {
                val micScale by animateFloatAsState(
                    targetValue = if (micState.isMicOn) 1f + (micState.inputLevel * 0.22f).coerceIn(0f, 0.22f) else 1f,
                    animationSpec = spring(stiffness = 600f),
                    label = "mic_pulse"
                )
                IconButton(
                    onClick = onRequestMicToggle,
                    modifier = Modifier
                        .testTag("topbar_mic_button")
                        .semantics {
                            contentDescription = if (micState.isMicOn) "Matikan mikrofon" else "Nyalakan mikrofon"
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (micState.isMicOn) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .scale(micScale)
                                    .clip(CircleShape)
                                    .background(FluxMint.copy(alpha = (0.16f + micState.inputLevel * 0.35f).coerceAtMost(0.55f)))
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (micState.isMicOn) {
                                        FluxMint.copy(alpha = (0.28f + micState.inputLevel * 0.40f).coerceAtMost(0.80f))
                                    } else {
                                        Color.White.copy(alpha = 0.08f)
                                    }
                                )
                                .border(
                                    width = if (micState.isMicOn) 1.5.dp else 1.dp,
                                    color = if (micState.isMicOn) FluxMint else Color.White.copy(alpha = 0.22f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (micState.isMicOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                                contentDescription = if (micState.isMicOn) "Mikrofon aktif" else "Mikrofon mati",
                                tint = if (micState.isMicOn) Color.White else TextMuted,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        if (micState.isMicOn) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(FluxMint)
                                    .border(1.dp, Color.White, CircleShape)
                            )
                        }
                    }
                }
            }

            if (onHelp != null) {
                IconButton(
                    onClick = onHelp,
                    modifier = Modifier.testTag("topbar_help_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = "Petunjuk permainan",
                        tint = FluxCyan
                    )
                }
            }

            IconButton(
                onClick = onToggleMute,
                modifier = Modifier
                    .testTag("topbar_mute_button")
                    .semantics {
                        contentDescription = if (isMuted) "Nyalakan suara" else "Bisukan suara"
                    }
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = if (isMuted) "Suara dibisukan" else "Suara aktif",
                    tint = if (isMuted) TextMuted else FluxCyan
                )
            }
        }
    }
}

/**
 * Visual timer bar so time-sensitive gameplay always remains fully playable when muted.
 */
@Composable
fun VisualTimerBar(
    remainingSeconds: Int,
    totalSeconds: Int,
    modifier: Modifier = Modifier
) {
    val fraction = if (totalSeconds > 0) (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f) else 0f
    val isUrgent = remainingSeconds <= 5
    val barColor by animateColorAsState(
        targetValue = when {
            isUrgent -> FluxCoral
            fraction < 0.4f -> FluxAmber
            else -> FluxCyan
        },
        label = "timer_color"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isUrgent) "Waktu hampir habis!" else "Sisa Waktu",
                style = MaterialTheme.typography.labelSmall,
                color = if (isUrgent) FluxCoral else TextSecondary
            )
            Text(
                text = "${remainingSeconds}s",
                style = MaterialTheme.typography.labelMedium,
                color = barColor
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(barColor, if (isUrgent) FluxPink else FluxPurple)
                        )
                    )
            )
        }
    }
}
