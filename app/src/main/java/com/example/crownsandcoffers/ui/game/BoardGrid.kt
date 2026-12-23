package com.example.crownsandcoffers.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.game.engine.DragonRules
import com.example.crownsandcoffers.game.engine.GameEngine
import com.example.crownsandcoffers.game.model.Board
import com.example.crownsandcoffers.game.model.Building
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.Realm
import com.example.crownsandcoffers.game.model.Space
import com.example.crownsandcoffers.game.model.SpaceType
import com.example.crownsandcoffers.ui.components.CcIcon
import com.example.crownsandcoffers.ui.components.CcIconView
import com.example.crownsandcoffers.ui.theme.CcColors
import com.example.crownsandcoffers.ui.theme.NumericDisplay

fun Realm.color(): Color = when (this) {
    Realm.FARMS -> CcColors.Farms
    Realm.VILLAGES -> CcColors.Villages
    Realm.FORESTS -> CcColors.Forests
    Realm.MINES -> CcColors.Mines
    Realm.HARBOURS -> CcColors.Harbours
    Realm.TOWNS -> CcColors.Towns
    Realm.HILLS -> CcColors.Hills
    Realm.ROYAL -> CcColors.Royal
}

private fun SpaceType.icon(): CcIcon? = when (this) {
    SpaceType.TREASURY -> CcIcon.Bank
    SpaceType.DUNGEON -> CcIcon.Lock
    SpaceType.TOURNEY -> CcIcon.Trophy
    SpaceType.DRAGON -> CcIcon.Flame
    SpaceType.SMITH -> CcIcon.Hammer
    SpaceType.FLETCHER -> CcIcon.Target
    SpaceType.MERCENARY -> CcIcon.Sword
    SpaceType.DECREE -> CcIcon.Scroll
    SpaceType.WHISPERS -> CcIcon.Eye
    SpaceType.TAX -> CcIcon.Coin
    SpaceType.LAND -> null
}

private fun isCorner(i: Int) = i % 10 == 0

/** Row/column (0..10) of board space [i]. Treasury is bottom-right, play runs clockwise. */
private fun gridPos(i: Int): Pair<Int, Int> = when {
    i <= 10 -> 10 to 10 - i
    i <= 20 -> 10 - (i - 10) to 0
    i <= 30 -> 0 to i - 20
    else -> i - 30 to 10
}

private val Gap = 2.dp

@Composable
fun BoardGrid(
    state: GameState,
    inspected: Int?,
    onTileTap: (Int) -> Unit,
    onCloseInspect: () -> Unit,
    onDetails: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth().aspectRatio(1f)) {
        val cell: Dp = (maxWidth - Gap * 10) / 11

        Board.spaces.forEach { space ->
            val (r, c) = gridPos(space.index)
            Tile(
                space = space,
                state = state,
                highlighted = space.index == state.current.position || space.index == inspected,
                size = cell,
                modifier = Modifier.offset(x = (cell + Gap) * c, y = (cell + Gap) * r),
                onTap = { onTileTap(space.index) },
            )
        }

        // Centre panel
        Box(
            modifier = Modifier
                .offset(x = cell + Gap, y = cell + Gap)
                .size(cell * 9 + Gap * 8)
                .clip(RoundedCornerShape(12.dp))
                .background(CcColors.Panel)
                .border(1.dp, CcColors.Hairline, RoundedCornerShape(12.dp))
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (inspected != null) InspectPanel(state, inspected, onCloseInspect, onDetails)
            else CenterInfo(state)
        }
    }
}

