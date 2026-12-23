package com.example.crownsandcoffers.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.ui.theme.CcColors

/**
 * Gold outline shield with a castle inside — the game's emblem.
 * Drawn on a 120×140 grid and scaled to whatever size you give it (keep that 6:7 ratio).
 */
@Composable
fun ShieldEmblem(
    modifier: Modifier = Modifier,
    color: Color = CcColors.Gold,
    strokeWidth: Dp = 2.dp,
) {
    Canvas(modifier = modifier.semantics { contentDescription = "Crowns & Coffers emblem" }) {
        val sx = size.width / 120f
        val sy = size.height / 140f
        fun p(x: Float, y: Float) = Offset(x * sx, y * sy)
        val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

        val shield = Path().apply {
            p(10f, 10f).let { moveTo(it.x, it.y) }
            p(110f, 10f).let { lineTo(it.x, it.y) }
            p(110f, 70f).let { lineTo(it.x, it.y) }
            val c1 = p(110f, 115f); val e1 = p(60f, 135f)
            quadraticTo(c1.x, c1.y, e1.x, e1.y)
            val c2 = p(10f, 115f); val e2 = p(10f, 70f)
            quadraticTo(c2.x, c2.y, e2.x, e2.y)
            close()
        }
        drawPath(shield, color, style = stroke)

        val castlePts = listOf(
            32f to 100f, 32f to 50f, 36f to 50f, 36f to 54f, 42f to 54f, 42f to 50f, 46f to 50f,
            46f to 64f, 52f to 64f, 52f to 60f, 57f to 60f, 57f to 64f, 63f to 64f, 63f to 60f,
            68f to 60f, 68f to 64f, 74f to 64f, 74f to 50f, 78f to 50f, 78f to 54f, 84f to 54f,
            84f to 50f, 88f to 50f, 88f to 100f,
        )
        val castle = Path().apply {
            castlePts.forEachIndexed { i, (x, y) ->
                val o = p(x, y)
                if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y)
            }
            close()
        }
        drawPath(castle, color, style = stroke)

        val gate = Path().apply {
            p(54f, 100f).let { moveTo(it.x, it.y) }
            p(54f, 87f).let { lineTo(it.x, it.y) }
            val c = p(60f, 78f); val e = p(66f, 87f)
            quadraticTo(c.x, c.y, e.x, e.y)
            p(66f, 100f).let { lineTo(it.x, it.y) }
        }
        drawPath(gate, color, style = stroke)

        drawLine(color, p(60f, 60f), p(60f, 36f), strokeWidth = stroke.width, cap = StrokeCap.Round)
        val flag = Path().apply {
            p(60f, 36f).let { moveTo(it.x, it.y) }
            p(72f, 40f).let { lineTo(it.x, it.y) }
            p(60f, 44f).let { lineTo(it.x, it.y) }
        }
        drawPath(flag, color, style = stroke)
    }
}
