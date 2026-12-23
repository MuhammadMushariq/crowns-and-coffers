package com.example.crownsandcoffers.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.game.engine.GameEngine
import com.example.crownsandcoffers.game.model.Board
import com.example.crownsandcoffers.game.model.Building
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.ui.components.CcPrimaryButton
import com.example.crownsandcoffers.ui.components.CcSecondaryButton
import com.example.crownsandcoffers.ui.theme.CcColors

private val InkMuted = Color(0xFF5C4D38)
private val ParchmentLine = Color(0xFFDCCFB0)

/**
 * Land detail: tribute table, arrow range, and Build / Sell / Pledge / Repay.
 * Actions only show for the current (human) player's own land.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LandDetailSheet(
    state: GameState,
    spaceIndex: Int,
    onDismiss: () -> Unit,
    onBuild: () -> Unit,
    onSell: () -> Unit,
    onPledge: () -> Unit,
    onRepay: () -> Unit,
    onShowOnBoard: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val space = Board.spaces[spaceIndex]
    val realm = space.realm!!
    val land = state.land(spaceIndex)
    val owner = land.ownerId?.let { state.player(it) }
    val manage = GameEngine.canManage(state, spaceIndex) && !state.current.isAi
    val fullRealm = owner != null && GameEngine.ownsWholeRealm(state, owner.id, spaceIndex)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CcColors.Parchment,
        contentColor = CcColors.Ink,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = InkMuted) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding(),
        ) {
            // Realm header band
            Box(Modifier.fillMaxWidth().height(6.dp).background(realm.color()))
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column {
                    Text(realm.label.uppercase(), style = MaterialTheme.typography.labelMedium, color = InkMuted)
                    Text(space.name, style = MaterialTheme.typography.headlineMedium, color = CcColors.Ink)
                    Text(
                        owner?.let { "Owned by ${it.name} · ${land.building.label}" } ?: "Unowned · ${space.price} gold",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted,
                    )
                }

                if (land.mercenary || GameEngine.isPoisoned(state, spaceIndex)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (land.mercenary) {
                            Text("Guarded by a mercenary: +2 defence in duels here.", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        }
                        if (GameEngine.isPoisoned(state, spaceIndex)) {
                            Text("Poisoned well: tribute halved until the end of round ${state.poisoned[spaceIndex]}.", style = MaterialTheme.typography.bodySmall, color = CcColors.Crimson)
                        }
                    }
                }

                if (land.pledged) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, CcColors.Crimson, RoundedCornerShape(8.dp))
                            .padding(10.dp),
                    ) {
                        Text("PLEDGED · NO TRIBUTE UNTIL REPAID", style = MaterialTheme.typography.labelMedium, color = CcColors.Crimson)
                    }
                }

                TributeTable(
                    base = space.baseTribute,
                    current = when {
                        land.pledged || owner == null -> -1
                        land.building != Building.NONE -> land.building.ordinal + 1
                        fullRealm -> 1
                        else -> 0
                    },
                )

                ArrowRange(spaceIndex)

                if (manage) {
                    Actions(state, spaceIndex, onBuild, onSell, onPledge, onRepay)
                } else if (owner != null && owner.id != state.current.id) {
                    Text(
                        "Only ${owner.name} can manage this land, on their turn.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                    )
                }

                TextButton(onClick = onShowOnBoard, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("SHOW ON BOARD", style = MaterialTheme.typography.labelMedium, color = CcColors.Ink)
                }
            }
        }
    }
}

/** Rows: Base, Full realm, Tower, Keep, Castle. [current] is the highlighted row (-1 = none). */
@Composable
private fun TributeTable(base: Int, current: Int) {
    val rows = listOf(
        "Base" to base,
        "Full realm" to base * 2,
        Building.TOWER.label to base * Building.TOWER.tributeMultiplier,
        Building.KEEP.label to base * Building.KEEP.tributeMultiplier,
        Building.CASTLE.label to base * Building.CASTLE.tributeMultiplier,
    )
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, ParchmentLine, shape),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text("LEVEL", style = MaterialTheme.typography.labelSmall, color = InkMuted, modifier = Modifier.weight(1f))
            Text("TRIBUTE", style = MaterialTheme.typography.labelSmall, color = InkMuted)
        }
        rows.forEachIndexed { i, (label, value) ->
            val active = i == current
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (active) CcColors.Gold else Color.Transparent)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CcColors.Ink,
                    modifier = Modifier.weight(1f),
                )
                Text("$value", style = MaterialTheme.typography.titleMedium, color = CcColors.Ink)
            }
        }
    }
}

/** Five spaces centred on this land; the two either side are what its towers will cover. */
@Composable
private fun ArrowRange(spaceIndex: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("ARROW RANGE", style = MaterialTheme.typography.labelSmall, color = InkMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            (-2..2).forEach { d ->
                val i = (spaceIndex + d + Board.SIZE) % Board.SIZE
                val isSelf = d == 0
                val shape = RoundedCornerShape(4.dp)
                Box(
                    Modifier
                        .size(width = 52.dp, height = 28.dp)
                        .clip(shape)
                        .background(if (isSelf) CcColors.Ink else CcColors.Gold.copy(alpha = 0.35f))
                        .border(1.dp, if (isSelf) CcColors.Ink else CcColors.Gold, shape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        Board.spaces[i].name.take(6),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelf) CcColors.Parchment else CcColors.Ink,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
        Text(
            "Buildings fire on knights passing within 2 spaces once knights arrive.",
            style = MaterialTheme.typography.bodySmall,
            color = InkMuted,
        )
    }
}

@Composable
private fun Actions(
    state: GameState,
    spaceIndex: Int,
    onBuild: () -> Unit,
    onSell: () -> Unit,
    onPledge: () -> Unit,
    onRepay: () -> Unit,
) {
    val land = state.land(spaceIndex)
    val buildReason = GameEngine.buildBlockReason(state, spaceIndex)
    val nextCost = GameEngine.nextBuildCost(spaceIndex, land.building)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (nextCost != null) {
            val next = Building.entries[land.building.ordinal + 1]
            CcPrimaryButton("Build ${next.label} · $nextCost", onClick = onBuild, enabled = buildReason == null)
        }
        if (buildReason != null) {
            Text(buildReason, style = MaterialTheme.typography.bodySmall, color = InkMuted)
        }
        if (land.building != Building.NONE) {
            CcSecondaryButton(
                "Sell ${land.building.label} · +${GameEngine.sellValue(spaceIndex, land.building)}",
                onClick = onSell,
            )
        }
        when {
            land.pledged -> {
                val cost = GameEngine.repayCost(spaceIndex)
                CcPrimaryButton("Repay pledge · $cost", onClick = onRepay, enabled = state.current.gold >= cost)
            }
            land.building == Building.NONE ->
                CcSecondaryButton("Pledge land · +${GameEngine.pledgeValue(spaceIndex)}", onClick = onPledge)
            else -> Text("Sell all buildings here before pledging.", style = MaterialTheme.typography.bodySmall, color = InkMuted)
        }
    }
}
