package com.example.crownsandcoffers.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.game.engine.VassalRules
import com.example.crownsandcoffers.game.model.Board
import com.example.crownsandcoffers.game.model.DragonMove
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.Season
import com.example.crownsandcoffers.game.model.SeasonChange
import com.example.crownsandcoffers.game.model.VassalEvent
import com.example.crownsandcoffers.ui.components.CcIcon
import com.example.crownsandcoffers.ui.components.CcIconView
import com.example.crownsandcoffers.ui.theme.CcColors
import kotlinx.coroutines.delay

/** Colour for each season's banner. */
fun Season.color(): Color = when (this) {
    Season.HARVEST -> CcColors.Farms
    Season.WINTER -> CcColors.Harbours
    Season.WAR -> CcColors.Crimson
    Season.PEACE -> CcColors.Hills
}

fun Season.icon(): CcIcon = when (this) {
    Season.HARVEST -> CcIcon.Coin
    Season.WINTER -> CcIcon.Shield
    Season.WAR -> CcIcon.Sword
    Season.PEACE -> CcIcon.Crown
}

/** "The season turns": closes by itself after a few seconds, or on tap. */
@Composable
fun SeasonBanner(change: SeasonChange, onDone: () -> Unit) {
    val season = change.season
    BannerOverlay(key = change.seq, accent = season.color(), icon = season.icon(), autoCloseMs = 3200, onDone = onDone) {
        Text("THE SEASON TURNS", style = MaterialTheme.typography.labelMedium, color = CcColors.TextMuted)
        Text(season.label, style = MaterialTheme.typography.headlineLarge, color = season.color(), textAlign = TextAlign.Center)
        Text(season.effect, style = MaterialTheme.typography.bodyLarge, color = CcColors.TextHigh, textAlign = TextAlign.Center)
    }
}

/** "[Vassal] kneels to [Lord]": the terms of vassalage. */
@Composable
fun VassalBanner(state: GameState, event: VassalEvent, onDone: () -> Unit) {
    val vassal = state.player(event.vassalId)
    val lord = state.player(event.lordId)
    BannerOverlay(key = event.seq, accent = lord.color, icon = CcIcon.Crown, autoCloseMs = 4500, onDone = onDone) {
        Text("A LORD KNEELS", style = MaterialTheme.typography.labelMedium, color = CcColors.TextMuted)
        Text("${vassal.name} kneels to ${lord.name}", style = MaterialTheme.typography.headlineMedium, color = CcColors.TextHigh, textAlign = TextAlign.Center)
        Text(
            "Their lands now belong to ${lord.name}. ${vassal.name} keeps their knight, starts over with ${VassalRules.RESTART_GOLD} gold, " +
                "and pays ${VassalRules.INCOME_SHARE_PERCENT}% of their income to ${lord.name}.",
            style = MaterialTheme.typography.bodyMedium,
            color = CcColors.TextHigh,
            textAlign = TextAlign.Center,
        )
        Text(
            "Land on ${lord.name}'s land to rise in rebellion (+${VassalRules.REBELLION_BONUS}).",
            style = MaterialTheme.typography.bodySmall,
            color = CcColors.TextMuted,
            textAlign = TextAlign.Center,
        )
    }
}

/** The dragon takes wing after doubles: where it landed and what it did there. */
@Composable
fun DragonFlightBanner(state: GameState, move: DragonMove, onDone: () -> Unit) {
    val where = Board.spaces[move.to].name
    BannerOverlay(key = move.seq, accent = CcColors.Crimson, icon = CcIcon.Flame, autoCloseMs = 2600, onDone = onDone) {
        Text("DOUBLES WAKE THE DRAGON", style = MaterialTheme.typography.labelMedium, color = CcColors.TextMuted)
        Text("It flies to $where", style = MaterialTheme.typography.headlineSmall, color = CcColors.TextHigh, textAlign = TextAlign.Center)
        if (move.burnedSpace != null) {
            Text("A building at $where loses a level.", style = MaterialTheme.typography.bodyMedium, color = CcColors.Crimson, textAlign = TextAlign.Center)
        }
        if (move.scorchedIds.isNotEmpty()) {
            Text(
                "${move.scorchedIds.joinToString { state.player(it).name }} caught in the flames.",
                style = MaterialTheme.typography.bodyMedium,
                color = CcColors.Crimson,
                textAlign = TextAlign.Center,
            )
        }
        if (move.burnedSpace == null && move.scorchedIds.isEmpty()) {
            Text("Nothing there to harm, this time.", style = MaterialTheme.typography.bodyMedium, color = CcColors.TextMuted, textAlign = TextAlign.Center)
        }
    }
}

/** Dimmed screen with a centred card that fades in, then closes itself after [autoCloseMs] or on tap. */
@Composable
private fun BannerOverlay(
    key: Int,
    accent: Color,
    icon: CcIcon,
    autoCloseMs: Long,
    onDone: () -> Unit,
    content: @Composable () -> Unit,
) {
    val currentOnDone by rememberUpdatedState(onDone)
    val fade = remember(key) { Animatable(0f) }
    LaunchedEffect(key) {
        fade.animateTo(1f, tween(300))
        delay(autoCloseMs)
        currentOnDone()
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { currentOnDone() },
        contentAlignment = Alignment.Center,
    ) {
        val shape = RoundedCornerShape(16.dp)
        Column(
            Modifier
                .width(320.dp)
                .graphicsLayer { alpha = fade.value; translationY = (1f - fade.value) * 24f }
                .clip(shape)
                .background(CcColors.Panel)
                .border(1.dp, accent, shape)
                .padding(24.dp)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CcIconView(icon, accent, size = 40.dp, strokeWidth = 1.5.dp)
            content()
            Text("TAP TO CONTINUE", style = MaterialTheme.typography.labelSmall, color = CcColors.TextMuted)
        }
    }
}
