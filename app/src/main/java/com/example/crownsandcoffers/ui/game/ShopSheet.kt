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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.game.engine.KnightRules
import com.example.crownsandcoffers.game.engine.SiegeRules
import com.example.crownsandcoffers.game.model.Armour
import com.example.crownsandcoffers.game.model.Board
import com.example.crownsandcoffers.game.model.Bow
import com.example.crownsandcoffers.game.model.Building
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.SpaceType
import com.example.crownsandcoffers.game.model.Weapon
import com.example.crownsandcoffers.ui.components.CcIcon
import com.example.crownsandcoffers.ui.components.CcIconView
import com.example.crownsandcoffers.ui.components.CcPrimaryButton
import com.example.crownsandcoffers.ui.components.CcSecondaryButton
import com.example.crownsandcoffers.ui.theme.CcColors

/** Actions the shop sheet can send. */
data class ShopActions(
    val buyArmour: (Armour) -> Unit,
    val buyWeapon: (Weapon) -> Unit,
    val repair: (Int) -> Unit,
    val buyTrebuchet: () -> Unit,
    val buyBow: (Bow) -> Unit,
    val hireMercenary: (Int) -> Unit,
    val leave: () -> Unit,
)

/** Blacksmith, Fletcher or Mercenary Camp. Closing the sheet leaves the shop. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopSheet(state: GameState, type: SpaceType, actions: ShopActions) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val me = state.current
    val (title, icon, blurb) = when (type) {
        SpaceType.SMITH -> Triple("Blacksmith", CcIcon.Hammer, "Armour, weapons and repairs.")
        SpaceType.FLETCHER -> Triple("Fletcher", CcIcon.Target, "Bows. Longbows and crossbows also extend your towers' reach.")
        else -> Triple("Mercenary Camp", CcIcon.Sword, "Station a guard on your land: +${KnightRules.MERCENARY_DEFENCE} defence in duels there.")
    }

    ModalBottomSheet(
        onDismissRequest = actions.leave,
        sheetState = sheetState,
        containerColor = CcColors.Panel,
        contentColor = CcColors.TextHigh,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = CcColors.Hairline) },
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(CcColors.Canvas), contentAlignment = Alignment.Center) {
                    CcIconView(icon, CcColors.Gold, size = 24.dp)
                }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(title, style = MaterialTheme.typography.headlineMedium, color = CcColors.TextHigh)
                    Text(blurb, style = MaterialTheme.typography.bodySmall, color = CcColors.TextMuted)
                }
            }
            Text("YOUR GOLD · ${"%,d".format(me.gold)}", style = MaterialTheme.typography.labelMedium, color = CcColors.Gold)

            when (type) {
                SpaceType.SMITH -> {
                    Section("ARMOUR") {
                        Armour.entries.forEach { a ->
                            ItemRow(
                                name = a.label,
                                detail = "Defence ${a.defence} · durability ${a.maxDurability}",
                                state = when {
                                    a == me.armour -> ItemState.Equipped
                                    a.ordinal < me.armour.ordinal -> ItemState.Outgrown
                                    me.gold < a.cost -> ItemState.TooDear(a.cost)
                                    else -> ItemState.Buy(a.cost)
                                },
                                onBuy = { actions.buyArmour(a) },
                            )
                        }
                    }
                    val missing = KnightRules.missingDurability(me)
                    Section("REPAIRS") {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(me.armour.label, style = MaterialTheme.typography.titleMedium, color = CcColors.TextHigh)
                            DurabilityBar(me.armourDurability, me.armour.maxDurability)
                            if (missing == 0) {
                                Text("Your armour is in perfect shape.", style = MaterialTheme.typography.bodySmall, color = CcColors.TextMuted)
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CcSecondaryButton(
                                        "1 point",
                                        subtitle = "${KnightRules.REPAIR_COST} gold",
                                        onClick = { actions.repair(1) },
                                        enabled = me.gold >= KnightRules.REPAIR_COST,
                                        modifier = Modifier.weight(1f),
                                    )
                                    CcSecondaryButton(
                                        "All $missing",
                                        subtitle = "${missing * KnightRules.REPAIR_COST} gold",
                                        onClick = { actions.repair(missing) },
                                        enabled = me.gold >= missing * KnightRules.REPAIR_COST,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                    Section("WEAPONS") {
                        Weapon.entries.forEach { w ->
                            ItemRow(
                                name = w.label,
                                detail = "Attack +${w.attack}",
                                state = when {
                                    w == me.weapon -> ItemState.Equipped
                                    w.ordinal < me.weapon.ordinal -> ItemState.Outgrown
                                    me.gold < w.cost -> ItemState.TooDear(w.cost)
                                    else -> ItemState.Buy(w.cost)
                                },
                                onBuy = { actions.buyWeapon(w) },
                            )
                        }
                    }
                    Section("SIEGE ENGINES") {
                        ItemRow(
                            name = "Trebuchet",
                            detail = "Lay siege to a rival's land instead of paying. Used up when the siege begins.",
                            state = when {
                                me.hasTrebuchet -> ItemState.Equipped
                                me.gold < SiegeRules.TREBUCHET_COST -> ItemState.TooDear(SiegeRules.TREBUCHET_COST)
                                else -> ItemState.Buy(SiegeRules.TREBUCHET_COST)
                            },
                            onBuy = actions.buyTrebuchet,
                        )
                    }
                }

                SpaceType.FLETCHER -> Section("BOWS") {
                    val owned = me.bow?.ordinal ?: -1
                    Bow.entries.forEach { b ->
                        ItemRow(
                            name = b.label,
                            detail = "Range ${b.range} · +${b.bonus} to hit" + if (b != Bow.SHORTBOW) " · towers +1 range" else "",
                            state = when {
                                b == me.bow -> ItemState.Equipped
                                b.ordinal < owned -> ItemState.Outgrown
                                me.gold < b.cost -> ItemState.TooDear(b.cost)
                                else -> ItemState.Buy(b.cost)
                            },
                            onBuy = { actions.buyBow(b) },
                        )
                    }
                }

                else -> {
                    val mine = state.lands.filter { it.value.ownerId == me.id }.keys.sorted()
                    if (mine.isEmpty()) {
                        Text("You don't own any land to guard yet.", style = MaterialTheme.typography.bodyMedium, color = CcColors.TextMuted)
                    } else {
                        Section("YOUR LANDS") {
                            mine.forEach { i ->
                                val land = state.land(i)
                                ItemRow(
                                    name = Board.spaces[i].name,
                                    detail = (if (land.building == Building.NONE) "No building" else land.building.label),
                                    state = when {
                                        land.mercenary -> ItemState.Guarded
                                        me.gold < KnightRules.MERCENARY_COST -> ItemState.TooDear(KnightRules.MERCENARY_COST)
                                        else -> ItemState.Buy(KnightRules.MERCENARY_COST, "Station")
                                    },
                                    dot = Board.spaces[i].realm?.color(),
                                    onBuy = { actions.hireMercenary(i) },
                                )
                            }
                        }
                    }
                }
            }

            CcPrimaryButton("Leave shop", onClick = actions.leave)
        }
    }
}

private sealed interface ItemState {
    data object Equipped : ItemState
    data object Outgrown : ItemState
    data object Guarded : ItemState
    data class TooDear(val cost: Int) : ItemState
    data class Buy(val cost: Int, val verb: String = "Buy") : ItemState
}

@Composable
private fun Section(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = CcColors.TextMuted)
        val shape = RoundedCornerShape(12.dp)
        Column(Modifier.fillMaxWidth().clip(shape).background(CcColors.Canvas).border(1.dp, CcColors.Hairline, shape)) {
            content()
        }
    }
}

@Composable
private fun ItemRow(
    name: String,
    detail: String,
    state: ItemState,
    onBuy: () -> Unit,
    dot: androidx.compose.ui.graphics.Color? = null,
) {
    Column {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (dot != null) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(dot))
                Box(Modifier.width(10.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleMedium, color = CcColors.TextHigh)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = CcColors.TextMuted)
            }
            when (state) {
                ItemState.Equipped -> Tag("EQUIPPED", CcColors.Gold)
                ItemState.Outgrown -> Tag("OWNED BETTER", CcColors.TextMuted)
                ItemState.Guarded -> Tag("GUARDED", CcColors.Gold)
                is ItemState.TooDear -> Tag("${state.cost} GOLD", CcColors.Hairline)
                is ItemState.Buy -> ShopBuyButton("${state.verb} ${state.cost}", onBuy)
            }
        }
        HorizontalDivider(color = CcColors.Hairline)
    }
}

@Composable
private fun Tag(text: String, color: androidx.compose.ui.graphics.Color) {
    Box(Modifier.height(48.dp), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

/**
 * Compact gold button for shop rows. Sizes itself to its label (at least 96dp wide)
 * with slim side padding, and never wraps, so "Buy 150" or "Station 100" always fits on one line.
 */
@Composable
private fun ShopBuyButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.height(44.dp).widthIn(min = 96.dp),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = CcColors.Gold, contentColor = CcColors.Canvas),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
    }
}