package com.example.crownsandcoffers.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.game.engine.SiegeRules
import com.example.crownsandcoffers.game.model.Board
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.SiegeRoll
import com.example.crownsandcoffers.ui.components.CcIcon
import com.example.crownsandcoffers.ui.components.CcPrimaryButton
import com.example.crownsandcoffers.ui.components.CcSecondaryButton
import com.example.crownsandcoffers.ui.theme.CcColors
import com.example.crownsandcoffers.ui.theme.NumericDisplay

/** A camping knight's siege turn ([outcome] null) or the result of their roll. */
@Composable
fun SiegeScreen(
    state: GameState,
    outcome: SiegeRoll?,
    onRoll: () -> Unit,
    onAbandon: () -> Unit,
    onContinue: () -> Unit,
) {
    val me = state.current
    val siege = state.siegeBy(me.id)
    val space = outcome?.space ?: siege?.space ?: me.position
    val owner = state.land(space).ownerId?.let { state.player(it) }
    val successes = outcome?.successes ?: siege?.successes ?: 0
    val needed = outcome?.needed ?: SiegeRules.neededRoll(state, space)

    EncounterScaffold(
        icon = CcIcon.Castle,
        iconColor = CcColors.Crimson,
        title = "Siege of ${Board.spaces[space].name}",
        subtitle = if (outcome?.captured == true) "Now held by ${me.name}" else "Held by ${owner?.name ?: "the Crown"}",
    ) {
        PanelBox {
            Text("BREACHES", style = MaterialTheme.typography.labelMedium, color = CcColors.TextMuted)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.semantics { contentDescription = "$successes of ${SiegeRules.SUCCESSES_NEEDED} breaches" },
            ) {
                repeat(SiegeRules.SUCCESSES_NEEDED) { i ->
                    val shape = RoundedCornerShape(6.dp)
                    Box(
                        Modifier.size(36.dp).clip(shape)
                            .background(if (i < successes) CcColors.Crimson else CcColors.Canvas)
                            .border(1.dp, if (i < successes) CcColors.Crimson else CcColors.Hairline, shape),
                    )
                }
            }
            Text(
                "Roll $needed or more on one die for a breach. ${SiegeRules.SUCCESSES_NEEDED} breaches take the land and its buildings." +
                    if (state.land(space).mercenary) " A mercenary on the walls makes it harder." else "",
                style = MaterialTheme.typography.bodyMedium,
                color = CcColors.TextHigh,
            )
        }

        if (outcome != null) {
            PanelBox(border = if (outcome.success) CcColors.Gold else CcColors.Hairline) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    NumberDie(outcome.die, size = 64)
                    Text(
                        when {
                            outcome.captured -> "The walls fall!"
                            outcome.success -> "A breach!"
                            else -> "The walls hold"
                        },
                        style = NumericDisplay,
                        color = if (outcome.success) CcColors.Gold else CcColors.TextMuted,
                    )
                }
            }
            if (me.isAi) AiWaiting("${me.name} surveys the walls…") else CcPrimaryButton("Continue", onClick = onContinue)
        } else if (me.isAi) {
            AiWaiting("${me.name} readies the trebuchet…")
        } else {
            CcPrimaryButton("Fire the trebuchet", onClick = onRoll)
            CcSecondaryButton("Abandon siege", subtitle = "The trebuchet is lost. Take a normal turn.", onClick = onAbandon)
        }
    }
}
