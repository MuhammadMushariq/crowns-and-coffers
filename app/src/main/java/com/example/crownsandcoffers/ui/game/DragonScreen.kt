package com.example.crownsandcoffers.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.game.engine.DragonRules
import com.example.crownsandcoffers.game.model.Board
import com.example.crownsandcoffers.game.model.DragonFightResult
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.PendingAction
import com.example.crownsandcoffers.ui.components.CcDangerButton
import com.example.crownsandcoffers.ui.components.CcIcon
import com.example.crownsandcoffers.ui.components.CcPrimaryButton
import com.example.crownsandcoffers.ui.components.CcSecondaryButton
import com.example.crownsandcoffers.ui.theme.CcColors
import com.example.crownsandcoffers.ui.theme.NumericDisplay

/**
 * Meeting the dragon ([encounter]) or the result of the challenge ([outcome]).
 * Every knight within 3 spaces joins in; the group needs 15 on one roll of 2 dice plus their bonuses.
 */
@Composable
fun DragonScreen(
    state: GameState,
    encounter: PendingAction.DragonEncounter?,
    outcome: DragonFightResult?,
    onChallenge: () -> Unit,
    onAvoid: () -> Unit,
    onContinue: () -> Unit,
) {
    val me = state.current
    val space = encounter?.space ?: outcome?.space ?: me.position
    val ids = outcome?.fighterIds ?: DragonRules.fighters(state, space)
    val bonuses = outcome?.bonuses ?: DragonRules.bonuses(state, ids)
    val totalBonus = bonuses.sumOf { it.second }
    val diceNeeded = (DragonRules.TARGET - totalBonus).coerceIn(2, 13)

    val title = when {
        outcome == null -> "The dragon!"
        outcome.won -> "Victory over the dragon"
        else -> "The dragon prevails"
    }
    val subtitle = if (encounter?.atLair == true) "At the Dragon's Lair" else "At ${Board.spaces[space].name}"

    EncounterScaffold(icon = CcIcon.Flame, iconColor = CcColors.Crimson, title = title, subtitle = subtitle) {
        // Who takes part, and their bonuses
        PanelBox {
            Text("THE PARTY", style = MaterialTheme.typography.labelMedium, color = CcColors.TextMuted)
            ids.forEachIndexed { i, id ->
                val p = state.player(id)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    PlayerTag(p.name, p.color, Modifier.weight(1f))
                    Text("+${bonuses.getOrNull(i)?.second ?: p.fightBonus}", style = MaterialTheme.typography.titleMedium, color = CcColors.TextHigh)
                }
            }
            Text(
                "Party bonus +$totalBonus. Needs ${DragonRules.TARGET}: a roll of $diceNeeded or more on two dice.",
                style = MaterialTheme.typography.bodyMedium,
                color = CcColors.TextHigh,
            )
        }

        if (outcome == null) {
            PanelBox {
                Text(
                    "Succeed: the party shares ${DragonRules.REWARD} gold, ${me.name} becomes Dragonslayer (+1 in duels and jousts), " +
                        "and the dragon sleeps for ${DragonRules.SLEEP_ROUNDS} rounds.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CcColors.TextHigh,
                )
                Text(
                    "Fail: every member's armour takes a hit and each pays ${DragonRules.FAIL_COST} gold.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CcColors.TextMuted,
                )
            }
            if (me.isAi) {
                AiWaiting("${me.name} weighs the odds…")
            } else {
                CcDangerButton("Challenge the dragon", onClick = onChallenge)
                CcSecondaryButton(
                    if (encounter?.atLair == true) "Flee" else "Sneak past",
                    subtitle = if (encounter?.atLair == true) "Escape into the Dungeon" else "Carry on with this space",
                    onClick = onAvoid,
                )
            }
        } else {
            PanelBox(border = if (outcome.won) CcColors.Gold else CcColors.Crimson) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberDie(outcome.dice.first)
                    NumberDie(outcome.dice.second)
                    Text(
                        "${outcome.total} of ${outcome.needed}",
                        style = NumericDisplay,
                        color = if (outcome.won) CcColors.Gold else CcColors.Crimson,
                    )
                }
                Text(
                    if (outcome.won) {
                        "Each member takes ${outcome.rewardEach} gold. ${state.player(outcome.initiatorId).name} is now Dragonslayer, and the dragon returns to its Lair to sleep."
                    } else {
                        "Every member's armour takes a hit, and each pays ${DragonRules.FAIL_COST} gold into the Tourney pot."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = CcColors.TextHigh,
                )
            }
            if (me.isAi) AiWaiting("${me.name} gathers their wits…") else CcPrimaryButton("Continue", onClick = onContinue)
        }
    }
}
