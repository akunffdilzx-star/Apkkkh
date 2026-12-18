package com.example.games.poker

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun PlayingCardView(
    card: PlayingCard?,
    isFaceDown: Boolean = false,
    highlightWin: Boolean = false,
    isSelected: Boolean = false,
    width: Dp = 56.dp,
    height: Dp = 80.dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(9.dp)

    if (card == null && !isFaceDown) {
        Box(
            modifier = modifier
                .width(width)
                .height(height)
                .clip(shape)
                .background(Color.Black.copy(alpha = 0.22f))
                .border(1.2.dp, Color.White.copy(alpha = 0.25f), shape)
        )
        return
    }

    if (isFaceDown) {
        Box(
            modifier = modifier
                .width(width)
                .height(height)
                .shadow(4.dp, shape)
                .clip(shape)
                .background(Color.White)
                .padding(3.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF991B1B), Color(0xFF7F1D1D))))
                .semantics { contentDescription = "Kartu poker tertutup" }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 12f
                var x = -size.height
                while (x < size.width + size.height) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.22f),
                        start = Offset(x, 0f),
                        end = Offset(x + size.height, size.height),
                        strokeWidth = 1.4f
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.22f),
                        start = Offset(x, size.height),
                        end = Offset(x + size.height, 0f),
                        strokeWidth = 1.4f
                    )
                    x += step
                }
            }
        }
        return
    }

    val safeCard = card!!
    val ink = if (safeCard.suit.isRed) Color(0xFFC81D25) else Color(0xFF141414)
    val cornerFont = (width.value * 0.23f).coerceIn(10f, 15f).sp
    val centerFont = (width.value * 0.44f).coerceIn(18f, 30f).sp

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .graphicsLayer {
                translationY = if (isSelected) -14f else 0f
            }
            .shadow(if (highlightWin || isSelected) 10.dp else 4.dp, shape)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    if (isSelected) listOf(Color(0xFFECFEFF), Color(0xFFCFFAFE))
                    else listOf(Color(0xFFFFFFFF), Color(0xFFF6F2EB))
                )
            )
            .border(
                width = if (highlightWin || isSelected) 2.5.dp else 1.dp,
                color = when {
                    isSelected -> Color(0xFF06B6D4)
                    highlightWin -> Color(0xFFFACC15)
                    else -> Color(0xFFCBD5E1)
                },
                shape = shape
            )
            .semantics { contentDescription = "Kartu ${safeCard.rank.label} ${safeCard.suit.displayName}${if (isSelected) ", dipilih" else ""}" }
    ) {
        // Top-left index
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 4.dp, top = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = safeCard.rank.label,
                fontSize = cornerFont,
                fontWeight = FontWeight.ExtraBold,
                color = ink,
                lineHeight = cornerFont
            )
            Text(
                text = safeCard.suit.symbol,
                fontSize = (cornerFont.value * 0.9f).sp,
                color = ink,
                lineHeight = cornerFont
            )
        }

        // Center large suit emblem
        Text(
            text = safeCard.suit.symbol,
            fontSize = centerFont,
            color = ink,
            modifier = Modifier.align(Alignment.Center)
        )

        // Bottom-right rotated index
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 4.dp, bottom = 2.dp)
                .graphicsLayer { rotationZ = 180f },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = safeCard.rank.label,
                fontSize = cornerFont,
                fontWeight = FontWeight.ExtraBold,
                color = ink,
                lineHeight = cornerFont
            )
        }
    }
}

@Composable
fun PokerChipBadge(
    amount: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.55f))
            .border(1.dp, Color(0xFFFACC15).copy(alpha = 0.75f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(Color(0xFFDC2626))
                .border(1.5.dp, Color.White, CircleShape)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = "$amount",
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFFFEF08A)
        )
    }
}
