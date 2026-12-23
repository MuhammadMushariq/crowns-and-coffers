package com.example.crownsandcoffers.ui.newgame

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.example.crownsandcoffers.settings.LocalAppSettings
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.game.model.GameConfig
import com.example.crownsandcoffers.game.model.PlayerSetup
import com.example.crownsandcoffers.ui.components.CcIcon
import com.example.crownsandcoffers.ui.components.CcIconView
import com.example.crownsandcoffers.ui.components.CcPrimaryButton
import com.example.crownsandcoffers.ui.theme.CcColors
import com.example.crownsandcoffers.ui.theme.CrownsAndCoffersTheme
import com.example.crownsandcoffers.ui.theme.NumericDisplay

private val Card = RoundedCornerShape(12.dp)
private val Small = RoundedCornerShape(8.dp)

@Composable
fun NewGameScreen(
    onBack: () -> Unit,
    onStart: (GameConfig) -> Unit,
) {
    val players = remember {
        mutableStateListOf(
            PlayerSetup(1, "Player 1", CcColors.PlayerColors[0]),
            PlayerSetup(2, "Player 2", CcColors.PlayerColors[1]),
            PlayerSetup(3, "Player 3", CcColors.PlayerColors[2]),
        )
    }
    var nextId by remember { mutableIntStateOf(4) }
    // Starting values come from Settings › New game defaults
    val defaults = LocalAppSettings.current
    var rounds by remember { mutableIntStateOf(defaults.defaultRounds) }
    var gold by remember { mutableIntStateOf(defaults.defaultGold) }
    var dragon by remember { mutableStateOf(defaults.defaultDragon) }
    var seasons by remember { mutableStateOf(defaults.defaultSeasons) }

    val canStart = players.size >= GameConfig.MIN_PLAYERS && players.all { it.name.isNotBlank() }

    fun nextFreeColor(current: Color? = null): Color {
        val used = players.map { it.color }.toSet() - setOfNotNull(current)
        val all = CcColors.PlayerColors
        val start = current?.let { all.indexOf(it) + 1 } ?: 0
        return (all.indices).map { all[(start + it) % all.size] }.first { it !in used }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CcColors.Canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        // Top bar
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp).semantics { contentDescription = "Back" },
            ) { CcIconView(CcIcon.Back, CcColors.TextHigh, size = 22.dp) }
            Text("New Game", style = MaterialTheme.typography.headlineMedium, color = CcColors.TextHigh)
        }

        // Scrolling content
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SectionLabel("PLAYERS · ${players.size} OF ${GameConfig.MAX_PLAYERS}")

            players.forEachIndexed { index, p ->
                PlayerRow(
                    player = p,
                    canRemove = players.size > GameConfig.MIN_PLAYERS,
                    onNameChange = { players[index] = p.copy(name = it.take(16)) },
                    onCycleColor = { players[index] = p.copy(color = nextFreeColor(p.color)) },
                    onAiChange = { players[index] = p.copy(isAi = it) },
                    onRemove = { players.removeAt(index) },
                )
            }

            if (players.size < GameConfig.MAX_PLAYERS) {
                AddPlayerRow(onClick = {
                    players.add(PlayerSetup(nextId, "Player ${players.size + 1}", nextFreeColor()))
                    nextId++
                })
            }

            Spacer(Modifier.height(16.dp))
            SectionLabel("RULES")

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(Card)
                    .background(CcColors.Panel)
                    .border(1.dp, CcColors.Hairline, Card)
                    .padding(horizontal = 16.dp),
            ) {
                StepperRow(
                    title = "Round limit",
                    value = "$rounds",
                    onMinus = { rounds -= 5 }, minusEnabled = rounds > GameConfig.ROUND_RANGE.first,
                    onPlus = { rounds += 5 }, plusEnabled = rounds < GameConfig.ROUND_RANGE.last,
                )
                HorizontalDivider(color = CcColors.Hairline)
                StepperRow(
                    title = "Starting gold",
                    value = "%,d".format(gold),
                    onMinus = { gold -= 250 }, minusEnabled = gold > GameConfig.GOLD_RANGE.first,
                    onPlus = { gold += 250 }, plusEnabled = gold < GameConfig.GOLD_RANGE.last,
                )
                HorizontalDivider(color = CcColors.Hairline)
                SwitchRow("Dragon", "Roams the board on doubles", dragon) { dragon = it }
                HorizontalDivider(color = CcColors.Hairline)
                SwitchRow("Seasons", "Harvest, Winter, War, Peace", seasons) { seasons = it }
            }
            Spacer(Modifier.height(16.dp))
        }

        // Sticky start button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CcColors.Canvas)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!canStart) {
                Text(
                    "Every player needs a name",
                    style = MaterialTheme.typography.bodySmall,
                    color = CcColors.TextMuted,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            CcPrimaryButton(
                text = "Start Game",
                enabled = canStart,
                onClick = {
                    onStart(
                        GameConfig(
                            players = players.map { it.copy(name = it.name.trim()) },
                            roundLimit = rounds,
                            startingGold = gold,
                            dragonEnabled = dragon,
                            seasonsEnabled = seasons,
                        ),
                    )
                },
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = CcColors.TextMuted,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
    )
}

