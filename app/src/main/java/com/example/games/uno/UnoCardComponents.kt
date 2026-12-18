package com.example.games.uno

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CardBlue
import com.example.ui.theme.CardGreen
import com.example.ui.theme.CardRed
import com.example.ui.theme.CardWildDark
import com.example.ui.theme.CardYellow
import com.example.ui.theme.DarkFlipOrange
import com.example.ui.theme.DarkFlipPink
import com.example.ui.theme.DarkFlipPurple
import com.example.ui.theme.DarkFlipTeal
import com.example.ui.theme.FluxCyan
import com.example.ui.theme.GlassFillElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

enum class PartyCardColor(val displayName: String, val color: Color) {
    RED("Merah", CardRed),
    BLUE("Biru", CardBlue),
    GREEN("Hijau", CardGreen),
    YELLOW("Kuning", CardYellow),
    WILD("Bebas", CardWildDark),

    // UNO Flip Dark Side Jewel Palette
    PINK("Pink", DarkFlipPink),
    TEAL("Teal", DarkFlipTeal),
    ORANGE("Oranye", DarkFlipOrange),
    PURPLE("Ungu", DarkFlipPurple)
}

/**
 * Authentic classic card component matching real 56x87mm card anatomy:
 * - Solid white outer border (or dark metallic border on Dark Flip Side)
 * - Glossy solid-color inner field
 * - Diagonal tilted white oval (-24°) with subtle shadow ring
 * - Bold grotesque drop-shadowed typography (underlined 6 & 9)
 * - Crisp top-left & 180°-rotated bottom-right corner indices
 * - Filled vector action emblems (Skip, Reverse, Fanned Draw stacks, Flip, No Mercy)
 */
