package com.example.crownsandcoffers.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.ui.components.CcIcon
import com.example.crownsandcoffers.ui.components.CcIconView
import com.example.crownsandcoffers.ui.components.CcPrimaryButton
import com.example.crownsandcoffers.ui.components.CcSecondaryButton
import com.example.crownsandcoffers.ui.theme.CcColors
import kotlinx.coroutines.launch

/** Two card looks: public Royal Decrees (parchment) and secret Whispers (dark purple, Phase 2). */
enum class CardStyle(
    val label: String,
    val background: Color,
    val border: Color,
    val title: Color,
    val body: Color,
    val muted: Color,
    val seal: Color,
    val sealIcon: Color,
) {
    Decree(
        "ROYAL DECREE", CcColors.Parchment, CcColors.Gold, CcColors.Ink, CcColors.Ink,
        Color(0xFF5C4D38), CcColors.Crimson, CcColors.Parchment,
    ),
    Whisper(
        "WHISPER", Color(0xFF2A1F2E), Color(0xFF5B3F66), Color(0xFFD7B6E8), Color(0xFFEDE6D6),
        Color(0xFFBFB2C6), Color(0xFF5B3F66), Color(0xFFD7B6E8),
    ),
}

/** Picture for each Royal Decree card, by title. */
fun decreeIcon(title: String): CcIcon = when (title) {
    "King's Feast" -> CcIcon.Crown
    "Harvest Bounty", "Tax Rebate" -> CcIcon.Coin
    "Bandits!" -> CcIcon.Sword
    "Crown Levy" -> CcIcon.Castle
    "Summons to Court" -> CcIcon.Bank
    "Treason!" -> CcIcon.Lock
    else -> CcIcon.Scroll
}

/**
 * Card drawn from a deck flips in over the dimmed board.
 * Humans press Accept; for AI players the card shows briefly and the AI accepts it.
 * [secondaryLabel] adds a second button (Whispers: "Keep in hand" / "Play now").
 */
@Composable
fun CardRevealOverlay(
    style: CardStyle,
    title: String,
    text: String,
    icon: CcIcon,
    drawerName: String,
    drawerIsAi: Boolean,
    onAccept: () -> Unit,
    acceptLabel: String = "Accept",
    secondaryLabel: String? = null,
    onSecondary: () -> Unit = {},
) {
    val flip = remember(title, drawerName) { Animatable(0f) }
    val buttons = remember(title, drawerName) { Animatable(0f) }
    LaunchedEffect(title, drawerName) {
        launch { flip.animateTo(1f, tween(550, easing = FastOutSlowInEasing)) }
        kotlinx.coroutines.delay(400)
        buttons.animateTo(1f, tween(200))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            // Swallow taps so the board underneath can't be used
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "${drawerName.uppercase()} DRAWS",
                style = MaterialTheme.typography.labelMedium,
                color = CcColors.TextMuted,
            )
            Spacer(Modifier.height(16.dp))

            // The card
            val shape = RoundedCornerShape(16.dp)
            Column(
                modifier = Modifier
                    .width(280.dp)
                    .graphicsLayer {
                        // Starts edge-on (90°), turns to face the player
                        rotationY = (1f - flip.value) * 90f
                        val sc = 0.85f + 0.15f * flip.value
                        scaleX = sc
                        scaleY = sc
                        cameraDistance = 12f * density
                    }
                    .clip(shape)
                    .background(style.background)
                    .border(1.dp, style.border, shape)
                    .padding(horizontal = 20.dp, vertical = 24.dp)
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Wax seal
                Box(
                    Modifier.size(48.dp).clip(CircleShape).background(style.seal),
                    contentAlignment = Alignment.Center,
                ) {
                    CcIconView(CcIcon.Crown, style.sealIcon, size = 24.dp, strokeWidth = 1.5.dp)
                }
                Text(style.label, style = MaterialTheme.typography.labelMedium, color = style.muted)
                Text(title, style = MaterialTheme.typography.headlineMedium, color = style.title, textAlign = TextAlign.Center)
                Box(Modifier.width(48.dp).height(1.dp).background(style.border))
                CcIconView(icon, style.title, size = 56.dp, strokeWidth = 1.5.dp, modifier = Modifier.padding(vertical = 4.dp))
                Text(text, style = MaterialTheme.typography.bodyLarge, color = style.body, textAlign = TextAlign.Center)
            }

            Spacer(Modifier.height(24.dp))

            Column(
                modifier = Modifier.width(280.dp).graphicsLayer { alpha = buttons.value },
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (drawerIsAi) {
                    Text(
                        "$drawerName reads the decree…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CcColors.TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    if (secondaryLabel != null) CcSecondaryButton(secondaryLabel, onClick = onSecondary)
                    CcPrimaryButton(acceptLabel, onClick = onAccept)
                }
            }
        }
    }
}
