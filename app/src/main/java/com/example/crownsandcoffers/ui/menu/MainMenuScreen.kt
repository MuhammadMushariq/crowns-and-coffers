package com.example.crownsandcoffers.ui.menu

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.ui.components.CcPrimaryButton
import com.example.crownsandcoffers.ui.components.CcSecondaryButton
import com.example.crownsandcoffers.ui.components.ShieldEmblem
import com.example.crownsandcoffers.ui.theme.CcColors
import com.example.crownsandcoffers.ui.theme.CrownsAndCoffersTheme

/**
 * Main menu.
 * @param continueSummary e.g. "Round 7 of 20 · 3 players". Null hides "Continue Game".
 */
@Composable
fun MainMenuScreen(
    onNewGame: () -> Unit,
    onContinue: () -> Unit,
    onHowToPlay: () -> Unit,
    onSettings: () -> Unit,
    onCredits: () -> Unit,
    continueSummary: String? = null,
    versionName: String = "v0.1",
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CcColors.Canvas),
    ) {
        // Faint castle skyline along the bottom edge, behind everything
        CastleSkyline(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(110.dp),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(72.dp))
            ShieldEmblem(modifier = Modifier.size(width = 66.dp, height = 77.dp))
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Crowns & Coffers",
                style = MaterialTheme.typography.headlineLarge,
                color = CcColors.Gold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "BUILD · FIGHT · RULE",
                style = MaterialTheme.typography.labelMedium,
                color = CcColors.TextMuted,
            )

            Spacer(Modifier.weight(1f))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CcPrimaryButton(text = "New Game", onClick = onNewGame)
                if (continueSummary != null) {
                    CcSecondaryButton(
                        text = "Continue Game",
                        subtitle = continueSummary,
                        onClick = onContinue,
                    )
                }
                CcSecondaryButton(text = "How to Play", onClick = onHowToPlay)
                CcSecondaryButton(text = "Settings", onClick = onSettings)
            }

            Spacer(Modifier.height(40.dp))

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(versionName, style = MaterialTheme.typography.bodySmall, color = CcColors.TextMuted)
                TextButton(onClick = onCredits) {
                    Text("CREDITS", style = MaterialTheme.typography.labelMedium, color = CcColors.TextMuted)
                }
            }
        }
    }
}

/** Outline skyline of towers, walls and spires. Designed on a 390×100 grid, stretched to fit. */
@Composable
private fun CastleSkyline(modifier: Modifier = Modifier) {
    // width, height, style (0 = flat, 1 = crenellated, 2 = spire)
    val buildings = listOf(
        Triple(30f, 28f, 0), Triple(24f, 56f, 1), Triple(46f, 38f, 1), Triple(18f, 82f, 2),
        Triple(60f, 44f, 1), Triple(28f, 68f, 1), Triple(52f, 34f, 1), Triple(20f, 76f, 2),
        Triple(40f, 46f, 1), Triple(36f, 60f, 1), Triple(36f, 30f, 0),
    )
    Canvas(modifier = modifier) {
        val sx = size.width / 390f
        val sy = size.height / 100f
        val path = Path()
        path.moveTo(0f, 100f * sy)
        var x = 0f
        for ((w, h, style) in buildings) {
            val top = 100f - h
            when (style) {
                2 -> { // spire: walls stop 20 below the peak
                    path.lineTo(x * sx, (top + 20f) * sy)
                    path.lineTo((x + w / 2f) * sx, top * sy)
                    path.lineTo((x + w) * sx, (top + 20f) * sy)
                }
                1 -> { // crenellated: 6-unit merlons and gaps
                    path.lineTo(x * sx, (top - 5f) * sy)
                    var cx = x
                    var up = true
                    while (cx < x + w) {
                        val next = minOf(cx + 6f, x + w)
                        val y = if (up) top - 5f else top
                        path.lineTo(cx * sx, y * sy)
                        path.lineTo(next * sx, y * sy)
                        cx = next
                        up = !up
                    }
                }
                else -> { // flat roof
                    path.lineTo(x * sx, top * sy)
                    path.lineTo((x + w) * sx, top * sy)
                }
            }
            x += w
        }
        path.lineTo(390f * sx, 100f * sy)
        drawPath(
            path = path,
            color = CcColors.Hairline,
            style = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Miter),
        )
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF16181F)
@Composable
private fun MainMenuPreview() {
    CrownsAndCoffersTheme {
        MainMenuScreen(
            onNewGame = {}, onContinue = {}, onHowToPlay = {}, onSettings = {}, onCredits = {},
            continueSummary = "Round 7 of 20 · 3 players",
        )
    }
}
