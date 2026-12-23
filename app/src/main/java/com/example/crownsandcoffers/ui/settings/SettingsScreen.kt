package com.example.crownsandcoffers.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.crownsandcoffers.game.model.GameConfig
import com.example.crownsandcoffers.settings.AiSpeed
import com.example.crownsandcoffers.settings.AppSettings
import com.example.crownsandcoffers.ui.components.CcIcon
import com.example.crownsandcoffers.ui.components.CcIconView
import com.example.crownsandcoffers.ui.components.CcSecondaryButton
import com.example.crownsandcoffers.ui.theme.CcColors

/** Settings: game pace, animations, and the defaults the New Game screen starts with. Saves as you change it. */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onChange: (AppSettings) -> Unit,
    onBack: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().background(CcColors.Canvas).statusBarsPadding().navigationBarsPadding(),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp).semantics { contentDescription = "Back" }) {
                CcIconView(CcIcon.Back, CcColors.TextHigh, size = 22.dp)
            }
            Text("Settings", style = MaterialTheme.typography.headlineMedium, color = CcColors.TextHigh)
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Label("GAME PACE")
            Card {
                Text("AI speed", style = MaterialTheme.typography.bodyLarge, color = CcColors.TextHigh)
                Text("How quickly computer players take their turns.", style = MaterialTheme.typography.bodySmall, color = CcColors.TextMuted)
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AiSpeed.entries.forEach { speed ->
                        Segment(speed.label, settings.aiSpeed == speed, Modifier.weight(1f)) { onChange(settings.copy(aiSpeed = speed)) }
                    }
                }
            }

            Label("ANIMATIONS")
            Card {
                ToggleRow("Dice animation", "Off shows the result straight away.", settings.diceAnimation) {
                    onChange(settings.copy(diceAnimation = it))
                }
                HorizontalDivider(color = CcColors.Hairline)
                ToggleRow("Event banners", "Season changes, the dragon's flights and vassalage. The game log always records them.", settings.eventBanners) {
                    onChange(settings.copy(eventBanners = it))
                }
            }

            Label("NEW GAME DEFAULTS")
            Card {
                Stepper(
                    "Round limit", "${settings.defaultRounds}",
                    canMinus = settings.defaultRounds > GameConfig.ROUND_RANGE.first,
                    canPlus = settings.defaultRounds < GameConfig.ROUND_RANGE.last,
                    onMinus = { onChange(settings.copy(defaultRounds = settings.defaultRounds - 5)) },
                    onPlus = { onChange(settings.copy(defaultRounds = settings.defaultRounds + 5)) },
                )
                HorizontalDivider(color = CcColors.Hairline)
                Stepper(
                    "Starting gold", "%,d".format(settings.defaultGold),
                    canMinus = settings.defaultGold > GameConfig.GOLD_RANGE.first,
                    canPlus = settings.defaultGold < GameConfig.GOLD_RANGE.last,
                    onMinus = { onChange(settings.copy(defaultGold = settings.defaultGold - 250)) },
                    onPlus = { onChange(settings.copy(defaultGold = settings.defaultGold + 250)) },
                )
                HorizontalDivider(color = CcColors.Hairline)
                ToggleRow("Dragon", "Roams the board on doubles.", settings.defaultDragon) { onChange(settings.copy(defaultDragon = it)) }
                HorizontalDivider(color = CcColors.Hairline)
                ToggleRow("Seasons", "Harvest, Winter, War and Peace.", settings.defaultSeasons) { onChange(settings.copy(defaultSeasons = it)) }
            }

            CcSecondaryButton("Reset to defaults", onClick = { onChange(AppSettings()) }, modifier = Modifier.padding(top = 8.dp))
            Text(
                "Changes are saved straight away.",
                style = MaterialTheme.typography.bodySmall,
                color = CcColors.TextMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
            )
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = CcColors.TextMuted, modifier = Modifier.padding(top = 12.dp, bottom = 2.dp))
}

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(CcColors.Panel).border(1.dp, CcColors.Hairline, shape).padding(16.dp),
        content = content,
    )
}

@Composable
private fun Segment(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier.height(44.dp).clip(shape)
            .background(if (selected) CcColors.Gold else CcColors.Canvas)
            .border(1.dp, if (selected) CcColors.Gold else CcColors.Hairline, shape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) CcColors.Canvas else CcColors.TextMuted)
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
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

@Composable
private fun Stepper(title: String, value: String, canMinus: Boolean, canPlus: Boolean, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = CcColors.TextHigh, modifier = Modifier.weight(1f))
        StepBox(CcIcon.Minus, "Decrease $title", canMinus, onMinus)
        Text(value, style = MaterialTheme.typography.titleMedium, color = CcColors.Gold, textAlign = TextAlign.Center, modifier = Modifier.width(72.dp))
        StepBox(CcIcon.Plus, "Increase $title", canPlus, onPlus)
    }
}

@Composable
private fun StepBox(icon: CcIcon, label: String, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        Modifier.size(44.dp).clip(shape).background(CcColors.Canvas).border(1.dp, CcColors.Hairline, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { CcIconView(icon, if (enabled) CcColors.TextHigh else CcColors.Hairline, size = 18.dp) }
}