@Composable
fun OriginalPartyCard(
    cornerLabel: String,
    centerLabel: String,
    subLabel: String? = null,
    cardColor: PartyCardColor,
    isDarkStyle: Boolean = false,
    playable: Boolean = true,
    isSelected: Boolean = false,
    isBack: Boolean = false,
    width: Dp = 80.dp,
    height: Dp = 124.dp, // Matches classic 56:87 proportion
    flipRotationY: Float = 0f,
    onClick: (() -> Unit)? = null,
    testTag: String? = null
) {
    val animatedRotation by animateFloatAsState(
        targetValue = flipRotationY,
        animationSpec = tween(durationMillis = 480),
        label = "card_flip"
    )
    val liftOffset by animateDpAsState(
        targetValue = if (isSelected) (-14).dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "card_lift"
    )

    val outerShape = RoundedCornerShape(11.dp)
    val innerShape = RoundedCornerShape(7.dp)
    val isWild = cardColor == PartyCardColor.WILD
    val isNoMercyExtreme = centerLabel == "+6" || centerLabel == "+10" || centerLabel == "ALL" ||
        centerLabel == "W?" || centerLabel == "0⇄" || centerLabel == "7⇄"
    val isFlipCard = centerLabel.equals("FLIP", ignoreCase = true) || cornerLabel.equals("F", ignoreCase = true) && subLabel?.contains("Flip", ignoreCase = true) == true
    val isRoulette = centerLabel == "W?" || (subLabel?.contains("Roulette", ignoreCase = true) == true)

    val frameColor = when {
        isBack -> Color(0xFF141414)
        isDarkStyle -> Color(0xFF121218)
        else -> Color.White
    }
    val innerBgTop = when {
        isBack -> Color(0xFF111114)
        isWild -> Color(0xFF1A1A1E)
        else -> androidx.compose.ui.graphics.lerp(cardColor.color, Color.White, 0.14f)
    }
    val innerBgBottom = when {
        isBack -> Color(0xFF050507)
        isWild -> Color(0xFF08080A)
        else -> androidx.compose.ui.graphics.lerp(cardColor.color, Color.Black, 0.12f)
    }

    val needsUnderline = cornerLabel == "6" || cornerLabel == "9"
    val cornerFontSize = if (cornerLabel.length >= 3) 10.sp else 12.sp
    val cornerShadow = Shadow(color = Color.Black.copy(alpha = 0.85f), offset = Offset(1.5f, 1.5f), blurRadius = 1f)
    val centerShadow = Shadow(color = Color.Black.copy(alpha = 0.90f), offset = Offset(2.5f, 3f), blurRadius = 1.5f)

    Box(
        modifier = Modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .offset(y = liftOffset)
            .width(width)
            .height(height)
            .graphicsLayer {
                rotationY = animatedRotation
                cameraDistance = 12f * density
            }
            .alpha(if (playable || isSelected || isBack) 1f else 0.48f)
            .shadow(
                elevation = if (isSelected) 16.dp else if (playable) 6.dp else 2.dp,
                shape = outerShape,
                ambientColor = if (isSelected) FluxCyan else cardColor.color,
                spotColor = if (isSelected) FluxCyan else cardColor.color
            )
            .clip(outerShape)
            .background(frameColor)
            .then(
                if (isSelected) {
                    Modifier.border(3.dp, FluxCyan, outerShape)
                } else {
                    Modifier.border(
                        width = 0.9.dp,
                        color = if (isDarkStyle) cardColor.color.copy(alpha = 0.7f) else Color(0xFFCBD5E1),
                        shape = outerShape
                    )
                }
            )
            .padding(if (isBack) 4.dp else 4.5.dp)
            .clip(innerShape)
            .background(Brush.linearGradient(listOf(innerBgTop, innerBgBottom)))
            .then(
                if (onClick != null && (playable || isSelected)) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .semantics {
                contentDescription = if (isBack) "Kartu tertutup" else "Kartu ${cardColor.displayName} $centerLabel"
            }
    ) {
        // Authentic tilted oval + glossy card sheen + wild quadrants / hazard stripes
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Subtle diagonal hazard stripes for extreme No Mercy cards (+6 / +10)
            if (!isBack && (centerLabel == "+6" || centerLabel == "+10")) {
                val stripeColor = Color(0xFFFACC15).copy(alpha = 0.20f)
                val step = w * 0.22f
                var sx = -h
                while (sx < w + h) {
                    drawLine(
                        color = stripeColor,
                        start = Offset(sx, 0f),
                        end = Offset(sx + h * 0.55f, h),
                        strokeWidth = w * 0.08f
                    )
                    sx += step
                }
            }

            // Inner white/neon pinstripe border
            if (!isBack && !isWild) {
                drawRoundRect(
                    color = Color.White.copy(alpha = if (isDarkStyle) 0.18f else 0.30f),
                    topLeft = Offset(1.5f, 1.5f),
                    size = Size(w - 3f, h - 3f),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    style = Stroke(width = 1.2f)
                )
            }

            // Tilted iconic oval (-23°)
            rotate(degrees = -23f, pivot = center) {
                val ovalLeft = w * 0.04f
                val ovalTop = h * 0.16f
                val ovalW = w * 0.92f
                val ovalH = h * 0.68f

                if (isBack) {
                    // Classic pitch-black back with tilted vibrant red oval + yellow halo
                    drawOval(
                        color = Color(0xFF000000).copy(alpha = 0.55f),
                        topLeft = Offset(ovalLeft + 2f, ovalTop + 3f),
                        size = Size(ovalW, ovalH)
                    )
                    drawOval(
                        brush = Brush.verticalGradient(listOf(Color(0xFFEA3509), CardRed)),
                        topLeft = Offset(ovalLeft, ovalTop),
                        size = Size(ovalW, ovalH)
                    )
                    drawOval(
                        color = Color.White.copy(alpha = 0.85f),
                        topLeft = Offset(ovalLeft, ovalTop),
                        size = Size(ovalW, ovalH),
                        style = Stroke(width = 2f)
                    )
                } else if (isWild || isRoulette) {
                    val qColors = if (isDarkStyle) {
                        listOf(DarkFlipPink, DarkFlipTeal, DarkFlipOrange, DarkFlipPurple)
                    } else {
                        listOf(CardRed, CardBlue, CardYellow, CardGreen)
                    }
                    // Outer shadow ring
                    drawOval(
                        color = Color.Black.copy(alpha = 0.55f),
                        topLeft = Offset(ovalLeft + 2f, ovalTop + 2.5f),
                        size = Size(ovalW, ovalH)
                    )
                    if (isRoulette) {
                        // 8-slice spinning roulette wheel
                        val slices = listOf(CardRed, CardBlue, CardYellow, CardGreen, CardRed, CardBlue, CardYellow, CardGreen)
                        slices.forEachIndexed { i, sc ->
                            drawArc(
                                color = sc,
                                startAngle = i * 45f,
                                sweepAngle = 45f,
                                useCenter = true,
                                topLeft = Offset(ovalLeft, ovalTop),
                                size = Size(ovalW, ovalH)
                            )
                        }
                    } else {
                        drawArc(qColors[0], 180f, 90f, true, Offset(ovalLeft, ovalTop), Size(ovalW, ovalH))
                        drawArc(qColors[1], 270f, 90f, true, Offset(ovalLeft, ovalTop), Size(ovalW, ovalH))
                        drawArc(qColors[2], 0f, 90f, true, Offset(ovalLeft, ovalTop), Size(ovalW, ovalH))
                        drawArc(qColors[3], 90f, 90f, true, Offset(ovalLeft, ovalTop), Size(ovalW, ovalH))
                    }
                    drawOval(
                        color = Color.White,
                        topLeft = Offset(ovalLeft, ovalTop),
                        size = Size(ovalW, ovalH),
                        style = Stroke(width = 3.2f)
                    )
                } else if (isFlipCard) {
                    // Split Light/Dark oval for Flip cards
                    drawArc(
                        color = Color.White,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(ovalLeft, ovalTop),
                        size = Size(ovalW, ovalH)
                    )
                    drawArc(
                        color = Color(0xFF14141F),
                        startAngle = 0f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(ovalLeft, ovalTop),
                        size = Size(ovalW, ovalH)
                    )
                    drawOval(
                        color = Color.White,
                        topLeft = Offset(ovalLeft, ovalTop),
                        size = Size(ovalW, ovalH),
                        style = Stroke(width = 2.6f)
                    )
                } else {
                    // Classic white oval with subtle print drop-shadow (or dark obsidian on Flip Dark Side)
                    drawOval(
                        color = Color.Black.copy(alpha = 0.24f),
                        topLeft = Offset(ovalLeft + 1.5f, ovalTop + 2f),
                        size = Size(ovalW, ovalH)
                    )
                    drawOval(
                        color = if (isDarkStyle) Color(0xFF0E0E15) else Color.White,
                        topLeft = Offset(ovalLeft, ovalTop),
                        size = Size(ovalW, ovalH)
                    )
                    if (isDarkStyle) {
                        drawOval(
                            color = cardColor.color,
                            topLeft = Offset(ovalLeft, ovalTop),
                            size = Size(ovalW, ovalH),
                            style = Stroke(width = 3.2f)
                        )
                    } else {
                        drawOval(
                            color = Color.Black.copy(alpha = 0.09f),
                            topLeft = Offset(ovalLeft, ovalTop),
                            size = Size(ovalW, ovalH),
                            style = Stroke(width = 1.2f)
                        )
                    }
                }
            }

            // Soft top-corner glossy plastic reflection
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = if (isBack) 0.14f else 0.16f), Color.Transparent),
                    startY = 0f,
                    endY = h * 0.34f
                )
            )
        }

        if (isBack) {
            // Iconic skewed yellow "FLUX" emblem inside red oval
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "FLUX",
                    style = TextStyle(
                        fontSize = (width.value * 0.22f).coerceIn(11f, 20f).sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        color = Color(0xFF000000),
                        letterSpacing = 0.5.sp
                    ),
                    modifier = Modifier
                        .offset(x = 1.5.dp, y = 2.dp)
                        .graphicsLayer { rotationZ = -22f }
                )
                Text(
                    text = "FLUX",
                    style = TextStyle(
                        fontSize = (width.value * 0.22f).coerceIn(11f, 20f).sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        color = Color(0xFFFEDB00),
                        letterSpacing = 0.5.sp,
                        shadow = Shadow(color = Color(0xFF7F1D1D), offset = Offset(1f, 1.5f), blurRadius = 1f)
                    ),
                    modifier = Modifier.graphicsLayer { rotationZ = -22f }
                )
            }
        } else {
            // Top-left authentic bold white corner index
            Text(
                text = cornerLabel,
                style = TextStyle(
                    fontSize = cornerFontSize,
                    fontWeight = FontWeight.Black,
                    fontStyle = if (cornerLabel.length == 1 && cornerLabel[0].isDigit()) FontStyle.Italic else FontStyle.Normal,
                    color = Color.White,
                    textDecoration = if (needsUnderline) TextDecoration.Underline else TextDecoration.None,
                    shadow = cornerShadow
                ),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 4.dp, top = 2.dp)
            )

            // Bottom-right corner index rotated 180°
            Text(
                text = cornerLabel,
                style = TextStyle(
                    fontSize = cornerFontSize,
                    fontWeight = FontWeight.Black,
                    fontStyle = if (cornerLabel.length == 1 && cornerLabel[0].isDigit()) FontStyle.Italic else FontStyle.Normal,
                    color = Color.White,
                    textDecoration = if (needsUnderline) TextDecoration.Underline else TextDecoration.None,
                    shadow = cornerShadow
                ),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 4.dp, bottom = 2.dp)
                    .graphicsLayer { rotationZ = 180f }
            )

            // Center authentic emblem inside oval
            Box(
                modifier = Modifier.align(Alignment.Center),
                contentAlignment = Alignment.Center
            ) {
                when {
                    centerLabel == "⊘" -> ClassicSkipSymbol(
                        tint = if (isWild) Color.White else cardColor.color,
                        modifier = Modifier.size(width * 0.48f)
                    )

                    centerLabel == "⇄" -> ClassicReverseSymbol(
                        tint = if (isWild) Color.White else cardColor.color,
                        modifier = Modifier.size(width * 0.48f)
                    )

                    centerLabel in setOf("+1", "+2", "+4", "+5", "+6", "+10") -> ClassicDrawFanBadge(
                        label = centerLabel,
                        isWild = isWild,
                        tint = cardColor.color,
                        cardWidth = width
                    )

                    centerLabel == "ALL" -> DiscardAllFanBadge(
                        tint = cardColor.color,
                        cardWidth = width
                    )

                    else -> {
                        val glyphColor = if (isWild || isFlipCard) Color.White else cardColor.color
                        val dynamicSize = when {
                            centerLabel.length == 1 -> (width.value * 0.44f).coerceIn(20f, 38f).sp
                            centerLabel.length == 2 -> (width.value * 0.30f).coerceIn(14f, 26f).sp
                            else -> (width.value * 0.16f).coerceIn(9f, 13f).sp
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(contentAlignment = Alignment.Center) {
                                // Crisp black offset shadow mimicking classic printed drop shadow
                                if (!isWild && !isFlipCard && !isDarkStyle) {
                                    Text(
                                        text = centerLabel,
                                        style = TextStyle(
                                            fontSize = dynamicSize,
                                            fontWeight = FontWeight.Black,
                                            fontStyle = if (centerLabel.length <= 2) FontStyle.Italic else FontStyle.Normal,
                                            color = Color(0xFF111111),
                                            textDecoration = if (needsUnderline) TextDecoration.Underline else TextDecoration.None
                                        ),
                                        modifier = Modifier.offset(x = 2.dp, y = 2.5.dp)
                                    )
                                }
                                Text(
                                    text = centerLabel,
                                    style = TextStyle(
                                        fontSize = dynamicSize,
                                        fontWeight = FontWeight.Black,
                                        fontStyle = if (centerLabel.length <= 2) FontStyle.Italic else FontStyle.Normal,
                                        color = glyphColor,
                                        textDecoration = if (needsUnderline) TextDecoration.Underline else TextDecoration.None,
                                        shadow = if (isWild || isDarkStyle || isFlipCard || isNoMercyExtreme) centerShadow else null
                                    ),
                                    textAlign = TextAlign.Center,
                                    modifier = if (isWild || isFlipCard) {
                                        Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.Black.copy(alpha = 0.68f))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    } else {
                                        Modifier
                                    }
                                )
                            }
                            if (!subLabel.isNullOrBlank()) {
                                Text(
                                    text = subLabel,
                                    style = TextStyle(
                                        fontSize = 7.5.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (isWild || isFlipCard || isDarkStyle) Color.White else glyphColor,
                                        shadow = if (isWild || isDarkStyle) cornerShadow else null
                                    ),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassicSkipSymbol(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sw = size.minDimension * 0.19f
        val r = size.minDimension * 0.36f
        val off = Offset(size.width * 0.04f, size.height * 0.05f)
        // Offset drop shadow
        drawCircle(color = Color.Black.copy(alpha = 0.8f), radius = r, center = center + off, style = Stroke(width = sw))
        drawLine(
            color = Color.Black.copy(alpha = 0.8f),
            start = Offset(size.width * 0.25f, size.height * 0.75f) + off,
            end = Offset(size.width * 0.75f, size.height * 0.25f) + off,
            strokeWidth = sw,
            cap = StrokeCap.Butt
        )
        // Foreground classic prohibition glyph
        drawCircle(color = tint, radius = r, center = center, style = Stroke(width = sw))
        drawLine(
            color = tint,
            start = Offset(size.width * 0.25f, size.height * 0.75f),
            end = Offset(size.width * 0.75f, size.height * 0.25f),
            strokeWidth = sw,
            cap = StrokeCap.Butt
        )
    }
}

@Composable
private fun ClassicReverseSymbol(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        fun DrawScope.drawReverseArrows(color: Color, ox: Float, oy: Float) {
            // Top arrow pointing upper-right
            val top = Path().apply {
                moveTo(w * 0.18f + ox, h * 0.44f + oy)
                lineTo(w * 0.56f + ox, h * 0.44f + oy)
                lineTo(w * 0.56f + ox, h * 0.55f + oy)
                lineTo(w * 0.84f + ox, h * 0.35f + oy)
                lineTo(w * 0.56f + ox, h * 0.15f + oy)
                lineTo(w * 0.56f + ox, h * 0.26f + oy)
                lineTo(w * 0.26f + ox, h * 0.26f + oy)
                close()
            }
            // Bottom arrow pointing lower-left
            val bot = Path().apply {
                moveTo(w * 0.82f + ox, h * 0.56f + oy)
                lineTo(w * 0.44f + ox, h * 0.56f + oy)
                lineTo(w * 0.44f + ox, h * 0.45f + oy)
                lineTo(w * 0.16f + ox, h * 0.65f + oy)
                lineTo(w * 0.44f + ox, h * 0.85f + oy)
                lineTo(w * 0.44f + ox, h * 0.74f + oy)
                lineTo(w * 0.74f + ox, h * 0.74f + oy)
                close()
            }
            drawPath(top, color)
            drawPath(bot, color)
        }

        drawReverseArrows(Color.Black.copy(alpha = 0.82f), w * 0.045f, h * 0.05f)
        drawReverseArrows(tint, 0f, 0f)
    }
}

@Composable
private fun ClassicDrawFanBadge(label: String, isWild: Boolean, tint: Color, cardWidth: Dp) {
    val isFourFan = label == "+4" || label == "+6" || label == "+10"
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(modifier = Modifier.size(cardWidth * 0.52f)) {
            val w = size.width
            val h = size.height

            fun DrawScope.miniCard(cx: Float, cy: Float, cw: Float, ch: Float, col: Color, angle: Float) {
                rotate(angle, pivot = Offset(cx, cy)) {
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.55f),
                        topLeft = Offset(cx - cw / 2f + 1.5f, cy - ch / 2f + 2f),
                        size = Size(cw, ch),
                        cornerRadius = CornerRadius(3.5f, 3.5f)
                    )
                    drawRoundRect(
                        color = col,
                        topLeft = Offset(cx - cw / 2f, cy - ch / 2f),
                        size = Size(cw, ch),
                        cornerRadius = CornerRadius(3.5f, 3.5f)
                    )
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(cx - cw / 2f, cy - ch / 2f),
                        size = Size(cw, ch),
                        cornerRadius = CornerRadius(3.5f, 3.5f),
                        style = Stroke(width = 2.2f)
                    )
                }
            }

            if (isFourFan || isWild) {
                miniCard(w * 0.28f, h * 0.62f, w * 0.34f, h * 0.52f, CardGreen, -16f)
                miniCard(w * 0.44f, h * 0.48f, w * 0.34f, h * 0.52f, CardBlue, -5f)
                miniCard(w * 0.58f, h * 0.56f, w * 0.34f, h * 0.52f, CardYellow, 8f)
                miniCard(w * 0.72f, h * 0.38f, w * 0.34f, h * 0.52f, CardRed, 16f)
            } else {
                miniCard(w * 0.36f, h * 0.56f, w * 0.40f, h * 0.58f, tint, -10f)
                miniCard(w * 0.62f, h * 0.42f, w * 0.40f, h * 0.58f, tint, 12f)
            }
        }
        Text(
            text = label,
            style = TextStyle(
                fontSize = if (label.length >= 3) 12.sp else 14.sp,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                color = if (isWild) Color.White else tint,
                shadow = Shadow(color = Color.Black.copy(alpha = 0.85f), offset = Offset(1.5f, 2f), blurRadius = 1f)
            ),
            modifier = if (isWild) {
                Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 5.dp)
            } else {
                Modifier
            }
        )
    }
}

