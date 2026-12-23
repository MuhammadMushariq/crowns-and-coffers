package com.example.crownsandcoffers.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Small outline icons drawn in code (2dp strokes, per DESIGN.md), on a 24×24 grid.
 * No icon library needed — material-icons isn't bundled with Material 3 anymore.
 */
enum class CcIcon {
    Close, Plus, Minus, Back,
    // Board spaces
    Hammer, Target, Sword, Scroll, Eye, Coin, Bank, Lock, Trophy, Flame,
    // Bottom nav
    Grid, Shield, Flag, Cards,
    Castle, Crown, Pause,
}

@Composable
fun CcIconView(
    icon: CcIcon,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    strokeWidth: Dp = 2.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val u = this.size.width / 24f
        fun o(x: Float, y: Float) = Offset(x * u, y * u)
        val w = strokeWidth.toPx()
        val stroke = Stroke(width = w, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(tint, o(x1, y1), o(x2, y2), strokeWidth = w, cap = StrokeCap.Round)
        fun poly(vararg pts: Float, close: Boolean = false) {
            val p = Path()
            for (i in pts.indices step 2) {
                if (i == 0) p.moveTo(pts[i] * u, pts[i + 1] * u) else p.lineTo(pts[i] * u, pts[i + 1] * u)
            }
            if (close) p.close()
            drawPath(p, tint, style = stroke)
        }
        fun circle(cx: Float, cy: Float, r: Float) = drawCircle(tint, r * u, o(cx, cy), style = stroke)

        when (icon) {
            CcIcon.Close -> { line(6f, 6f, 18f, 18f); line(18f, 6f, 6f, 18f) }
            CcIcon.Plus -> { line(12f, 5f, 12f, 19f); line(5f, 12f, 19f, 12f) }
            CcIcon.Minus -> line(5f, 12f, 19f, 12f)
            CcIcon.Back -> poly(15f, 5f, 8f, 12f, 15f, 19f)

            CcIcon.Hammer -> { poly(12f, 4f, 20f, 12f, 17f, 15f, 9f, 7f, close = true); line(5f, 19f, 13f, 11f) }
            CcIcon.Target -> { circle(12f, 12f, 8f); circle(12f, 12f, 4f); drawCircle(tint, 1.2f * u, o(12f, 12f)) }
            CcIcon.Sword -> { line(6f, 18f, 19f, 5f); line(6f, 13f, 11f, 18f); line(4f, 20f, 7f, 17f) }
            CcIcon.Scroll -> {
                drawRoundRect(tint, o(6f, 4f), Size(12f * u, 16f * u),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f * u), style = stroke)
                line(9f, 9f, 15f, 9f); line(9f, 13f, 15f, 13f)
            }
            CcIcon.Eye -> { drawOval(tint, o(3f, 7f), Size(18f * u, 10f * u), style = stroke); circle(12f, 12f, 2.5f) }
            CcIcon.Coin -> { circle(12f, 12f, 8f); line(12f, 8f, 12f, 16f) }
            CcIcon.Bank -> {
                poly(3f, 10f, 12f, 4f, 21f, 10f)
                line(6f, 12f, 6f, 18f); line(10f, 12f, 10f, 18f); line(14f, 12f, 14f, 18f); line(18f, 12f, 18f, 18f)
                line(3f, 20f, 21f, 20f)
            }
            CcIcon.Lock -> {
                drawRoundRect(tint, o(5f, 11f), Size(14f * u, 9f * u),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f * u), style = stroke)
                val p = Path().apply {
                    moveTo(8f * u, 11f * u); lineTo(8f * u, 8f * u)
                    cubicTo(8f * u, 3f * u, 16f * u, 3f * u, 16f * u, 8f * u); lineTo(16f * u, 11f * u)
                }
                drawPath(p, tint, style = stroke)
            }
            CcIcon.Trophy -> {
                val p = Path().apply {
                    moveTo(7f * u, 4f * u); lineTo(17f * u, 4f * u); lineTo(17f * u, 9f * u)
                    quadraticTo(17f * u, 15f * u, 12f * u, 15f * u)
                    quadraticTo(7f * u, 15f * u, 7f * u, 9f * u); close()
                }
                drawPath(p, tint, style = stroke)
                line(12f, 15f, 12f, 19f); line(8f, 20f, 16f, 20f)
            }
            CcIcon.Grid -> {
                drawRoundRect(tint, o(4f, 4f), Size(16f * u, 16f * u),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f * u), style = stroke)
                line(4f, 10f, 20f, 10f); line(10f, 4f, 10f, 20f)
            }
            CcIcon.Shield -> poly(12f, 3f, 20f, 6f, 20f, 12f, 16f, 18f, 12f, 21f, 8f, 18f, 4f, 12f, 4f, 6f, close = true)
            CcIcon.Flag -> { line(5f, 21f, 5f, 4f); poly(5f, 4f, 16f, 4f, 14f, 8f, 16f, 12f, 5f, 12f) }
            CcIcon.Cards -> {
                drawRoundRect(tint, o(6f, 4f), Size(12f * u, 16f * u),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.5f * u), style = stroke)
                line(9f, 9f, 15f, 9f)
            }
            CcIcon.Castle -> poly(
                4f, 20f, 4f, 8f, 7f, 8f, 7f, 11f, 10f, 11f, 10f, 8f, 14f, 8f, 14f, 11f,
                17f, 11f, 17f, 8f, 20f, 8f, 20f, 20f, close = true,
            )
            CcIcon.Pause -> { line(9f, 6f, 9f, 18f); line(15f, 6f, 15f, 18f) }
            CcIcon.Crown -> {
                poly(3f, 18f, 5f, 7f, 9f, 12f, 12f, 5f, 15f, 12f, 19f, 7f, 21f, 18f, close = true)
                line(3f, 21f, 21f, 21f)
            }
            CcIcon.Flame -> {
                val p = Path().apply {
                    moveTo(12f * u, 3f * u)
                    cubicTo(15f * u, 7f * u, 18f * u, 9f * u, 18f * u, 13f * u)
                    cubicTo(18f * u, 17f * u, 15f * u, 20f * u, 12f * u, 20f * u)
                    cubicTo(9f * u, 20f * u, 6f * u, 17f * u, 6f * u, 13f * u)
                    cubicTo(6f * u, 10f * u, 8f * u, 9f * u, 9f * u, 7f * u)
                    cubicTo(10f * u, 9f * u, 11f * u, 9f * u, 12f * u, 10f * u)
                    cubicTo(12f * u, 7f * u, 11f * u, 5f * u, 12f * u, 3f * u)
                    close()
                }
                drawPath(p, tint, style = stroke)
            }
        }
    }
}
