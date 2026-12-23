package com.example.crownsandcoffers.ui.game

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.game.engine.JoustRules
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.JoustResult
import com.example.crownsandcoffers.game.model.Player
import com.example.crownsandcoffers.ui.components.CcIcon
import com.example.crownsandcoffers.ui.components.CcPrimaryButton
import com.example.crownsandcoffers.ui.components.CcSecondaryButton
import com.example.crownsandcoffers.ui.theme.CcColors
import com.example.crownsandcoffers.ui.theme.NumericDisplay

/**
 * Tournament Grounds: pick a rival to joust ([outcome] null), or see who won the pot.
 * Both roll 2 dice + weapon (+1 for a Dragonslayer). A tie leaves the pot for next time.
 */
@Composable
fun JoustScreen(
    state: GameState,
    outcome: JoustResult?,
    onJoust: (opponentId: Int) -> Unit,
    onDecline: () -> Unit,
    onContinue: () -> Unit,
) {
    val me = state.current
    val pot = outcome?.pot ?: state.tourneyPot

    EncounterScaffold(
        icon = CcIcon.Trophy,
        iconColor = CcColors.Gold,
        title = "Tournament Grounds",
        subtitle = "The pot holds ${"%,d".format(pot)} gold",
    ) {
        if (outcome == null) {
            Text(
                "Choose a rival to joust. Each rolls two dice plus their weapon bonus. Highest total takes the pot.",
                style = MaterialTheme.typography.bodyMedium,
                color = CcColors.TextHigh,
            )
            PanelBox {
                Text("RIVALS", style = MaterialTheme.typography.labelMedium, color = CcColors.TextMuted)
                JoustRules.opponents(state).forEachIndexed { i, rival ->
                    if (i > 0) HorizontalDivider(color = CcColors.Hairline)
                    RivalRow(rival, myBonus = me.fightBonus, enabled = !me.isAi) { onJoust(rival.id) }
                }
            }
            if (me.isAi) {
                AiWaiting("${me.name} studies the field…")
            } else {
                CcSecondaryButton("Decline", subtitle = "Leave the pot for someone else", onClick = onDecline)
            }
        } else {
            val challenger = state.player(outcome.challengerId)
            val rival = state.player(outcome.opponentId)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                JousterColumn(challenger, outcome.challengerDice, outcome.challengerBonus, outcome.challengerTotal, outcome.winnerId == challenger.id, Modifier.weight(1f))
                JousterColumn(rival, outcome.opponentDice, outcome.opponentBonus, outcome.opponentTotal, outcome.winnerId == rival.id, Modifier.weight(1f))
            }
            PanelBox(border = if (outcome.winnerId != null) CcColors.Gold else CcColors.Hairline) {
                val winner = outcome.winnerId?.let { state.player(it) }
                Text(
                    if (winner != null) "${winner.name} takes the pot" else "A tie",
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (winner != null) CcColors.Gold else CcColors.TextHigh,
                )
                Text(
                    if (winner != null) "${"%,d".format(outcome.pot)} gold goes to ${winner.name}."
                    else "Nobody wins. The ${"%,d".format(outcome.pot)} gold stays in the pot.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CcColors.TextHigh,
                )
            }
            if (me.isAi) AiWaiting("The crowd cheers…") else CcPrimaryButton("Continue", onClick = onContinue)
        }
    }
}

@Composable
private fun RivalRow(rival: Player, myBonus: Int, enabled: Boolean, onPick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onPick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            PlayerTag(rival.name, rival.color)
            Text(
                "${rival.weapon.label} +${rival.fightBonus}" +
                    when {
                        rival.fightBonus > myBonus -> " · stronger than you"
                        rival.fightBonus < myBonus -> " · weaker than you"
                        else -> " · evenly matched"
                    },
                style = MaterialTheme.typography.bodySmall,
                color = CcColors.TextMuted,
                modifier = Modifier.padding(start = 18.dp),
            )
        }
        if (enabled) Text("JOUST", style = MaterialTheme.typography.labelMedium, color = CcColors.Gold)
    }
}

@Composable
private fun JousterColumn(
    p: Player,
    dice: Pair<Int, Int>,
    bonus: Int,
    total: Int,
    won: Boolean,
    modifier: Modifier,
) {
    Column(modifier) {
        PanelBox(border = if (won) CcColors.Gold else CcColors.Hairline) {
            PlayerTag(p.name, p.color)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NumberDie(dice.first, size = 40)
                NumberDie(dice.second, size = 40)
            }
            Text("Bonus +$bonus", style = MaterialTheme.typography.bodySmall, color = CcColors.TextMuted)
            Text("$total", style = NumericDisplay, color = if (won) CcColors.Gold else CcColors.TextHigh)
        }
    }
}
