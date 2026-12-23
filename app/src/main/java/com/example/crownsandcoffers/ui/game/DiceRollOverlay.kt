package com.example.crownsandcoffers.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.game.model.Board
import com.example.crownsandcoffers.game.model.RollInfo
import com.example.crownsandcoffers.ui.theme.CcColors
import com.example.crownsandcoffers.ui.theme.NumericDisplay
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Full-screen dice roll: two dice tumble for ~0.7s, land on the result, show the total
 * and where the player is going, then close by themselves. Tap anywhere to skip.
 */
@Composable
fun DiceRollOverlay(
    info: RollInfo,
    playerName: String,
    playerColor: Color,
    onDone: () -> Unit,
) {
    val currentOnDone by rememberUpdatedState(onDone)
    var face1 by remember(info.seq) { mutableIntStateOf(Random.nextInt(1, 7)) }
    var face2 by remember(info.seq) { mutableIntStateOf(Random.nextInt(1, 7)) }
    var settled by remember(info.seq) { mutableStateOf(false) }
    val spin = remember(info.seq) { Animatable(0f) }
    val reveal = remember(info.seq) { Animatable(0f) }

    LaunchedEffect(info.seq) {
        launch { spin.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
        // Tumble: random faces, slowing down
        var wait = 50L
        while (wait < 150L) {
            face1 = Random.nextInt(1, 7)
            face2 = Random.nextInt(1, 7)
            delay(wait)
            wait += 12L
        }
        face1 = info.d1
        face2 = info.d2
        settled = true
        reveal.animateTo(1f, tween(250))
        delay(if (info.doubles) 1500L else 1100L)
        currentOnDone()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { currentOnDone() },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(playerColor))
                Text(
                    "${playerName.uppercase()} ROLLS",
                    style = MaterialTheme.typography.labelMedium,
                    color = CcColors.TextMuted,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            Spacer(Modifier.height(24.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Die(
                    value = face1,
                    modifier = Modifier.graphicsLayer {
                        rotationZ = (1f - spin.value) * 540f
                        translationY = (1f - spin.value) * -60f
                    },
                )
                Die(
                    value = face2,
                    modifier = Modifier.graphicsLayer {
                        rotationZ = (1f - spin.value) * -480f
                        translationY = (1f - spin.value) * -40f
                    },
                )
            }

            Spacer(Modifier.height(28.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .graphicsLayer { alpha = reveal.value }
                    .semantics(mergeDescendants = true) {
                        liveRegion = LiveRegionMode.Polite
                        if (settled) contentDescription = "Rolled ${info.d1} and ${info.d2}, total ${info.total}"
                    },
            ) {
                Text("${info.total}", style = NumericDisplay.copy(fontSize = NumericDisplay.fontSize * 2.2f), color = CcColors.Gold)
                Text(
                    when {
                        info.tripleDoubles -> "Three doubles in a row"
                        info.dungeonAttempt && !info.escaped -> "No doubles. Still in the Dungeon"
                        else -> "Moving to ${Board.spaces[info.to].name}"
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = CcColors.TextHigh,
                    textAlign = TextAlign.Center,
                )
                if (info.doubles || (info.dungeonAttempt && info.escaped)) {
                    Spacer(Modifier.height(16.dp))
                    Banner(
                        text = when {
                            info.tripleDoubles -> "TO THE DUNGEON"
                            info.dungeonAttempt && info.doubles -> "DOUBLES! YOU WALK FREE"
                            info.dungeonAttempt -> "THIRD TRY: FEE PAID, RELEASED"
                            else -> "DOUBLES! ROLL AGAIN"
                        },
                        color = if (info.tripleDoubles) CcColors.Crimson else CcColors.Gold,
                    )
                }
            }

            Spacer(Modifier.height(40.dp))
            Text("TAP TO CONTINUE", style = MaterialTheme.typography.labelSmall, color = CcColors.TextMuted)
        }
    }
}

@Composable
private fun Banner(text: String, color: Color) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        Modifier
            .clip(shape)
            .border(2.dp, color, shape)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

/** Parchment die with ink pips. */
@Composable
private fun Die(value: Int, modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .size(84.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(CcColors.Parchment),
    ) {
        val s = size.width
        val r = s * 0.08f
        val lo = s * 0.27f
        val mid = s * 0.5f
        val hi = s * 0.73f
        val pips = when (value) {
            1 -> listOf(mid to mid)
            2 -> listOf(lo to lo, hi to hi)
            3 -> listOf(lo to lo, mid to mid, hi to hi)
            4 -> listOf(lo to lo, hi to lo, lo to hi, hi to hi)
            5 -> listOf(lo to lo, hi to lo, mid to mid, lo to hi, hi to hi)
            else -> listOf(lo to lo, hi to lo, lo to mid, hi to mid, lo to hi, hi to hi)
        }
        pips.forEach { (x, y) -> drawCircle(CcColors.Ink, r, Offset(x, y)) }
    }
}
