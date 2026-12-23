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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.game.engine.KnightRules
import com.example.crownsandcoffers.game.model.Board
import com.example.crownsandcoffers.game.model.DuelResult
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.PendingAction
import com.example.crownsandcoffers.game.model.Player
import com.example.crownsandcoffers.ui.components.CcDangerButton
import com.example.crownsandcoffers.ui.components.CcIcon
import com.example.crownsandcoffers.ui.components.CcIconView
import com.example.crownsandcoffers.ui.components.CcPrimaryButton
import com.example.crownsandcoffers.ui.components.CcSecondaryButton
import com.example.crownsandcoffers.ui.theme.CcColors
import com.example.crownsandcoffers.ui.theme.NumericDisplay

private val InkMuted = Color(0xFF5C4D38)

/** Full-screen duel: the defender's Assassin choice, then the fight and its result. */
@Composable
fun DuelScreen(
    state: GameState,
    reaction: PendingAction.DuelReaction?,
    outcome: DuelResult?,
    onReact: (playAssassin: Boolean) -> Unit,
    onContinue: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CcColors.Canvas)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (reaction != null) ReactionView(state, reaction, onReact)
            if (outcome != null) OutcomeView(state, outcome, onContinue)
        }
    }
}

@Composable
private fun ReactionView(state: GameState, reaction: PendingAction.DuelReaction, onReact: (Boolean) -> Unit) {
    val attacker = state.player(reaction.attackerId)
    val defender = state.player(reaction.tribute.ownerId)
    val where = Board.spaces[reaction.tribute.space].name

    Text("Duel at $where", style = MaterialTheme.typography.headlineMedium, color = CcColors.Gold)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Fighter(attacker, "CHALLENGER", Modifier.weight(1f))
        Text("vs", style = MaterialTheme.typography.headlineSmall, color = CcColors.TextMuted)
        Fighter(defender, "DEFENDER", Modifier.weight(1f))
    }
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(CardStyle.Whisper.background).border(1.dp, CardStyle.Whisper.border, shape).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("PASS THE PHONE TO ${defender.name.uppercase()}", style = MaterialTheme.typography.labelMedium, color = CardStyle.Whisper.muted)
        Text("You hold an Assassin", style = MaterialTheme.typography.headlineSmall, color = CardStyle.Whisper.title)
        Text(
            "Play it to call off the duel. ${attacker.name} then pays the normal ${reaction.tribute.amount} tribute.",
            style = MaterialTheme.typography.bodyMedium,
            color = CardStyle.Whisper.body,
        )
        if (defender.isAi) {
            Text("${defender.name} is deciding…", style = MaterialTheme.typography.bodyMedium, color = CardStyle.Whisper.muted)
        } else {
            CcDangerButton("Play Assassin", onClick = { onReact(true) })
            CcSecondaryButton("Let the duel happen", onClick = { onReact(false) })
        }
    }
}

