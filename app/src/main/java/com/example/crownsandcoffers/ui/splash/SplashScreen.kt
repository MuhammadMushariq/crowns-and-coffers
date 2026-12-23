package com.example.crownsandcoffers.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.ui.components.ShieldEmblem
import com.example.crownsandcoffers.ui.theme.CcColors
import com.example.crownsandcoffers.ui.theme.CrownsAndCoffersTheme
import kotlinx.coroutines.launch

/**
 * Splash: gold shield + castle emblem, title, tagline, thin loading bar.
 * Calls [onFinished] when the bar fills (~2.4s total).
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val currentOnFinished by rememberUpdatedState(onFinished)
    val reveal = remember { Animatable(0f) }   // emblem + title fade/scale in
    val progress = remember { Animatable(0f) } // loading bar

    LaunchedEffect(Unit) {
        launch { reveal.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
        progress.animateTo(1f, tween(durationMillis = 2400, easing = LinearEasing))
        currentOnFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CcColors.Canvas),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    alpha = reveal.value
                    val s = 0.92f + 0.08f * reveal.value
                    scaleX = s
                    scaleY = s
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ShieldEmblem(modifier = Modifier.size(width = 120.dp, height = 140.dp))
            Spacer(Modifier.height(28.dp))
            Text(
                text = "Crowns & Coffers",
                style = MaterialTheme.typography.headlineLarge,
                color = CcColors.Gold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "BUILD · FIGHT · RULE",
                style = MaterialTheme.typography.labelMedium,
                color = CcColors.TextMuted,
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LoadingBar(progress = progress.value)
            Text(
                text = "Raising the banners…",
                style = MaterialTheme.typography.bodySmall,
                color = CcColors.TextMuted,
            )
        }
    }
}

@Composable
private fun LoadingBar(progress: Float) {
    Box(
        modifier = Modifier
            .width(160.dp)
            .height(3.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(CcColors.Hairline)
            .semantics { contentDescription = "Loading ${(progress * 100).toInt()} percent" },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress)
                .height(3.dp)
                .background(CcColors.Gold),
        )
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF16181F)
@Composable
private fun SplashPreview() {
    CrownsAndCoffersTheme { SplashScreen(onFinished = {}) }
}
