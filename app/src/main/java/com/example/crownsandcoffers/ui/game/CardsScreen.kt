package com.example.crownsandcoffers.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.game.engine.GameEngine
import com.example.crownsandcoffers.game.engine.WhisperRules
import com.example.crownsandcoffers.game.model.Board
import com.example.crownsandcoffers.game.model.CardTarget
import com.example.crownsandcoffers.game.model.CardTiming
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.MAX_HAND
import com.example.crownsandcoffers.game.model.WhisperCard
import com.example.crownsandcoffers.ui.components.CcIcon
import com.example.crownsandcoffers.ui.components.CcIconView
import com.example.crownsandcoffers.ui.components.CcPrimaryButton
import com.example.crownsandcoffers.ui.components.CcSecondaryButton
import com.example.crownsandcoffers.ui.theme.CcColors

fun whisperIcon(card: WhisperCard): CcIcon = when (card) {
    WhisperCard.ASSASSIN -> CcIcon.Sword
    WhisperCard.SECRET_PASSAGE -> CcIcon.Eye
    WhisperCard.POISONED_WELL -> CcIcon.Flame
    WhisperCard.SABOTAGE -> CcIcon.Hammer
    WhisperCard.SPY -> CcIcon.Eye
    WhisperCard.BRIBE_THE_GUARD -> CcIcon.Coin
    WhisperCard.ROYAL_PARDON -> CcIcon.Lock
}

private fun timingLabel(t: CardTiming) = when (t) {
    CardTiming.REACTION -> "WHEN CHALLENGED TO A DUEL"
    CardTiming.BEFORE_ROLL -> "YOUR TURN, BEFORE ROLLING"
    CardTiming.OWN_TURN -> "YOUR TURN"
    CardTiming.DUNGEON -> "IN THE DUNGEON"
}

/**
 * Cards tab: the current player's secret hand. Hidden behind a tap so the
 * phone can be passed around; AI hands stay secret.
 */
@Composable
fun CardsScreen(
    state: GameState,
    onPlay: (card: WhisperCard, target: Int?) -> Unit,
) {
    val me = state.current
    var revealed by remember(me.id) { mutableStateOf(false) }
    var choosingFor by remember(me.id, me.hand) { mutableStateOf<WhisperCard?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CcColors.Canvas)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("Whispers", style = MaterialTheme.typography.headlineMedium, color = CcColors.TextHigh, modifier = Modifier.weight(1f))
            Text("${me.hand.size} OF $MAX_HAND", style = MaterialTheme.typography.labelMedium, color = CcColors.TextMuted)
        }

        when {
            me.isAi -> Centered("${me.name}'s cards are secret", "${me.hand.size} card${if (me.hand.size == 1) "" else "s"} in hand.")
            me.hand.isEmpty() -> Centered("No cards yet", "Land on a Whispers space to draw a secret card.")
            !revealed -> {
                val shape = RoundedCornerShape(16.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(CardStyle.Whisper.background)
                        .border(1.dp, CardStyle.Whisper.border, shape)
                        .clickable(role = Role.Button) { revealed = true }
                        .padding(vertical = 40.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CcIconView(CcIcon.Eye, CardStyle.Whisper.title, size = 36.dp, strokeWidth = 1.5.dp)
                    Text("Only ${me.name} should look", style = MaterialTheme.typography.titleMedium, color = CardStyle.Whisper.title)
                    Text("TAP TO REVEAL", style = MaterialTheme.typography.labelMedium, color = CardStyle.Whisper.muted)
                }
            }
            else -> {
                me.hand.forEachIndexed { i, card ->
                    WhisperCardView(
                        card = card,
                        playable = WhisperRules.canPlay(state, card),
                        choosing = choosingFor == card,
                        onPlay = {
                            if (card.target == CardTarget.NONE) onPlay(card, null) else choosingFor = card
                        },
                        onCancel = { choosingFor = null },
                    ) {
                        TargetList(state, card) { target -> onPlay(card, target); choosingFor = null }
                    }
                    if (i == me.hand.lastIndex) {
                        CcSecondaryButton("Hide cards", onClick = { revealed = false })
                    }
                }
            }
        }
    }
}

@Composable
private fun WhisperCardView(
    card: WhisperCard,
    playable: Boolean,
    choosing: Boolean,
    onPlay: () -> Unit,
    onCancel: () -> Unit,
    targets: @Composable () -> Unit,
) {
    val style = if (card == WhisperCard.ROYAL_PARDON) CardStyle.Decree else CardStyle.Whisper
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(style.background).border(1.dp, style.border, shape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(style.seal), contentAlignment = Alignment.Center) {
                CcIconView(whisperIcon(card), style.sealIcon, size = 20.dp, strokeWidth = 1.5.dp)
            }
            Column(Modifier.padding(start = 12.dp)) {
                Text(card.title, style = MaterialTheme.typography.headlineSmall, color = style.title)
                Text(timingLabel(card.timing), style = MaterialTheme.typography.labelSmall, color = style.muted)
            }
        }
        Text(card.text, style = MaterialTheme.typography.bodyMedium, color = style.body)
        when {
            choosing -> {
                Text("CHOOSE A TARGET", style = MaterialTheme.typography.labelMedium, color = style.muted)
                targets()
                CcSecondaryButton("Cancel", onClick = onCancel)
            }
            card.timing == CardTiming.REACTION ->
                Text("You'll be offered this when someone challenges you.", style = MaterialTheme.typography.bodySmall, color = style.muted)
            card.timing == CardTiming.DUNGEON ->
                Text("Offered when you start a turn in the Dungeon.", style = MaterialTheme.typography.bodySmall, color = style.muted)
            playable -> CcPrimaryButton("Play ${card.title}", onClick = onPlay)
            else -> Text("Can't be played right now.", style = MaterialTheme.typography.bodySmall, color = style.muted)
        }
    }
}

@Composable
private fun TargetList(state: GameState, card: WhisperCard, onPick: (Int) -> Unit) {
    val targets = WhisperRules.targetsFor(state, card)
    val shape = RoundedCornerShape(12.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(CcColors.Canvas).border(1.dp, CcColors.Hairline, shape)) {
        targets.forEachIndexed { i, t ->
            if (i > 0) HorizontalDivider(color = CcColors.Hairline)
            val (label, detail, dot) = if (card.target == CardTarget.RIVAL_PLAYER) {
                val p = state.player(t)
                Triple(p.name, "${p.hand.size} card${if (p.hand.size == 1) "" else "s"}", p.color)
            } else {
                val land = state.land(t)
                val owner = state.player(land.ownerId!!)
                Triple(
                    Board.spaces[t].name,
                    "${owner.name} · ${land.building.label} · tribute ${GameEngine.tributeFor(state, t)}",
                    owner.color,
                )
            }
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button) { onPick(t) }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(dot))
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(label, style = MaterialTheme.typography.bodyLarge, color = CcColors.TextHigh)
                    Text(detail, style = MaterialTheme.typography.bodySmall, color = CcColors.TextMuted)
                }
                Text("CHOOSE", style = MaterialTheme.typography.labelMedium, color = CcColors.Gold)
            }
        }
    }
}

@Composable
private fun Centered(title: String, text: String) {
    Column(
        Modifier.fillMaxWidth().padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = CcColors.TextHigh, textAlign = TextAlign.Center)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = CcColors.TextMuted, textAlign = TextAlign.Center)
    }
}
