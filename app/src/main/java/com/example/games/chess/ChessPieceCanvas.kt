package com.example.games.chess

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Authentic Staunton / Cburnett-inspired vector chess pieces.
 * Ivory pieces use dark charcoal outlines (#141414) and ebony pieces use subtle
 * warm-ivory interior highlights (#EAE4D7) for instant tournament clarity.
 */
@Composable
fun ChessPieceVector(
    piece: ChessPiece,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val isWhite = piece.color == PieceColor.WHITE
        val fillBrush = if (isWhite) {
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFFFFFFFF),
                    0.55f to Color(0xFFF4EFE6),
                    1.0f to Color(0xFFDDD3C2)
                )
            )
        } else {
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF423E3B),
                    0.45f to Color(0xFF23201E),
                    1.0f to Color(0xFF0E0D0C)
                )
            )
        }
        val outline = Color(0xFF141414)
        val detailStroke = if (isWhite) Color(0xFF1C1917) else Color(0xFFE6DFD3)
        val accentHighlight = if (isWhite) Color.White.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.16f)

        val w = size.width
        val h = size.height
        val sw = (w * 0.042f).coerceIn(1.4f, 3.8f)

        // Grounded felt contact shadow under each Staunton piece
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color.Black.copy(alpha = 0.42f), Color.Transparent),
                center = Offset(w * 0.50f, h * 0.90f),
                radius = w * 0.36f
            ),
            topLeft = Offset(w * 0.14f, h * 0.83f),
            size = Size(w * 0.72f, h * 0.13f)
        )

        when (piece.type) {
            PieceType.PAWN -> drawStauntonPawn(w, h, fillBrush, outline, detailStroke, accentHighlight, sw)
            PieceType.ROOK -> drawStauntonRook(w, h, fillBrush, outline, detailStroke, sw)
            PieceType.KNIGHT -> drawStauntonKnight(w, h, fillBrush, outline, detailStroke, isWhite, sw)
            PieceType.BISHOP -> drawStauntonBishop(w, h, fillBrush, outline, detailStroke, accentHighlight, sw)
            PieceType.QUEEN -> drawStauntonQueen(w, h, fillBrush, outline, detailStroke, sw)
            PieceType.KING -> drawStauntonKing(w, h, fillBrush, outline, detailStroke, isWhite, sw)
        }
    }
}

