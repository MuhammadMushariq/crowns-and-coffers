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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.game.engine.GameEngine
import com.example.crownsandcoffers.game.model.GameState
import com.example.crownsandcoffers.ui.components.CcIcon
import com.example.crownsandcoffers.ui.components.CcIconView
import com.example.crownsandcoffers.ui.components.CcDangerButton
import com.example.crownsandcoffers.ui.components.CcPrimaryButton
import com.example.crownsandcoffers.ui.components.CcSecondaryButton
import com.example.crownsandcoffers.ui.theme.CcColors

private enum class PausePage { Menu, Rules, Log, ConfirmForfeit }

/**
 * Pause menu over the dimmed board: Resume, Rules, Game Log, Settings, Save & Quit, Forfeit.
 * Rules and Game Log open inside the same panel.
 */
@Composable
fun PauseOverlay(
    state: GameState,
    onResume: () -> Unit,
    onSaveAndQuit: () -> Unit,
    onForfeit: () -> Unit,
    onSettings: () -> Unit = {},
) {
    var page by remember { mutableStateOf(PausePage.Menu) }
    val panelShape = RoundedCornerShape(16.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .width(320.dp)
                .clip(panelShape)
                .background(CcColors.Panel)
                .border(1.dp, CcColors.Hairline, panelShape)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (page) {
                PausePage.Menu -> MenuPage(
                    state = state,
                    onResume = onResume,
                    onRules = { page = PausePage.Rules },
                    onLog = { page = PausePage.Log },
                    onSaveAndQuit = onSaveAndQuit,
                    onSettings = onSettings,
                    onForfeit = { page = PausePage.ConfirmForfeit },
                )
                PausePage.Rules -> SubPage("Rules", onBack = { page = PausePage.Menu }) { RulesText() }
                PausePage.Log -> SubPage("Game Log", onBack = { page = PausePage.Menu }) { LogList(state) }
                PausePage.ConfirmForfeit -> ConfirmForfeit(
                    name = state.current.name,
                    onConfirm = onForfeit,
                    onCancel = { page = PausePage.Menu },
                )
            }
        }
    }
}

@Composable
private fun MenuPage(
    state: GameState,
    onResume: () -> Unit,
    onRules: () -> Unit,
    onLog: () -> Unit,
    onSaveAndQuit: () -> Unit,
    onSettings: () -> Unit,
    onForfeit: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text("Paused", style = MaterialTheme.typography.headlineMedium, color = CcColors.Gold)
        Text(
            "Round ${state.round} of ${state.roundLimit} · ${state.activePlayers.size} players",
            style = MaterialTheme.typography.bodySmall,
            color = CcColors.TextMuted,
        )
    }
    CcPrimaryButton("Resume", onClick = onResume)
    CcSecondaryButton("Rules", onClick = onRules)
    CcSecondaryButton("Game Log", onClick = onLog)
    CcSecondaryButton("Settings", onClick = onSettings)
    CcSecondaryButton("Save & Quit", onClick = onSaveAndQuit)
    val canForfeit = !state.current.isAi
    TextButton(
        onClick = onForfeit,
        enabled = canForfeit,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            if (canForfeit) "FORFEIT AS ${state.current.name.uppercase()}" else "FORFEIT (ON YOUR OWN TURN)",
            style = MaterialTheme.typography.labelLarge,
            color = if (canForfeit) CcColors.Crimson else CcColors.Hairline,
        )
    }
}

@Composable
private fun SubPage(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.size(44.dp).semantics { contentDescription = "Back to pause menu" }) {
            CcIconView(CcIcon.Back, CcColors.TextHigh, size = 20.dp)
        }
        Text(title, style = MaterialTheme.typography.headlineSmall, color = CcColors.TextHigh)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 420.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) { content() }
}

