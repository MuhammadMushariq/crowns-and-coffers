package com.example.crownsandcoffers.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.game.engine.GameEngine
import com.example.crownsandcoffers.game.engine.SeasonRules
import com.example.crownsandcoffers.game.engine.TradeRules
import com.example.crownsandcoffers.game.model.Board
import com.example.crownsandcoffers.game.model.Building
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.game.model.PendingAction
import com.example.crownsandcoffers.game.model.TradeOffer
import com.example.crownsandcoffers.ui.components.CcIcon
import com.example.crownsandcoffers.ui.components.CcIconView
import com.example.crownsandcoffers.ui.components.CcPrimaryButton
import com.example.crownsandcoffers.ui.components.CcSecondaryButton
import com.example.crownsandcoffers.ui.theme.CcColors

private const val GOLD_STEP = 50

/** Build a trade offer on your turn: choose a partner, then what each side hands over. */
@Composable
fun TradeScreen(
    state: GameState,
    onPropose: (TradeOffer) -> Unit,
    onClose: () -> Unit,
) {
    val me = state.current
    val partners = TradeRules.partners(state)
    var partnerId by remember { mutableIntStateOf(partners.firstOrNull() ?: -1) }
    var giveGold by remember(partnerId) { mutableIntStateOf(0) }
    var getGold by remember(partnerId) { mutableIntStateOf(0) }
    var giveLands by remember(partnerId) { mutableStateOf(setOf<Int>()) }
    var getLands by remember(partnerId) { mutableStateOf(setOf<Int>()) }
    var giveCardIdx by remember(partnerId) { mutableStateOf(setOf<Int>()) }

    if (partnerId == -1) {
        EncounterScaffold(CcIcon.Coin, CcColors.Gold, "Trade", "Nobody to trade with") {
            CcSecondaryButton("Back", onClick = onClose)
        }
        return
    }
    val partner = state.player(partnerId)
    val offer = TradeOffer(
        fromId = me.id,
        toId = partnerId,
        giveGold = giveGold,
        giveLands = giveLands,
        giveCards = giveCardIdx.sorted().map { me.hand[it] },
        getGold = getGold,
        getLands = getLands,
    )
    val valid = TradeRules.isValid(state, offer)
    val bonus = SeasonRules.tradeBonus(state)

    EncounterScaffold(
        icon = CcIcon.Coin,
        iconColor = CcColors.Gold,
        title = "Trade",
        subtitle = if (bonus > 0) "Peace: each side gets $bonus gold for any deal" else "Lands, gold and Whisper cards. Gear stays with its knight.",
    ) {
        // Partner
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            partners.forEach { id ->
                val p = state.player(id)
                val selected = id == partnerId
                val shape = RoundedCornerShape(8.dp)
                Row(
                    Modifier.height(40.dp).clip(shape)
                        .background(if (selected) CcColors.Panel else CcColors.Canvas)
                        .border(1.dp, if (selected) CcColors.Gold else CcColors.Hairline, shape)
                        .clickable(role = Role.Tab) { partnerId = id }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.size(9.dp).clip(CircleShape).background(p.color))
                    Text(p.name, style = MaterialTheme.typography.bodyMedium, color = if (selected) CcColors.TextHigh else CcColors.TextMuted)
                }
            }
        }

        // What you give
        PanelBox {
            Text("YOU GIVE", style = MaterialTheme.typography.labelMedium, color = CcColors.Gold)
            GoldStepper(giveGold, max = me.gold, label = "Gold (you have ${"%,d".format(me.gold)})") { giveGold = it }
            LandToggles(state, TradeRules.tradableLands(state, me.id), giveLands) { giveLands = it }
            if (me.hand.isNotEmpty()) {
                Text("WHISPER CARDS", style = MaterialTheme.typography.labelSmall, color = CcColors.TextMuted)
                me.hand.forEachIndexed { i, card ->
                    ToggleRow(card.title, card.timing.name.lowercase().replace('_', ' '), i in giveCardIdx, CardStyle.Whisper.border) {
                        giveCardIdx = if (i in giveCardIdx) giveCardIdx - i else giveCardIdx + i
                    }
                }
            }
        }

        // What you get
        PanelBox {
            Text("${partner.name.uppercase()} GIVES", style = MaterialTheme.typography.labelMedium, color = CcColors.Gold)
            GoldStepper(getGold, max = partner.gold, label = "Gold (they have ${"%,d".format(partner.gold)})") { getGold = it }
            LandToggles(state, TradeRules.tradableLands(state, partnerId), getLands) { getLands = it }
            if (partner.hand.isNotEmpty()) {
                Text(
                    "${partner.name}'s Whisper cards are secret, so they can't be asked for.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CcColors.TextMuted,
                )
            }
        }

        if (!valid && !offer.isEmpty) {
            Text(
                "This trade isn't possible. Check both sides can afford it, and that ${partner.name} has room for the cards.",
                style = MaterialTheme.typography.bodySmall,
                color = CcColors.Crimson,
            )
        }
        CcPrimaryButton("Offer to ${partner.name}", onClick = { onPropose(offer) }, enabled = valid)
        CcSecondaryButton("Cancel", onClick = onClose)
    }
}