@Composable
private fun Tile(
    space: Space,
    state: GameState,
    highlighted: Boolean,
    size: Dp,
    modifier: Modifier,
    onTap: () -> Unit,
) {
    val shape = RoundedCornerShape(4.dp)
    val land = state.land(space.index)
    val owner = land.ownerId?.let { state.player(it) }
    val here = state.players.filter { it.position == space.index && !it.bankrupt }
    val besieged = state.siegeOn(space.index) != null
    val dragonHere = DragonRules.isAwake(state) && state.dragonPos == space.index

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(CcColors.Panel)
            .border(
                width = if (highlighted || besieged) 2.dp else 1.dp,
                color = when {
                    highlighted -> CcColors.Gold
                    besieged -> CcColors.Crimson // under siege
                    else -> CcColors.Hairline
                },
                shape = shape,
            )
            .clickable(role = Role.Button, onClick = onTap)
            .semantics { contentDescription = space.name },
    ) {
        // 3dp realm bar
        space.realm?.let {
            Box(Modifier.fillMaxWidth().height(3.dp).background(it.color()))
        }
        // Space icon
        space.type.icon()?.let {
            CcIconView(
                icon = it,
                tint = if (isCorner(space.index)) CcColors.Gold else CcColors.TextMuted,
                size = size * 0.55f,
                strokeWidth = 1.5.dp,
                modifier = Modifier.align(Alignment.Center),
            )
        }
        // Building letter
        if (land.building != Building.NONE) {
            Text(
                text = land.building.label.first().toString(),
                style = MaterialTheme.typography.labelSmall,
                color = CcColors.TextHigh,
                modifier = Modifier.align(Alignment.Center),
            )
        }
        // The dragon, when it's out roaming or awake at home
        if (dragonHere) {
            CcIconView(
                icon = CcIcon.Flame,
                tint = CcColors.Crimson,
                size = size * 0.45f,
                strokeWidth = 1.5.dp,
                modifier = Modifier.align(Alignment.BottomStart).padding(1.dp),
            )
        }
        // Mercenary: small crimson square, top-right
        if (land.mercenary) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(top = 5.dp, end = 2.dp).size(6.dp)
                    .clip(RoundedCornerShape(1.dp)).background(CcColors.Crimson),
            )
        }
        // Owner dot
        if (owner != null) {
            Box(
                Modifier.align(Alignment.BottomEnd).padding(2.dp).size(7.dp)
                    .clip(CircleShape).background(owner.color),
            )
        }
        // Player tokens
        here.forEachIndexed { i, p ->
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 2.dp + 7.dp * (i % 3), y = 5.dp + 7.dp * (i / 3))
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(CcColors.Canvas)
                    .padding(1.5.dp)
                    .clip(CircleShape)
                    .background(p.color),
            )
        }
    }
}

@Composable
private fun CenterInfo(state: GameState) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Crowns & Coffers", style = MaterialTheme.typography.titleMedium, color = CcColors.Gold)
        val roll = state.lastRoll
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Die(roll?.first)
            Die(roll?.second)
        }
        Text(
            text = state.log.lastOrNull() ?: "",
            style = MaterialTheme.typography.bodySmall,
            color = CcColors.TextMuted,
            textAlign = TextAlign.Center,
            maxLines = 3,
        )
        Text(
            text = "TOURNEY POT · ${state.tourneyPot}",
            style = MaterialTheme.typography.labelSmall,
            color = CcColors.TextMuted,
        )
    }
}

@Composable
private fun Die(value: Int?) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(CcColors.Parchment),
        contentAlignment = Alignment.Center,
    ) {
        Text(value?.toString() ?: "–", style = NumericDisplay.copy(fontSize = NumericDisplay.fontSize * 0.8f), color = CcColors.Ink)
    }
}

@Composable
private fun InspectPanel(state: GameState, index: Int, onClose: () -> Unit, onDetails: (Int) -> Unit) {
    val space = Board.spaces[index]
    val land = state.land(index)
    val owner = land.ownerId?.let { state.player(it) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        space.realm?.let {
            Text(it.label.uppercase(), style = MaterialTheme.typography.labelMedium, color = it.color())
        }
        Text(space.name, style = MaterialTheme.typography.headlineSmall, color = CcColors.TextHigh, textAlign = TextAlign.Center)
        if (space.type == SpaceType.LAND) {
            Text("Price ${space.price} · base tribute ${space.baseTribute}", style = MaterialTheme.typography.bodySmall, color = CcColors.TextMuted)
            Text(
                text = owner?.let { "${it.name} · ${land.building.label} · tribute ${GameEngine.tributeFor(state, index)}" } ?: "Unowned",
                style = MaterialTheme.typography.bodySmall,
                color = owner?.color ?: CcColors.TextMuted,
                textAlign = TextAlign.Center,
            )
        } else if (space.taxAmount > 0) {
            Text("Pay ${space.taxAmount} gold", style = MaterialTheme.typography.bodySmall, color = CcColors.TextMuted)
        }
        Row {
            if (space.type == SpaceType.LAND) {
                TextButton(onClick = { onDetails(index) }) {
                    Text("DETAILS", style = MaterialTheme.typography.labelMedium, color = CcColors.Gold)
                }
            }
            TextButton(onClick = onClose) {
                Text("CLOSE", style = MaterialTheme.typography.labelMedium, color = CcColors.TextMuted)
            }
        }
    }
}