private fun DrawScope.drawPiecePath(
    path: Path,
    fill: Brush,
    outline: Color,
    sw: Float
) {
    drawPath(path = path, brush = fill)
    drawPath(
        path = path,
        color = outline,
        style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawStauntonBase(
    w: Float,
    h: Float,
    fill: Brush,
    outline: Color,
    detail: Color,
    sw: Float,
    halfWidthFactor: Float = 0.31f
) {
    val left = w * (0.5f - halfWidthFactor)
    val right = w * (0.5f + halfWidthFactor)
    val basePath = Path().apply {
        moveTo(left, h * 0.88f)
        lineTo(right, h * 0.88f)
        lineTo(right - w * 0.02f, h * 0.80f)
        quadraticTo(w * 0.50f, h * 0.77f, left + w * 0.02f, h * 0.80f)
        close()
    }
    drawPiecePath(basePath, fill, outline, sw)
    drawLine(
        color = detail.copy(alpha = 0.85f),
        start = Offset(left + w * 0.05f, h * 0.84f),
        end = Offset(right - w * 0.05f, h * 0.84f),
        strokeWidth = sw * 0.62f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawStauntonPawn(
    w: Float,
    h: Float,
    fill: Brush,
    outline: Color,
    detail: Color,
    highlight: Color,
    sw: Float
) {
    // Broad tapered stem + collar
    val body = Path().apply {
        moveTo(w * 0.25f, h * 0.88f)
        cubicTo(w * 0.24f, h * 0.74f, w * 0.36f, h * 0.66f, w * 0.40f, h * 0.50f)
        lineTo(w * 0.60f, h * 0.50f)
        cubicTo(w * 0.64f, h * 0.66f, w * 0.76f, h * 0.74f, w * 0.75f, h * 0.88f)
        close()
    }
    drawPiecePath(body, fill, outline, sw)

    // Collar disc
    drawRoundRect(
        brush = fill,
        topLeft = Offset(w * 0.32f, h * 0.43f),
        size = Size(w * 0.36f, h * 0.07f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
    )
    drawRoundRect(
        color = outline,
        topLeft = Offset(w * 0.32f, h * 0.43f),
        size = Size(w * 0.36f, h * 0.07f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
        style = Stroke(width = sw * 0.85f)
    )

    // Head sphere
    val headCenter = Offset(w * 0.50f, h * 0.31f)
    val headRadius = w * 0.145f
    drawCircle(brush = fill, radius = headRadius, center = headCenter)
    drawCircle(color = outline, radius = headRadius, center = headCenter, style = Stroke(width = sw))
    drawCircle(color = highlight, radius = headRadius * 0.28f, center = Offset(w * 0.45f, h * 0.26f))

    drawLine(
        color = detail.copy(alpha = 0.85f),
        start = Offset(w * 0.29f, h * 0.83f),
        end = Offset(w * 0.71f, h * 0.83f),
        strokeWidth = sw * 0.65f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawStauntonRook(
    w: Float,
    h: Float,
    fill: Brush,
    outline: Color,
    detail: Color,
    sw: Float
) {
    // Classic crenellated Staunton tower
    val tower = Path().apply {
        moveTo(w * 0.20f, h * 0.88f)
        lineTo(w * 0.80f, h * 0.88f)
        lineTo(w * 0.78f, h * 0.79f)
        lineTo(w * 0.70f, h * 0.73f)
        lineTo(w * 0.66f, h * 0.37f)
        lineTo(w * 0.75f, h * 0.30f)
        lineTo(w * 0.75f, h * 0.15f)
        lineTo(w * 0.64f, h * 0.15f)
        lineTo(w * 0.64f, h * 0.23f)
        lineTo(w * 0.56f, h * 0.23f)
        lineTo(w * 0.56f, h * 0.15f)
        lineTo(w * 0.44f, h * 0.15f)
        lineTo(w * 0.44f, h * 0.23f)
        lineTo(w * 0.36f, h * 0.23f)
        lineTo(w * 0.36f, h * 0.15f)
        lineTo(w * 0.25f, h * 0.15f)
        lineTo(w * 0.25f, h * 0.30f)
        lineTo(w * 0.34f, h * 0.37f)
        lineTo(w * 0.30f, h * 0.73f)
        lineTo(w * 0.22f, h * 0.79f)
        close()
    }
    drawPiecePath(tower, fill, outline, sw)

    // Parapet & pedestal detail lines
    drawLine(detail, Offset(w * 0.25f, h * 0.30f), Offset(w * 0.75f, h * 0.30f), strokeWidth = sw * 0.70f, cap = StrokeCap.Round)
    drawLine(detail, Offset(w * 0.34f, h * 0.37f), Offset(w * 0.66f, h * 0.37f), strokeWidth = sw * 0.65f, cap = StrokeCap.Round)
    drawLine(detail, Offset(w * 0.30f, h * 0.73f), Offset(w * 0.70f, h * 0.73f), strokeWidth = sw * 0.65f, cap = StrokeCap.Round)
    drawLine(detail, Offset(w * 0.23f, h * 0.80f), Offset(w * 0.77f, h * 0.80f), strokeWidth = sw * 0.62f, cap = StrokeCap.Round)
    drawLine(detail.copy(alpha = 0.7f), Offset(w * 0.24f, h * 0.84f), Offset(w * 0.76f, h * 0.84f), strokeWidth = sw * 0.55f, cap = StrokeCap.Round)
}

private fun DrawScope.drawStauntonKnight(
    w: Float,
    h: Float,
    fill: Brush,
    outline: Color,
    detail: Color,
    isWhite: Boolean,
    sw: Float
) {
    // Sculpted Cburnett Staunton horse silhouette facing left
    val knight = Path().apply {
        moveTo(w * 0.21f, h * 0.84f)
        // Chest & jaw base up to muzzle
        lineTo(w * 0.34f, h * 0.66f)
        cubicTo(w * 0.38f, h * 0.58f, w * 0.45f, h * 0.50f, w * 0.49f, h * 0.44f)
        // Lower lip & chin
        cubicTo(w * 0.43f, h * 0.44f, w * 0.35f, h * 0.50f, w * 0.28f, h * 0.51f)
        cubicTo(w * 0.21f, h * 0.51f, w * 0.19f, h * 0.44f, w * 0.22f, h * 0.37f)
        // Bridge of nose & forehead
        cubicTo(w * 0.27f, h * 0.27f, w * 0.36f, h * 0.20f, w * 0.43f, h * 0.17f)
        // Carved upright ear
        lineTo(w * 0.44f, h * 0.09f)
        lineTo(w * 0.51f, h * 0.15f)
        // Arching mane down the back to pedestal
        cubicTo(w * 0.68f, h * 0.18f, w * 0.79f, h * 0.36f, w * 0.78f, h * 0.68f)
        lineTo(w * 0.79f, h * 0.84f)
        close()
    }
    drawPiecePath(knight, fill, outline, sw)

    // Flowing mane ridge
    val mane = Path().apply {
        moveTo(w * 0.54f, h * 0.19f)
        cubicTo(w * 0.66f, h * 0.26f, w * 0.72f, h * 0.44f, w * 0.70f, h * 0.70f)
    }
    drawPath(mane, color = detail.copy(alpha = 0.82f), style = Stroke(width = sw * 0.72f, cap = StrokeCap.Round))

    // Jaw contour
    val jaw = Path().apply {
        moveTo(w * 0.48f, h * 0.41f)
        quadraticTo(w * 0.43f, h * 0.37f, w * 0.39f, h * 0.40f)
    }
    drawPath(jaw, color = detail.copy(alpha = 0.65f), style = Stroke(width = sw * 0.60f, cap = StrokeCap.Round))

    // Eye & nostril
    drawCircle(color = detail, radius = w * 0.032f, center = Offset(w * 0.38f, h * 0.28f))
    if (isWhite) {
        drawCircle(color = Color.White, radius = w * 0.011f, center = Offset(w * 0.374f, h * 0.273f))
    }
    drawOval(
        color = detail,
        topLeft = Offset(w * 0.23f, h * 0.42f),
        size = Size(w * 0.055f, h * 0.034f)
    )

    drawStauntonBase(w, h, fill, outline, detail, sw, halfWidthFactor = 0.31f)
}

private fun DrawScope.drawStauntonBishop(
    w: Float,
    h: Float,
    fill: Brush,
    outline: Color,
    detail: Color,
    highlight: Color,
    sw: Float
) {
    // Classic sweeping bishop pedestal ribbons
    val body = Path().apply {
        moveTo(w * 0.22f, h * 0.86f)
        cubicTo(w * 0.28f, h * 0.76f, w * 0.36f, h * 0.73f, w * 0.39f, h * 0.56f)
        lineTo(w * 0.61f, h * 0.56f)
        cubicTo(w * 0.64f, h * 0.73f, w * 0.72f, h * 0.76f, w * 0.78f, h * 0.86f)
        close()
    }
    drawPiecePath(body, fill, outline, sw)

    // Slotted miter head
    val miter = Path().apply {
        moveTo(w * 0.50f, h * 0.17f)
        cubicTo(w * 0.66f, h * 0.26f, w * 0.71f, h * 0.44f, w * 0.62f, h * 0.55f)
        lineTo(w * 0.38f, h * 0.55f)
        cubicTo(w * 0.29f, h * 0.44f, w * 0.34f, h * 0.26f, w * 0.50f, h * 0.17f)
        close()
    }
    drawPiecePath(miter, fill, outline, sw)

    // Collar bands
    drawRoundRect(
        brush = fill,
        topLeft = Offset(w * 0.32f, h * 0.52f),
        size = Size(w * 0.36f, h * 0.065f),
        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
    )
    drawRoundRect(
        color = outline,
        topLeft = Offset(w * 0.32f, h * 0.52f),
        size = Size(w * 0.36f, h * 0.065f),
        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
        style = Stroke(width = sw * 0.85f)
    )

    // Diagonal miter slash + cross emblem
    drawLine(
        color = detail,
        start = Offset(w * 0.50f, h * 0.31f),
        end = Offset(w * 0.50f, h * 0.45f),
        strokeWidth = sw * 0.85f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = detail,
        start = Offset(w * 0.43f, h * 0.38f),
        end = Offset(w * 0.57f, h * 0.38f),
        strokeWidth = sw * 0.85f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = highlight,
        start = Offset(w * 0.39f, h * 0.33f),
        end = Offset(w * 0.44f, h * 0.26f),
        strokeWidth = sw * 0.55f,
        cap = StrokeCap.Round
    )

    // Top finial orb
    drawCircle(brush = fill, radius = w * 0.058f, center = Offset(w * 0.50f, h * 0.13f))
    drawCircle(color = outline, radius = w * 0.058f, center = Offset(w * 0.50f, h * 0.13f), style = Stroke(width = sw * 0.85f))

    drawStauntonBase(w, h, fill, outline, detail, sw, halfWidthFactor = 0.29f)
}

private fun DrawScope.drawStauntonQueen(
    w: Float,
    h: Float,
    fill: Brush,
    outline: Color,
    detail: Color,
    sw: Float
) {
    // 5-pointed iconic Cburnett Queen coronet
    val crown = Path().apply {
        moveTo(w * 0.24f, h * 0.72f)
        lineTo(w * 0.13f, h * 0.28f)
        lineTo(w * 0.32f, h * 0.47f)
        lineTo(w * 0.31f, h * 0.19f)
        lineTo(w * 0.44f, h * 0.43f)
        lineTo(w * 0.50f, h * 0.14f)
        lineTo(w * 0.56f, h * 0.43f)
        lineTo(w * 0.69f, h * 0.19f)
        lineTo(w * 0.68f, h * 0.47f)
        lineTo(w * 0.87f, h * 0.28f)
        lineTo(w * 0.76f, h * 0.72f)
        close()
    }
    drawPiecePath(crown, fill, outline, sw)

    // 5 beaded crown pearls
    val pearls = listOf(
        Offset(w * 0.13f, h * 0.25f),
        Offset(w * 0.31f, h * 0.16f),
        Offset(w * 0.50f, h * 0.11f),
        Offset(w * 0.69f, h * 0.16f),
        Offset(w * 0.87f, h * 0.25f)
    )
    pearls.forEach { pt ->
        drawCircle(brush = fill, radius = w * 0.048f, center = pt)
        drawCircle(color = outline, radius = w * 0.048f, center = pt, style = Stroke(width = sw * 0.8f))
    }

    // Double arched collar lines
    val arch1 = Path().apply {
        moveTo(w * 0.24f, h * 0.70f)
        quadraticTo(w * 0.50f, h * 0.62f, w * 0.76f, h * 0.70f)
    }
    val arch2 = Path().apply {
        moveTo(w * 0.23f, h * 0.77f)
        quadraticTo(w * 0.50f, h * 0.70f, w * 0.77f, h * 0.77f)
    }
    drawPath(arch1, color = detail.copy(alpha = 0.85f), style = Stroke(width = sw * 0.65f, cap = StrokeCap.Round))
    drawPath(arch2, color = detail.copy(alpha = 0.85f), style = Stroke(width = sw * 0.65f, cap = StrokeCap.Round))

    drawStauntonBase(w, h, fill, outline, detail, sw, halfWidthFactor = 0.31f)
}

private fun DrawScope.drawStauntonKing(
    w: Float,
    h: Float,
    fill: Brush,
    outline: Color,
    detail: Color,
    isWhite: Boolean,
    sw: Float
) {
    // Classic King cross finial at top
    val crossPaintColor = if (isWhite) Color(0xFF141414) else Color(0xFF23201E)
    drawLine(
        color = outline,
        start = Offset(w * 0.50f, h * 0.07f),
        end = Offset(w * 0.50f, h * 0.27f),
        strokeWidth = sw * 1.45f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = outline,
        start = Offset(w * 0.40f, h * 0.14f),
        end = Offset(w * 0.60f, h * 0.14f),
        strokeWidth = sw * 1.45f,
        cap = StrokeCap.Round
    )
    if (!isWhite) {
        drawLine(
            color = detail.copy(alpha = 0.75f),
            start = Offset(w * 0.50f, h * 0.09f),
            end = Offset(w * 0.50f, h * 0.24f),
            strokeWidth = sw * 0.55f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = detail.copy(alpha = 0.75f),
            start = Offset(w * 0.42f, h * 0.14f),
            end = Offset(w * 0.58f, h * 0.14f),
            strokeWidth = sw * 0.55f,
            cap = StrokeCap.Round
        )
    } else {
        drawLine(
            color = crossPaintColor,
            start = Offset(w * 0.50f, h * 0.07f),
            end = Offset(w * 0.50f, h * 0.27f),
            strokeWidth = sw * 0.9f,
            cap = StrokeCap.Round
        )
    }

    // Center imperial arch behind side lobes
    val centerArch = Path().apply {
        moveTo(w * 0.40f, h * 0.42f)
        cubicTo(w * 0.40f, h * 0.25f, w * 0.60f, h * 0.25f, w * 0.60f, h * 0.42f)
        close()
    }
    drawPiecePath(centerArch, fill, outline, sw)

    // Broad two-lobed Staunton King body
    val body = Path().apply {
        moveTo(w * 0.24f, h * 0.76f)
        cubicTo(w * 0.12f, h * 0.54f, w * 0.16f, h * 0.31f, w * 0.36f, h * 0.32f)
        quadraticTo(w * 0.46f, h * 0.33f, w * 0.50f, h * 0.42f)
        quadraticTo(w * 0.54f, h * 0.33f, w * 0.64f, h * 0.32f)
        cubicTo(w * 0.84f, h * 0.31f, w * 0.88f, h * 0.54f, w * 0.76f, h * 0.76f)
        close()
    }
    drawPiecePath(body, fill, outline, sw)

    // Center seam + twin collar arcs
    drawLine(
        color = detail.copy(alpha = 0.85f),
        start = Offset(w * 0.50f, h * 0.42f),
        end = Offset(w * 0.50f, h * 0.68f),
        strokeWidth = sw * 0.62f,
        cap = StrokeCap.Round
    )
    val band1 = Path().apply {
        moveTo(w * 0.25f, h * 0.69f)
        quadraticTo(w * 0.50f, h * 0.61f, w * 0.75f, h * 0.69f)
    }
    val band2 = Path().apply {
        moveTo(w * 0.23f, h * 0.76f)
        quadraticTo(w * 0.50f, h * 0.68f, w * 0.77f, h * 0.76f)
    }
    drawPath(band1, color = detail.copy(alpha = 0.88f), style = Stroke(width = sw * 0.65f, cap = StrokeCap.Round))
    drawPath(band2, color = detail.copy(alpha = 0.88f), style = Stroke(width = sw * 0.65f, cap = StrokeCap.Round))

    drawStauntonBase(w, h, fill, outline, detail, sw, halfWidthFactor = 0.31f)
}