@Composable
private fun PlayerRow(
    player: PlayerSetup,
    canRemove: Boolean,
    onNameChange: (String) -> Unit,
    onCycleColor: () -> Unit,
    onAiChange: (Boolean) -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Card)
            .background(CcColors.Panel)
            .border(1.dp, CcColors.Hairline, Card)
            .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Colour token — tap to change (44dp touch target around a 28dp token)
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onCycleColor)
                .semantics { contentDescription = "Change ${player.name}'s colour" },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(28.dp).clip(CircleShape).background(player.color))
        }

        // Name field
        BasicTextField(
            value = player.name,
            onValueChange = onNameChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = CcColors.TextHigh),
            cursorBrush = SolidColor(CcColors.Gold),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(Small)
                        .background(CcColors.Canvas)
                        .border(1.dp, CcColors.Hairline, Small)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (player.name.isEmpty()) {
                        Text("Name", style = MaterialTheme.typography.bodyLarge, color = CcColors.TextMuted)
                    }
                    inner()
                }
            },
        )

        HumanAiToggle(isAi = player.isAi, onChange = onAiChange)

        if (canRemove) {
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(44.dp).semantics { contentDescription = "Remove ${player.name}" },
            ) { CcIconView(CcIcon.Close, CcColors.TextMuted, size = 18.dp) }
        } else {
            Spacer(Modifier.width(44.dp))
        }
    }
}

@Composable
private fun HumanAiToggle(isAi: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .clip(Small)
            .border(1.dp, CcColors.Hairline, Small),
    ) {
        SegmentOption("HUMAN", selected = !isAi) { onChange(false) }
        SegmentOption("AI", selected = isAi) { onChange(true) }
    }
}

@Composable
private fun SegmentOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .width(if (label == "AI") 40.dp else 58.dp)
            .height(40.dp)
            .background(if (selected) CcColors.Gold else CcColors.Canvas)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) CcColors.Canvas else CcColors.TextMuted,
        )
    }
}

@Composable
private fun AddPlayerRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(Card)
            .border(1.dp, CcColors.Hairline, Card)
            .clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        CcIconView(CcIcon.Plus, CcColors.Gold, size = 18.dp)
        Spacer(Modifier.width(8.dp))
        Text("Add player", style = MaterialTheme.typography.labelLarge, color = CcColors.TextHigh)
    }
}

@Composable
private fun StepperRow(
    title: String,
    value: String,
    onMinus: () -> Unit,
    minusEnabled: Boolean,
    onPlus: () -> Unit,
    plusEnabled: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = CcColors.TextHigh, modifier = Modifier.weight(1f))
        StepButton(CcIcon.Minus, "Decrease $title", minusEnabled, onMinus)
        Text(
            value,
            style = NumericDisplay.copy(fontSize = MaterialTheme.typography.headlineSmall.fontSize),
            color = CcColors.Gold,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(72.dp),
        )
        StepButton(CcIcon.Plus, "Increase $title", plusEnabled, onPlus)
    }
}

/** Square stepper control point with an outline + or −. */
@Composable
private fun StepButton(icon: CcIcon, label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(Small)
            .background(CcColors.Canvas)
            .border(1.dp, CcColors.Hairline, Small)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        CcIconView(icon, if (enabled) CcColors.TextHigh else CcColors.Hairline, size = 18.dp)
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = CcColors.TextHigh)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CcColors.TextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CcColors.Canvas,
                checkedTrackColor = CcColors.Gold,
                uncheckedThumbColor = CcColors.TextMuted,
                uncheckedTrackColor = CcColors.Canvas,
                uncheckedBorderColor = CcColors.Hairline,
            ),
        )
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF16181F)
@Composable
private fun NewGamePreview() {
    CrownsAndCoffersTheme { NewGameScreen(onBack = {}, onStart = {}) }
}
