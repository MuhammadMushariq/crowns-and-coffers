package com.example.crownsandcoffers.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.game.model.Board
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.TowerFireReport
import com.example.crownsandcoffers.ui.components.CcIcon
import com.example.crownsandcoffers.ui.components.CcIconView
import com.example.crownsandcoffers.ui.components.CcPrimaryButton
import com.example.crownsandcoffers.ui.theme.CcColors
import kotlinx.coroutines.delay

/** Arrows fired at a passing knight: each tower, the die, blocked or the toll paid. */
@Composable
fun TowerFireOverlay(state: GameState, report: TowerFireReport, onDone: () -> Unit) {
    val victim = state.player(report.victimId)
    val currentOnDone by rememberUpdatedState(onDone)
    // AI moves close by themselves so the game keeps flowing
    if (victim.isAi) {
        LaunchedEffect(report.seq) {
            delay(2200)
            currentOnDone()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
        contentAlignment = Alignment.Center,
    ) {
        val shape = RoundedCornerShape(16.dp)
        Column(
            Modifier.width(330.dp).clip(shape).background(CcColors.Panel).border(1.dp, CcColors.Crimson, shape).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CcIconView(CcIcon.Target, CcColors.Crimson, size = 28.dp)
                Column(Modifier.padding(start = 10.dp)) {
                    Text("Tower fire!", style = MaterialTheme.typography.headlineSmall, color = CcColors.TextHigh)
                    Text(
                        "${victim.name}'s ${victim.armour.label} blocks on a roll of ${victim.defence} or less",
                        style = MaterialTheme.typography.bodySmall,
                        color = CcColors.TextMuted,
                    )
                }
            }

            val listShape = RoundedCornerShape(12.dp)
            Column(Modifier.fillMaxWidth().clip(listShape).background(CcColors.Canvas).border(1.dp, CcColors.Hairline, listShape)) {
                report.shots.forEachIndexed { i, shot ->
                    if (i > 0) HorizontalDivider(color = CcColors.Hairline)
                    val owner = state.player(shot.ownerId)
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(9.dp).clip(CircleShape).background(owner.color))
                        Column(Modifier.weight(1f).padding(start = 10.dp)) {
                            Text("${owner.name}'s ${shot.building.label}", style = MaterialTheme.typography.bodyLarge, color = CcColors.TextHigh)
                            Text("${Board.spaces[shot.space].name} · rolled ${shot.die}", style = MaterialTheme.typography.bodySmall, color = CcColors.TextMuted)
                        }
                        Text(
                            if (shot.blocked) "BLOCKED" else "−${shot.toll}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (shot.blocked) CcColors.Gold else CcColors.Crimson,
                        )
                    }
                }
            }

            Row {
                Text("TOTAL PAID", style = MaterialTheme.typography.labelMedium, color = CcColors.TextMuted, modifier = Modifier.weight(1f))
                Text("${report.totalPaid}", style = MaterialTheme.typography.titleMedium, color = if (report.totalPaid > 0) CcColors.Crimson else CcColors.Gold)
            }

            if (victim.isAi) {
                Text("Moving on…", style = MaterialTheme.typography.bodySmall, color = CcColors.TextMuted)
            } else {
                CcPrimaryButton("Continue", onClick = onDone)
            }
        }
    }
}
