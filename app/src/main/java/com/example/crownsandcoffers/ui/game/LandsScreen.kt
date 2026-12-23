package com.example.crownsandcoffers.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.game.engine.GameEngine
import com.example.crownsandcoffers.game.model.Board
import com.example.crownsandcoffers.game.model.Building
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.Realm
import com.example.crownsandcoffers.ui.theme.CcColors
import com.example.crownsandcoffers.ui.theme.NumericDisplay

/**
 * Lands tab: one player's properties grouped by realm.
 * Starts on the current player; chips at the top switch to anyone else's holdings.
 * Tapping a land you own opens its Land detail sheet.
 */
@Composable
fun LandsScreen(
    state: GameState,
    onLandTap: (Int) -> Unit,
) {
    var viewedId by remember(state.current.id) { mutableIntStateOf(state.current.id) }
    val viewed = state.player(viewedId)
    val ownedRealms = Realm.entries.filter { realm ->
        Board.landsIn(realm).any { state.land(it).ownerId == viewedId }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CcColors.Canvas)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Title + worth
        Row(verticalAlignment = Alignment.Bottom) {
            Text("Lands", style = MaterialTheme.typography.headlineMedium, color = CcColors.TextHigh, modifier = Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text("LAND VALUE", style = MaterialTheme.typography.labelSmall, color = CcColors.TextMuted)
                Text("%,d".format(GameEngine.landValue(state, viewedId)), style = NumericDisplay, color = CcColors.Gold)
            }
        }

        // Whose lands
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            state.players.forEach { p ->
                val shape = RoundedCornerShape(8.dp)
                val selected = p.id == viewedId
                Row(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(shape)
                        .background(if (selected) CcColors.Panel else CcColors.Canvas)
                        .border(1.dp, if (selected) CcColors.Gold else CcColors.Hairline, shape)
                        .clickable(role = Role.Tab) { viewedId = p.id }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.size(9.dp).clip(CircleShape).background(p.color))
                    Text(p.name, style = MaterialTheme.typography.bodyMedium, color = if (selected) CcColors.TextHigh else CcColors.TextMuted)
                }
            }
        }

        if (ownedRealms.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("No lands yet", style = MaterialTheme.typography.headlineSmall, color = CcColors.TextHigh)
                Text(
                    "${viewed.name} hasn't bought any land. Land on an unowned space to buy it.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CcColors.TextMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }

        ownedRealms.forEach { realm ->
            RealmSection(state, realm, viewedId, onLandTap)
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun RealmSection(state: GameState, realm: Realm, playerId: Int, onLandTap: (Int) -> Unit) {
    val lands = Board.landsIn(realm)
    val owned = lands.count { state.land(it).ownerId == playerId }
    val full = owned == lands.size

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Realm header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(realm.color()))
            Text(
                realm.label.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = CcColors.TextHigh,
                modifier = Modifier.padding(start = 8.dp).weight(1f),
            )
            Text(
                if (full) "FULL REALM · CAN BUILD" else "$owned OF ${lands.size}",
                style = MaterialTheme.typography.labelSmall,
                color = if (full) CcColors.Gold else CcColors.TextMuted,
            )
        }

        val shape = RoundedCornerShape(12.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(CcColors.Panel)
                .border(1.dp, CcColors.Hairline, shape),
        ) {
            lands.forEachIndexed { i, index ->
                if (i > 0) HorizontalDivider(color = CcColors.Hairline)
                LandRow(state, index, playerId, onLandTap)
            }
        }
    }
}

@Composable
private fun LandRow(state: GameState, index: Int, playerId: Int, onLandTap: (Int) -> Unit) {
    val space = Board.spaces[index]
    val land = state.land(index)
    val mine = land.ownerId == playerId
    val owner = land.ownerId?.let { state.player(it) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (mine) Modifier.clickable(role = Role.Button) { onLandTap(index) } else Modifier)
            .alpha(if (mine) 1f else 0.55f)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(space.name, style = MaterialTheme.typography.titleMedium, color = if (mine) CcColors.TextHigh else CcColors.TextMuted)
            if (mine) {
                Text(
                    if (land.pledged) "Pledged · no tribute" else "Price ${space.price} · Tribute ${GameEngine.tributeFor(state, index)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (land.pledged) CcColors.Crimson else CcColors.TextMuted,
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (owner != null) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(owner.color))
                        Spacer(Modifier.width(5.dp))
                    }
                    Text(
                        owner?.let { "Owned by ${it.name}" } ?: "Unowned · ${space.price}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CcColors.TextMuted,
                    )
                }
            }
        }
        if (mine) BuildingSteps(land.building)
    }
}

/** Three small steps: Tower → Keep → Castle. Filled steps are built. */
@Composable
private fun BuildingSteps(building: Building) {
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(3) { step ->
                val built = building.ordinal > step
                val shape = RoundedCornerShape(2.dp)
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(shape)
                        .background(if (built) CcColors.Gold else CcColors.Canvas)
                        .border(1.dp, if (built) CcColors.Gold else CcColors.Hairline, shape),
                )
            }
        }
        Text(
            if (building == Building.NONE) "NO BUILDING" else building.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = CcColors.TextMuted,
        )
    }
}