@Composable
private fun OutcomeView(state: GameState, r: DuelResult, onContinue: () -> Unit) {
    val attacker = state.player(r.attackerId)
    val defender = state.player(r.defenderId)
    val reveal = remember(r) { Animatable(if (r.cancelledByAssassin) 1f else 0f) }
    LaunchedEffect(r) { reveal.animateTo(1f, tween(600)) }

    Text(
        (if (r.rebellion) "Rebellion at " else "Duel at ") + Board.spaces[r.space].name,
        style = MaterialTheme.typography.headlineMedium,
        color = CcColors.Gold,
    )
    Text("Ties go to the defender", style = MaterialTheme.typography.bodySmall, color = CcColors.TextMuted)

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        FighterColumn(attacker, "ATTACKER", r.attackerBonuses, r.attackerDice, r.attackerTotal, r.cancelledByAssassin, reveal.value, Modifier.weight(1f))
        FighterColumn(defender, "DEFENDER", r.defenderBonuses, r.defenderDice, r.defenderTotal, r.cancelledByAssassin, reveal.value, Modifier.weight(1f))
    }

    // Result
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().graphicsLayer { alpha = reveal.value }
            .clip(shape).background(CcColors.Parchment).border(1.dp, CcColors.Gold, shape).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val (title, line) = when {
            r.cancelledByAssassin -> "Called off" to "${defender.name}'s Assassin ended the duel. ${attacker.name} paid ${r.goldMoved} tribute."
            r.rebellion && r.attackerWins -> "${attacker.name} is free!" to
                ("${attacker.name} is no longer ${defender.name}'s vassal." +
                    (r.seizedSpace?.let { " ${Board.spaces[it].name} now belongs to ${attacker.name}." } ?: ""))
            r.rebellion -> "The rebellion fails" to "${attacker.name} is thrown in the Dungeon and remains ${defender.name}'s vassal."
            r.attackerWins -> "${attacker.name} wins" to "No tribute paid, and ${r.goldMoved} gold taken from ${defender.name}."
            else -> "${defender.name} wins" to "${attacker.name} pays double tribute: ${r.goldMoved} gold."
        }
        Text(title, style = MaterialTheme.typography.headlineSmall, color = if (r.attackerWins) CcColors.Ink else CcColors.Crimson)
        Text(line, style = MaterialTheme.typography.bodyLarge, color = CcColors.Ink)
        if (!r.cancelledByAssassin) {
            val loser = if (r.attackerWins) defender else attacker
            Text(
                "${loser.name}'s ${loser.armour.label} takes a hit (${loser.armourDurability} of ${loser.armour.maxDurability} left).",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted,
            )
        }
    }

    val current = state.current
    if (current.isAi) {
        Text("${current.name} is reading the result…", style = MaterialTheme.typography.bodyMedium, color = CcColors.TextMuted)
    } else {
        CcPrimaryButton("Continue", onClick = onContinue)
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun Fighter(p: Player, role: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier.size(64.dp).clip(CircleShape).border(2.dp, p.color, CircleShape).background(CcColors.Panel),
            contentAlignment = Alignment.Center,
        ) { CcIconView(CcIcon.Shield, p.color, size = 30.dp, strokeWidth = 1.5.dp) }
        Text(p.name, style = MaterialTheme.typography.titleMedium, color = CcColors.TextHigh)
        Text(role, style = MaterialTheme.typography.labelSmall, color = CcColors.TextMuted)
    }
}

@Composable
private fun FighterColumn(
    p: Player,
    role: String,
    bonuses: List<Pair<String, Int>>,
    dice: Pair<Int, Int>,
    total: Int,
    cancelled: Boolean,
    reveal: Float,
    modifier: Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier.clip(shape).background(CcColors.Panel).border(1.dp, CcColors.Hairline, shape).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Fighter(p, role, Modifier.fillMaxWidth())
        if (!cancelled) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (bonuses.isEmpty()) {
                    Text("No bonuses", style = MaterialTheme.typography.bodySmall, color = CcColors.TextMuted)
                }
                bonuses.forEach { (label, value) ->
                    Row(Modifier.fillMaxWidth()) {
                        Text(label, style = MaterialTheme.typography.bodySmall, color = CcColors.TextMuted, modifier = Modifier.weight(1f))
                        Text("+$value", style = MaterialTheme.typography.bodySmall, color = CcColors.TextHigh)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.graphicsLayer { alpha = reveal }) {
                DieBox(dice.first)
                DieBox(dice.second)
            }
            Text(
                "$total",
                style = NumericDisplay.copy(fontSize = NumericDisplay.fontSize * 1.4f),
                color = p.color,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer { alpha = reveal },
            )
        }
    }
}

@Composable
private fun DieBox(value: Int) {
    Box(
        Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(CcColors.Parchment),
        contentAlignment = Alignment.Center,
    ) {
        Text("$value", style = MaterialTheme.typography.titleMedium, color = CcColors.Ink)
    }
}

/** Short odds line used on the tribute card. */
fun duelOddsText(state: GameState, tribute: PendingAction.Tribute): String {
    val owner = state.player(tribute.ownerId)
    val def = KnightRules.defenderBonuses(state, tribute.space, owner).sumOf { it.second }
    return "+${state.current.weapon.attack} vs +$def"
}
