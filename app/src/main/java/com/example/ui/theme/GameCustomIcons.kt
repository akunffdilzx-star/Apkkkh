package com.example.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.data.GameId

@Composable
fun GameCustomIcon(
    gameId: GameId,
    modifier: Modifier = Modifier.size(34.dp)
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (gameId) {
                GameId.CHESS -> {
                    // Checkered mini board behind white chess crown/king silhouette
                    val boardSize = w * 0.86f
                    val ox = (w - boardSize) / 2f
                    val oy = (h - boardSize) / 2f
                    val cell = boardSize / 2f
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.22f),
                        topLeft = Offset(ox, oy),
                        size = Size(boardSize, boardSize),
                        cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
                    )
                    drawRect(Color.White.copy(alpha = 0.25f), Offset(ox, oy), Size(cell, cell))
                    drawRect(Color.White.copy(alpha = 0.25f), Offset(ox + cell, oy + cell), Size(cell, cell))

                    // Chess Knight / Crown piece
                    val knight = Path().apply {
                        moveTo(w * 0.26f, h * 0.82f)
                        lineTo(w * 0.74f, h * 0.82f)
                        lineTo(w * 0.68f, h * 0.68f)
                        cubicTo(w * 0.68f, h * 0.50f, w * 0.75f, h * 0.34f, w * 0.62f, h * 0.20f)
                        lineTo(w * 0.52f, h * 0.14f)
                        lineTo(w * 0.48f, h * 0.24f)
                        lineTo(w * 0.26f, h * 0.36f)
                        lineTo(w * 0.31f, h * 0.47f)
                        lineTo(w * 0.48f, h * 0.43f)
                        lineTo(w * 0.34f, h * 0.68f)
                        close()
                    }
                    drawPath(knight, color = Color.White)
                    drawCircle(Color(0xFF1E3A8A), radius = w * 0.045f, center = Offset(w * 0.42f, h * 0.32f))
                }

                GameId.WORD_GUESS -> {
                    // Two chained letter tiles ("D" -> "A") with arrow link
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(w * 0.08f, h * 0.18f),
                        size = Size(w * 0.42f, h * 0.46f),
                        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
                    )
                    drawRoundRect(
                        color = Color(0xFFFEF08A),
                        topLeft = Offset(w * 0.50f, h * 0.38f),
                        size = Size(w * 0.42f, h * 0.46f),
                        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
                    )
                    // Letter "D" on top-left tile
                    val dPath = Path().apply {
                        moveTo(w * 0.20f, h * 0.28f)
                        lineTo(w * 0.20f, h * 0.54f)
                        lineTo(w * 0.29f, h * 0.54f)
                        cubicTo(w * 0.40f, h * 0.54f, w * 0.40f, h * 0.28f, w * 0.29f, h * 0.28f)
                        close()
                    }
                    drawPath(dPath, color = Color(0xFF0F766E), style = Stroke(width = w * 0.065f, cap = StrokeCap.Round))
                    // Letter "A" on bottom-right tile
                    val aPath = Path().apply {
                        moveTo(w * 0.62f, h * 0.74f)
                        lineTo(w * 0.71f, h * 0.48f)
                        lineTo(w * 0.80f, h * 0.74f)
                        moveTo(w * 0.65f, h * 0.65f)
                        lineTo(w * 0.77f, h * 0.65f)
                    }
                    drawPath(aPath, color = Color(0xFF0F172A), style = Stroke(width = w * 0.065f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }

                GameId.UNO -> {
                    // Fanned classic Red & Blue/Yellow cards with white oval
                    rotate(degrees = -14f, pivot = Offset(w * 0.40f, h * 0.62f)) {
                        drawRoundRect(
                            color = Color(0xFF2563EB),
                            topLeft = Offset(w * 0.14f, h * 0.14f),
                            size = Size(w * 0.48f, h * 0.70f),
                            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
                        )
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(w * 0.14f, h * 0.14f),
                            size = Size(w * 0.48f, h * 0.70f),
                            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                            style = Stroke(width = w * 0.055f)
                        )
                    }
                    rotate(degrees = 12f, pivot = Offset(w * 0.62f, h * 0.62f)) {
                        drawRoundRect(
                            color = Color(0xFFDC2626),
                            topLeft = Offset(w * 0.36f, h * 0.14f),
                            size = Size(w * 0.48f, h * 0.72f),
                            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
                        )
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(w * 0.36f, h * 0.14f),
                            size = Size(w * 0.48f, h * 0.72f),
                            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                            style = Stroke(width = w * 0.055f)
                        )
                        drawOval(
                            color = Color.White.copy(alpha = 0.92f),
                            topLeft = Offset(w * 0.42f, h * 0.28f),
                            size = Size(w * 0.36f, h * 0.44f)
                        )
                        drawOval(
                            color = Color(0xFFFACC15),
                            topLeft = Offset(w * 0.47f, h * 0.35f),
                            size = Size(w * 0.26f, h * 0.30f)
                        )
                    }
                }

                GameId.UNO_FLIP -> {
                    // Split Light/Dark card with flip arc arrows
                    drawRoundRect(
                        brush = Brush.linearGradient(listOf(Color.White, Color(0xFF38BDF8))),
                        topLeft = Offset(w * 0.18f, h * 0.12f),
                        size = Size(w * 0.64f, h * 0.38f),
                        cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
                    )
                    drawRoundRect(
                        brush = Brush.linearGradient(listOf(Color(0xFF1E1B4B), Color(0xFFEC4899))),
                        topLeft = Offset(w * 0.18f, h * 0.50f),
                        size = Size(w * 0.64f, h * 0.38f),
                        cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = w * 0.22f,
                        center = Offset(w * 0.50f, h * 0.50f),
                        style = Stroke(width = w * 0.075f)
                    )
                    // Flip arrowheads
                    drawCircle(Color(0xFF0F172A), radius = w * 0.09f, center = Offset(w * 0.50f, h * 0.50f))
                }

                GameId.UNO_NO_MERCY -> {
                    // Dark crimson +10 extreme card with electric spark
                    drawRoundRect(
                        brush = Brush.linearGradient(listOf(Color(0xFF111827), Color(0xFF991B1B))),
                        topLeft = Offset(w * 0.18f, h * 0.10f),
                        size = Size(w * 0.64f, h * 0.80f),
                        cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
                    )
                    drawRoundRect(
                        color = Color(0xFFFCA5A5),
                        topLeft = Offset(w * 0.18f, h * 0.10f),
                        size = Size(w * 0.64f, h * 0.80f),
                        cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                        style = Stroke(width = w * 0.055f)
                    )
                    // Lightning bolt inside
                    val bolt = Path().apply {
                        moveTo(w * 0.56f, h * 0.22f)
                        lineTo(w * 0.36f, h * 0.52f)
                        lineTo(w * 0.50f, h * 0.52f)
                        lineTo(w * 0.42f, h * 0.78f)
                        lineTo(w * 0.66f, h * 0.46f)
                        lineTo(w * 0.51f, h * 0.46f)
                        close()
                    }
                    drawPath(bolt, color = Color(0xFFFACC15))
                }

                GameId.DRAW_GUESS -> {
                    // Artist paint palette with colorful dabs + diagonal paintbrush
                    drawOval(
                        color = Color.White,
                        topLeft = Offset(w * 0.10f, h * 0.20f),
                        size = Size(w * 0.74f, h * 0.64f)
                    )
                    drawCircle(Color(0xFFEC4899), radius = w * 0.075f, center = Offset(w * 0.28f, h * 0.42f))
                    drawCircle(Color(0xFFFACC15), radius = w * 0.075f, center = Offset(w * 0.44f, h * 0.32f))
                    drawCircle(Color(0xFF22C55E), radius = w * 0.075f, center = Offset(w * 0.62f, h * 0.38f))
                    drawCircle(Color(0xFF3B82F6), radius = w * 0.075f, center = Offset(w * 0.34f, h * 0.64f))
                    // Diagonal brush handle
                    drawLine(
                        color = Color(0xFF7C2D12),
                        start = Offset(w * 0.52f, h * 0.68f),
                        end = Offset(w * 0.88f, h * 0.18f),
                        strokeWidth = w * 0.09f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(Color(0xFF06B6D4), radius = w * 0.08f, center = Offset(w * 0.50f, h * 0.70f))
                }

                GameId.POKER -> {
                    // White playing card with crisp Spade + overlapping red casino chip
                    rotate(degrees = -10f, pivot = Offset(w * 0.44f, h * 0.52f)) {
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(w * 0.16f, h * 0.12f),
                            size = Size(w * 0.56f, h * 0.76f),
                            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
                        )
                        // Spade emblem in center of card
                        val spade = Path().apply {
                            moveTo(w * 0.44f, h * 0.28f)
                            cubicTo(w * 0.28f, h * 0.44f, w * 0.26f, h * 0.58f, w * 0.40f, h * 0.56f)
                            lineTo(w * 0.37f, h * 0.68f)
                            lineTo(w * 0.51f, h * 0.68f)
                            lineTo(w * 0.48f, h * 0.56f)
                            cubicTo(w * 0.62f, h * 0.58f, w * 0.60f, h * 0.44f, w * 0.44f, h * 0.28f)
                            close()
                        }
                        drawPath(spade, color = Color(0xFF141414))
                    }
                    // Overlapping red & gold casino chip
                    drawCircle(Color(0xFFDC2626), radius = w * 0.20f, center = Offset(w * 0.72f, h * 0.68f))
                    drawCircle(Color.White, radius = w * 0.20f, center = Offset(w * 0.72f, h * 0.68f), style = Stroke(width = w * 0.055f))
                    drawCircle(Color(0xFFFACC15), radius = w * 0.10f, center = Offset(w * 0.72f, h * 0.68f), style = Stroke(width = w * 0.04f))
                }
            }
        }
    }
}
