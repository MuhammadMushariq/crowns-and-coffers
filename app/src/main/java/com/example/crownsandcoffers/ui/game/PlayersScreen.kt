package com.example.crownsandcoffers.ui.game

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.game.engine.GameEngine
import com.example.crownsandcoffers.game.model.Board
import com.example.crownsandcoffers.game.model.Building
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.Player
import com.example.crownsandcoffers.ui.components.CcIcon
import com.example.crownsandcoffers.ui.components.CcIconView
import com.example.crownsandcoffers.ui.theme.CcColors
import com.example.crownsandcoffers.ui.theme.NumericDisplay

/** Players & scoreboard: everyone ranked by total worth. Tap a card to see their lands. */
@Composable
fun PlayersScreen(state: GameState, onBack: () -> Unit) {
    var expandedId by remember { mutableStateOf<Int?>(null) }
    val ranked = state.players.sortedWith(
        compareBy<Player> { it.bankrupt }.thenByDescending { GameEngine.worth(state, it.id) },
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CcColors.Canvas)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp).semantics { contentDescription = "Back to board" }) {
                CcIconView(CcIcon.Back, CcColors.TextHigh, size = 22.dp)
            }
            Text("Players", style = MaterialTheme.typography.headlineMedium, color = CcColors.TextHigh)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            RoundProgress(state.round, state.roundLimit)

            ranked.forEachIndexed { rank, p ->
                PlayerCard(
                    state = state,
                    player = p,
                    rank = rank + 1,
                    isTurn = p.id == state.current.id,
                    expanded = expandedId == p.id,
                    onToggle = { expandedId = if (expandedId == p.id) null else p.id },
                )
            }

            Text(
                "Win by building ${GameEngine.CASTLES_TO_WIN} castles in ${GameEngine.CASTLES_TO_WIN} realms, or be the richest when round ${state.roundLimit} ends.",
                style = MaterialTheme.typography.bodySmall,
                color = CcColors.TextMuted,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun RoundProgress(round: Int, limit: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row {
            Text("ROUND", style = MaterialTheme.typography.labelMedium, color = CcColors.TextMuted, modifier = Modifier.weight(1f))
            Text("$round OF $limit", style = MaterialTheme.typography.labelMedium, color = CcColors.TextHigh)
        }
        Box(
            Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(CcColors.Hairline),
        ) {
            Box(
                Modifier.fillMaxWidth((round.toFloat() / limit).coerceIn(0f, 1f)).height(4.dp).background(CcColors.Gold),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerCard(
    state: GameState,
    player: Player,
    rank: Int,
    isTurn: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    val ownedLands = state.lands.filter { it.value.ownerId == player.id }.keys.sorted()
    val castleRealms = state.lands
        .filter { it.value.ownerId == player.id && it.value.building == Building.CASTLE }
        .keys.mapNotNull { Board.spaces[it].realm }.distinct().size

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CcColors.Panel)
            .border(if (isTurn) 2.dp else 1.dp, if (isTurn) CcColors.Gold else CcColors.Hairline, shape)
            .clickable(role = Role.Button, onClick = onToggle)
            .alpha(if (player.bankrupt) 0.55f else 1f)
            .animateContentSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Top row: rank, avatar, name, badges
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("$rank", style = MaterialTheme.typography.titleMedium, color = CcColors.TextMuted, modifier = Modifier.width(22.dp))
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(player.color),
                contentAlignment = Alignment.Center,
            ) {
                Text(player.name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = CcColors.Canvas)
            }
            Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(player.name, style = MaterialTheme.typography.titleMedium, color = CcColors.TextHigh)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (isTurn) Badge("YOUR TURN", CcColors.Gold)
                    if (player.isAi) Badge("AI", CcColors.TextMuted)
                    if (player.inDungeon) Badge("IN DUNGEON", CcColors.Crimson)
                    if (player.bankrupt) Badge("RUINED", CcColors.Crimson)
                    if (player.dragonslayer) Badge("DRAGONSLAYER", CcColors.Gold)
                }
                // Vassalage gets its own line: it can be long
                player.lordId?.let { lordId ->
                    Badge("VASSAL OF ${state.player(lordId).name.uppercase()}", state.player(lordId).color)
                }
                val vassals = state.players.filter { it.lordId == player.id && !it.bankrupt }
                if (vassals.isNotEmpty()) {
                    Text(
                        "Lord of ${vassals.joinToString { it.name }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CcColors.TextMuted,
                    )
                }
            }
            CastleSlots(castleRealms)
        }

        // Stats
        Row {
            Stat("GOLD", "%,d".format(player.gold), Modifier.weight(1f))
            Stat("LANDS", "${ownedLands.size}", Modifier.weight(1f))
            Stat("WORTH", "%,d".format(GameEngine.worth(state, player.id)), Modifier.weight(1f), CcColors.Gold)
        }

        // Expanded: their lands as realm-coloured squares
        if (expanded) {
            HorizontalDivider(color = CcColors.Hairline)
            if (ownedLands.isEmpty()) {
                Text("No lands yet.", style = MaterialTheme.typography.bodySmall, color = CcColors.TextMuted)
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ownedLands.forEach { index ->
                        val space = Board.spaces[index]
                        val building = state.land(index).building
                        Box(
                            Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(space.realm!!.color())
                                .semantics { contentDescription = "${space.name}, ${building.label}" },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (building != Building.NONE) {
                                Text(building.label.first().toString(), style = MaterialTheme.typography.labelMedium, color = CcColors.Ink)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Badge(text: String, color: Color) {
    Box(
        Modifier
            .clip(RoundedCornerShape(4.dp))
            .border(1.dp, color, RoundedCornerShape(4.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

/** Three castle slots — filled ones are castles in different realms (3 wins). */
@Composable
private fun CastleSlots(count: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.semantics { contentDescription = "$count of ${GameEngine.CASTLES_TO_WIN} castles" },
    ) {
        repeat(GameEngine.CASTLES_TO_WIN) { i ->
            CcIconView(
                CcIcon.Castle,
                tint = if (i < count) CcColors.Gold else CcColors.Hairline,
                size = 18.dp,
                strokeWidth = 1.5.dp,
            )
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier, color: Color = CcColors.TextHigh) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = CcColors.TextMuted)
        Text(value, style = NumericDisplay.copy(fontSize = MaterialTheme.typography.headlineSmall.fontSize), color = color)
    }
}