@Composable
private fun DiscardAllFanBadge(tint: Color, cardWidth: Dp) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(modifier = Modifier.size(cardWidth * 0.48f)) {
            val w = size.width
            val h = size.height
            listOf(-20f to -0.14f, 0f to 0f, 20f to 0.14f).forEach { (deg, dx) ->
                val cx = w * (0.5f + dx)
                rotate(deg, pivot = Offset(cx, h * 0.55f)) {
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(cx - w * 0.18f, h * 0.16f),
                        size = Size(w * 0.36f, h * 0.62f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(cx - w * 0.18f, h * 0.16f),
                        size = Size(w * 0.36f, h * 0.62f),
                        cornerRadius = CornerRadius(4f, 4f),
                        style = Stroke(2f)
                    )
                }
            }
        }
        Text(
            text = "ALL",
            style = TextStyle(
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                color = tint,
                shadow = Shadow(Color.Black.copy(alpha = 0.8f), Offset(1f, 1.5f), 1f)
            )
        )
    }
}

@Composable
fun WildColorPickerDialog(
    title: String = "Pilih Warna Aktif",
    colors: List<PartyCardColor>,
    onSelect: (PartyCardColor) -> Unit
) {
    AlertDialog(
        onDismissRequest = {},
        containerColor = GlassFillElevated,
        title = { Text(title, color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Pilih warna untuk melanjutkan permainan:", color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    colors.take(2).forEach { c ->
                        ColorChoiceTile(c, Modifier.weight(1f)) { onSelect(c) }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    colors.drop(2).take(2).forEach { c ->
                        ColorChoiceTile(c, Modifier.weight(1f)) { onSelect(c) }
                    }
                }
            }
        },
        confirmButton = {}
    )
}

@Composable
private fun ColorChoiceTile(
    cardColor: PartyCardColor,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(54.dp)
            .testTag("pick_color_${cardColor.name.lowercase()}"),
        shape = RoundedCornerShape(16.dp),
        color = cardColor.color,
        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = cardColor.displayName,
                style = TextStyle(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    shadow = Shadow(Color.Black.copy(alpha = 0.75f), Offset(1f, 1.5f), 1f)
                )
            )
        }
    }
}