@Composable
private fun RulesText() {
    val rules = listOf(
        "Goal" to "Build ${GameEngine.CASTLES_TO_WIN} Castles in ${GameEngine.CASTLES_TO_WIN} different realms, or be the richest when the last round ends.",
        "Moving" to "Roll two dice and move clockwise. Pass the Treasury for ${GameEngine.PASS_TREASURY}; land on it for ${GameEngine.LAND_TREASURY}. Doubles roll again; three doubles send you to the Dungeon.",
        "Land" to "Buy unowned land, or send it to auction. Landing on a rival's land means paying tribute.",
        "Realms" to "Own every land in a realm to double its tribute and start building: Watchtower, Keep, then Castle. One level per land per turn.",
        "Pledging" to "Pledge bare land for half its price. It earns no tribute until you repay half its price plus 10%.",
        "Spaces" to "Taxes feed the Tourney pot. Royal Decrees take effect at once. The Dragon's Lair pays ${GameEngine.DRAGON_HOARD} from its hoard.",
        "Knights" to "Buy armour, weapons and repairs at a Blacksmith, bows at a Fletcher, and guards at a Mercenary Camp.",
        "Tower fire" to "Enemy buildings shoot at you when you pass within 2 spaces (3 if their owner has a Longbow or Crossbow). Roll at or under your armour's defence to block; otherwise pay 20 / 40 / 60.",
        "Duels" to "On a rival's land, duel instead of paying: 2 dice + weapon against 2 dice + armour + building + mercenary. Ties go to the defender. Win: pay nothing and take ${com.example.crownsandcoffers.game.engine.KnightRules.DUEL_STEAL}. Lose: pay double. The loser's armour takes a hit.",
        "Bows" to "Once per turn, shoot a rival in range: 1 die + bow bonus must reach 3 + their armour. Steal 30 gold or damage their armour.",
        "Whispers" to "Secret cards, up to 3 in hand. Play them from the Cards tab.",
        "Dungeon" to "Start your turn there: pay ${GameEngine.DUNGEON_FEE}, play a pardon, or roll for doubles. The third failed roll pays the fee and moves you.",
        "Seasons" to "Harvest, Winter, War and Peace turn each time the leading player completes a lap. Harvest doubles Farm and Village tribute; Winter shortens moves and closes Harbours; War makes duels mandatory and doubles tower tolls; Peace bans duels and sieges and pays 50 to both sides of every trade.",
        "The dragon" to "Doubles make it fly 1 to 6 spaces, burning a building level and scorching knights where it lands. Land on it (or its Lair while it's home) to challenge it: every knight within 3 spaces joins, needing 15 on 2 dice plus their bonuses. Success shares 300 gold and makes a Dragonslayer.",
        "Sieges" to "Buy a Trebuchet at a Blacksmith. On a rival's land, lay siege instead of paying. Each turn roll 1 die: 4+ is a breach (5+ against a Castle, +1 with a mercenary). Three breaches take the land. Besieged land pays no tribute; its owner can pay 100 and roll 5+ to break the siege.",
        "Jousting" to "On the Tournament Grounds, challenge a rival: 2 dice + weapon each. The winner takes the Tourney pot; a tie leaves it.",
        "Trading" to "Swap lands, gold and your Whisper cards on your turn. Gear and besieged lands can't be traded.",
        "Ruin" to "If you can't pay, you kneel to your creditor as a vassal: they take your lands, you start over with 300 gold and pay them 25% of your income. Land on your lord's land to rebel (+2). A vassal ruined again is out. If every other player kneels, the last free lord wins.",
    )
    rules.forEach { (heading, body) ->
        Column {
            Text(heading.uppercase(), style = MaterialTheme.typography.labelMedium, color = CcColors.Gold)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = CcColors.TextHigh)
        }
    }
}

@Composable
private fun LogList(state: GameState) {
    if (state.log.isEmpty()) {
        Text("Nothing has happened yet.", style = MaterialTheme.typography.bodyMedium, color = CcColors.TextMuted)
        return
    }
    state.log.asReversed().forEachIndexed { i, line ->
        if (i > 0) HorizontalDivider(color = CcColors.Hairline)
        Text(
            line,
            style = MaterialTheme.typography.bodyMedium,
            color = if (i == 0) CcColors.TextHigh else CcColors.TextMuted,
        )
    }
}

@Composable
private fun ConfirmForfeit(name: String, onConfirm: () -> Unit, onCancel: () -> Unit) {
    Text("Forfeit the game?", style = MaterialTheme.typography.headlineSmall, color = CcColors.TextHigh)
    Text(
        "$name leaves the game for good. Their lands return to the Crown and play passes to the next player.",
        style = MaterialTheme.typography.bodyMedium,
        color = CcColors.TextMuted,
    )
    CcDangerButton("Forfeit", onClick = onConfirm)
    CcSecondaryButton("Keep playing", onClick = onCancel)
}