/** The other player's answer. Pass the phone to them; AI players decide by themselves. */
@Composable
fun TradeProposalScreen(
    state: GameState,
    proposal: PendingAction.TradeProposal,
    onAnswer: (accept: Boolean) -> Unit,
) {
    val o = proposal.offer
    val from = state.player(o.fromId)
    val to = state.player(o.toId)
    val bonus = SeasonRules.tradeBonus(state)

    EncounterScaffold(
        icon = CcIcon.Coin,
        iconColor = CcColors.Gold,
        title = "A trade for ${to.name}",
        subtitle = "Pass the phone to ${to.name}",
    ) {
        PanelBox {
            Text("${from.name.uppercase()} GIVES YOU", style = MaterialTheme.typography.labelMedium, color = CcColors.Gold)
            OfferLines(state, o.giveGold, o.giveLands, o.giveCards.map { it.title })
        }
        PanelBox {
            Text("YOU GIVE ${from.name.uppercase()}", style = MaterialTheme.typography.labelMedium, color = CcColors.Gold)
            OfferLines(state, o.getGold, o.getLands, emptyList())
        }
        if (bonus > 0) {
            Text("Peace: you both receive $bonus gold if you accept.", style = MaterialTheme.typography.bodyMedium, color = CcColors.Gold)
        }
        if (to.isAi) {
            AiWaiting("${to.name} considers the offer…")
        } else {
            CcPrimaryButton("Accept", onClick = { onAnswer(true) })
            CcSecondaryButton("Decline", onClick = { onAnswer(false) })
        }
    }
}

@Composable
private fun OfferLines(state: GameState, gold: Int, lands: Set<Int>, cards: List<String>) {
    if (gold == 0 && lands.isEmpty() && cards.isEmpty()) {
        Text("Nothing", style = MaterialTheme.typography.bodyMedium, color = CcColors.TextMuted)
        return
    }
    if (gold > 0) Text("${"%,d".format(gold)} gold", style = MaterialTheme.typography.titleMedium, color = CcColors.TextHigh)
    lands.sorted().forEach { i ->
        val space = Board.spaces[i]
        val building = state.land(i).building
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(space.realm!!.color()))
            Text(
                "${space.name}" + if (building != Building.NONE) " · ${building.label}" else "",
                style = MaterialTheme.typography.bodyLarge,
                color = CcColors.TextHigh,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
    cards.forEach { Text("Whisper card: $it", style = MaterialTheme.typography.bodyLarge, color = CardStyle.Whisper.title) }
}

@Composable
private fun GoldStepper(value: Int, max: Int, label: String, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = CcColors.TextMuted, modifier = Modifier.weight(1f))
        StepSquare(CcIcon.Minus, "Less gold", value > 0) { onChange(maxOf(0, value - GOLD_STEP)) }
        Text(
            "%,d".format(value),
            style = MaterialTheme.typography.titleMedium,
            color = CcColors.Gold,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(64.dp),
        )
        StepSquare(CcIcon.Plus, "More gold", value + GOLD_STEP <= max) { onChange(minOf(max, value + GOLD_STEP)) }
    }
}

@Composable
private fun StepSquare(icon: CcIcon, label: String, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        Modifier.size(44.dp).clip(shape).background(CcColors.Canvas).border(1.dp, CcColors.Hairline, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { CcIconView(icon, if (enabled) CcColors.TextHigh else CcColors.Hairline, size = 18.dp) }
}

@Composable
private fun LandToggles(state: GameState, lands: List<Int>, selected: Set<Int>, onChange: (Set<Int>) -> Unit) {
    if (lands.isEmpty()) {
        Text("No lands to trade.", style = MaterialTheme.typography.bodySmall, color = CcColors.TextMuted)
        return
    }
    Text("LANDS", style = MaterialTheme.typography.labelSmall, color = CcColors.TextMuted)
    lands.forEach { i ->
        val space = Board.spaces[i]
        val building = state.land(i).building
        ToggleRow(
            title = space.name,
            detail = "${space.price} · tribute ${GameEngine.tributeFor(state, i)}" + if (building != Building.NONE) " · ${building.label}" else "",
            checked = i in selected,
            swatch = space.realm!!.color(),
        ) { onChange(if (i in selected) selected - i else selected + i) }
    }
}

@Composable
private fun ToggleRow(title: String, detail: String, checked: Boolean, swatch: Color, onToggle: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (checked) CcColors.Canvas else CcColors.Panel)
            .border(1.dp, if (checked) CcColors.Gold else CcColors.Hairline, shape)
            .clickable(role = Role.Checkbox, onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(swatch))
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = CcColors.TextHigh)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = CcColors.TextMuted)
        }
        Text(if (checked) "IN" else "ADD", style = MaterialTheme.typography.labelMedium, color = if (checked) CcColors.Gold else CcColors.TextMuted)
    }
}
